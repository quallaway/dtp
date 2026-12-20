package dev.dtp.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import dev.dtp.data.DtpStorage;

/**
 * Marktgleis: Bahnhof für Kistenloren. Eine Kistenlore, die auf einem Marktgleis in Trade-Chest-Reichweite steht,
 * zählt für Marktstand und Bulletin-Board wie eine Trade-Chest; Loren auf anderen Schienen zählen nie.
 *
 * <p>Fährt wie eine Antriebsschiene: unbestromt bremst es die Lore bis zum Stillstand, bestromt schiebt es sie an.
 * Anders als die Antriebsschiene braucht eine stehende Lore keinen Prellbock: Sobald das Gleis Strom bekommt, stupst
 * es jede stehende Lore in Pfeilrichtung ({@link #arrow}) an. Den Pfeil legt die Blickrichtung beim Setzen fest;
 * umdrehen heißt wie in vanilla: abbauen und neu setzen.
 *
 * <p>Anhalten wie an der Marktweiche: Eine Kistenlore mit Inhalt bleibt stehen, bis sie leer ist. Wird sie hier durch
 * Verkauf oder Contract-Lieferung leer, bestromt sich das Gleis für {@link #DEPART_TICKS} Ticks selbst
 * ({@link #DEPARTING}) und schickt sie in Pfeilrichtung los. Eine Lore, die leer ankommt (oder keine Kistenlore ist),
 * hält nur kurz ({@link #PAUSE_TICKS}) und fährt dann ebenso weiter.
 */
public class MarketRailBlock extends PoweredRailBlock {
    /** Selbst bestromt, weil eine leere Lore abfährt. */
    public static final BooleanProperty DEPARTING = BooleanProperty.create("departing");
    /**
     * So lange schiebt das Gleis eine abfahrende Lore an. Kurz, damit eine direkt folgende Lore wieder gebremst wird;
     * aus dem Stand verlässt eine Lore den Block in etwa 3 Ticks. Gilt auch für die Marktweiche.
     */
    public static final int DEPART_TICKS = 5;
    /** So lange hält eine leere Lore, bevor sie weiterfährt. Gilt auch für die Marktweiche. */
    public static final int PAUSE_TICKS = 10;
    /** Abstand der Prüfungen, solange eine Lore auf dem Gleis steht oder noch rollt. */
    static final int POLL_TICKS = 2;
    /** Leere Loren, deren Pause auf diesem Gleis läuft. Nur auf dem Server-Thread; schwache Schlüssel. */
    private static final Map<AbstractMinecart, BlockPos> PAUSING = new WeakHashMap<>();
    /**
     * Pfeilrichtung: {@code false} nach Norden bzw. Osten, {@code true} nach Süden bzw. Westen — je nach Achse des
     * Gleises (siehe {@link #arrow}).
     */
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
    /** Anstupser für eine stehende Lore; ab 0,01 Blöcken je Tick beschleunigt die bestromte Schiene sie selbst. */
    static final double NUDGE = 0.1;

    public MarketRailBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected void registerDefaultState() {
        registerDefaultState(stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(POWERED, false)
                .setValue(WATERLOGGED, false).setValue(DEPARTING, false).setValue(REVERSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DEPARTING, REVERSED);
    }

    /** In welche Himmelsrichtung eine stehende Lore abfährt. */
    public static Direction arrow(BlockState state) {
        boolean reversed = state.getValue(REVERSED);
        return switch (state.getValue(SHAPE)) {
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> reversed ? Direction.WEST : Direction.EAST;
            default -> reversed ? Direction.SOUTH : Direction.NORTH;
        };
    }

    /** Setzt den Pfeil auf {@code arrow}, sofern die Richtung zur Achse des Gleises passt; sonst bleibt er. */
    private static BlockState withArrow(BlockState state, Direction arrow) {
        if (arrow.getAxis() != arrow(state).getAxis()) {
            return state;
        }
        return state.setValue(REVERSED, arrow == Direction.SOUTH || arrow == Direction.WEST);
    }

    /** Der Pfeil zeigt in Blickrichtung des Spielers. Legt sich das Gleis quer dazu, zeigt er nach Norden bzw. Osten. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : withArrow(state, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return withArrow(super.rotate(state, rotation), rotation.rotate(arrow(state)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return withArrow(super.mirror(state, mirror), mirror.mirror(arrow(state)));
    }

    /** Wie die Antriebsschiene, nur zählt die eigene Abfahrt als Strom. */
    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
        boolean isPowered = state.getValue(POWERED);
        boolean shouldPower = state.getValue(DEPARTING)
                || level.hasNeighborSignal(pos)
                || findPoweredRailSignal(level, pos, state, true, 0)
                || findPoweredRailSignal(level, pos, state, false, 0);
        if (shouldPower != isPowered) {
            level.setBlockAndUpdate(pos, state.setValue(POWERED, shouldPower));
            level.updateNeighborsAt(pos.below(), this);
            if (((BaseRailBlock) state.getBlock()).getRailDirection(state, level, pos, null).isSlope()) {
                level.updateNeighborsAt(pos.above(), this);
            }
            if (shouldPower) {
                nudge(level, pos, arrow(state));
            }
        }
    }

    /**
     * Stupst jede stehende Lore auf dem Gleis bei {@code pos} in Richtung {@code direction} an. Die Antriebsschiene
     * beschleunigt nur Loren, die schon rollen; aus dem Stand käme eine Lore sonst nur mit Prellbock oder Gefälle los.
     * Auch von der Marktweiche genutzt.
     */
    static void nudge(Level level, BlockPos pos, Direction direction) {
        for (AbstractMinecart cart : level.getEntitiesOfClass(AbstractMinecart.class, new AABB(pos).inflate(0.5),
                c -> c.isAlive() && pos.equals(c.getCurrentBlockPosOrRailBelow()))) {
            Vec3 motion = cart.getDeltaMovement();
            if (motion.horizontalDistance() < 0.01) {
                cart.setDeltaMovement(direction.getStepX() * NUDGE, motion.y, direction.getStepZ() * NUDGE);
            }
        }
    }

    /**
     * Form wie die Antriebsschiene. Nebenbei — der Aufruf kommt in jedem Server-Tick einer Lore auf dem Gleis — plant
     * das Gleis eine Prüfung, ob eine leere Lore steht und weiterfahren soll.
     */
    @Override
    public RailShape getRailDirection(BlockState state, BlockGetter world, BlockPos pos, @Nullable AbstractMinecart cart) {
        if (cart != null && cart.level() instanceof ServerLevel level && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, POLL_TICKS);
        }
        return super.getRailDirection(state, world, pos, cart);
    }

    /**
     * Ende der Abfahrt (das Gleis folgt wieder nur dem Redstone) oder Prüfung: Steht eine leere Lore auf dem
     * unbestromten Gleis, beginnt ihre Pause; ist sie um, fährt sie los. Loren mit Inhalt warten auf den Verkauf.
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DEPARTING)) {
            BlockState off = state.setValue(DEPARTING, false);
            level.setBlock(pos, off, Block.UPDATE_ALL);
            updateState(off, level, pos, this);
            return;
        }
        if (state.getValue(POWERED)) {
            return;
        }
        List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, new AABB(pos).inflate(0.5),
                c -> c.isAlive() && pos.equals(c.getCurrentBlockPosOrRailBelow()));
        for (AbstractMinecart cart : carts) {
            boolean loaded = cart instanceof MinecartChest chest && !chest.isEmpty();
            if (loaded || cart.getDeltaMovement().horizontalDistance() >= 0.01) {
                PAUSING.remove(cart);
                continue;
            }
            if (pos.equals(PAUSING.get(cart))) {
                PAUSING.remove(cart);
                depart(level, pos);
                return;
            }
            PAUSING.put(cart, pos.immutable());
            level.scheduleTick(pos, this, PAUSE_TICKS);
            return;
        }
    }

    /** Bestromt das Marktgleis bei {@code pos} für {@link #DEPART_TICKS} Ticks. */
    public static void depart(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MarketRailBlock rail) || state.getValue(DEPARTING)) {
            return;
        }
        BlockState departing = state.setValue(DEPARTING, true);
        level.setBlock(pos, departing, Block.UPDATE_ALL);
        rail.updateState(departing, level, pos, rail);
        level.scheduleTick(pos, rail, DEPART_TICKS);
    }

    /**
     * Schickt eine Kistenlore los, die gerade geleert wurde — sofern sie leer ist und auf einem Marktgleis steht.
     * Für alle anderen Lager tut es nichts.
     */
    public static void departIfEmptied(Container container) {
        if (container instanceof MinecartChest cart && cart.isEmpty() && cart.level() instanceof ServerLevel level) {
            depart(level, cart.getCurrentBlockPosOrRailBelow());
        }
    }

    /** Das Marktgleis, auf dem die Lore steht, oder {@code null}. */
    public static BlockPos railOf(MinecartChest cart) {
        BlockPos pos = cart.getCurrentBlockPosOrRailBelow();
        return cart.level().getBlockState(pos).getBlock() instanceof MarketRailBlock ? pos : null;
    }

    /** Alle Kistenloren auf Marktgleisen, deren Gleis höchstens {@code radius} Blöcke von {@code center} entfernt ist. */
    public static List<DtpStorage.Found> cartsNear(ServerLevel level, BlockPos center, int radius) {
        long maxDistSqr = (long) radius * radius;
        List<DtpStorage.Found> found = new ArrayList<>();
        for (MinecartChest cart : level.getEntitiesOfClass(MinecartChest.class, new AABB(center).inflate(radius + 1), MinecartChest::isAlive)) {
            BlockPos rail = railOf(cart);
            if (rail != null && rail.distSqr(center) <= maxDistSqr) {
                found.add(new DtpStorage.Found(rail, cart));
            }
        }
        return found;
    }
}
