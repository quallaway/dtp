package dev.dtp.block;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;

/**
 * Marktweiche: sortiert Kistenloren nach ihrer Ware. Bildet ein Paar mit einer angrenzenden Marktwaage, deren
 * Filter-Item sie liest. Jede Lore hält an der Weiche kurz an ({@link #PAUSE_TICKS}); dann entscheidet die Weiche
 * und schickt sie mit eigenem Antrieb weiter — so fährt jede Lore mit derselben Geschwindigkeit zur nächsten Weiche.
 *
 * <p>Richtungen: Der Pfeil ({@link #FACING}) zeigt geradeaus, hinten ist die Einfahrt. Der Abzweig liegt auf der
 * Seite gegenüber der Marktwaage ({@link #BRANCH}). Eine Lore von der Einfahrt biegt ab, wenn irgendwo in ihr das
 * Item der Waage liegt, sonst fährt sie geradeaus. Aus dem Abzweig fährt jede Lore zur Einfahrt (Zusammenführung),
 * von vorn geradeaus zur Einfahrt. Ohne Waage gibt es keinen Abzweig.
 *
 * <p>Technik ohne Mixin: NeoForge fragt die Schienenform je Lore ab ({@link #getRailDirection}); die Weiche merkt
 * sich je Lore, woher sie kam und ob sie abbiegt ({@link Passage}). Die Fahrphysik läuft nur auf dem Server, der
 * Client sieht die gerade Form und interpoliert die Lore. Erbt von {@link PoweredRailBlock}, weil Vanilla nur dort
 * bremst und beschleunigt; bestromt ist die Weiche nur während einer Abfahrt, Redstone und benachbarte
 * Antriebsschienen wirken nicht auf sie.
 */
public class MarketSwitchBlock extends PoweredRailBlock {
    /** Pfeil: Richtung der Geradeausfahrt; die Einfahrt liegt gegenüber. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Abzweig links oder rechts vom Pfeil, gegenüber der Marktwaage; {@code none} ohne (eindeutige) Waage. */
    public static final EnumProperty<Branch> BRANCH = EnumProperty.create("branch", Branch.class);
    /** Selbst bestromt, während eine Lore abfährt. */
    public static final BooleanProperty DEPARTING = MarketRailBlock.DEPARTING;
    /** So lange steht eine Lore an der Weiche, bevor sie weiterfährt — wie eine leere Lore am Marktgleis. */
    public static final int PAUSE_TICKS = MarketRailBlock.PAUSE_TICKS;
    /** So lange schiebt die Weiche an; kurz, damit eine nachfolgende Lore wieder gebremst und geprüft wird. */
    public static final int DEPART_TICKS = MarketRailBlock.DEPART_TICKS;
    /** Abstand der Prüfungen, solange eine Lore auf der Weiche noch rollt. */
    private static final int POLL_TICKS = MarketRailBlock.POLL_TICKS;

    public enum Branch implements StringRepresentable {
        NONE, LEFT, RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Durchfahrt einer Lore über eine Weiche. {@code from}: Seite, von der sie kam ({@code null}: stand schon auf der
     * Weiche, gilt als Einfahrt). {@code curve}: fährt die Kurve. {@code waiting}: Pause läuft.
     */
    private static final class Passage {
        final BlockPos pos;
        final @Nullable Direction from;
        boolean curve;
        boolean waiting;

        Passage(BlockPos pos, @Nullable Direction from, boolean curve) {
            this.pos = pos;
            this.from = from;
            this.curve = curve;
        }
    }

    /** Nur auf dem Server-Thread benutzt; schwache Schlüssel, damit entfernte Loren verschwinden. */
    private static final Map<AbstractMinecart, Passage> PASSAGES = new WeakHashMap<>();

    public MarketSwitchBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected void registerDefaultState() {
        registerDefaultState(stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(POWERED, false)
                .setValue(WATERLOGGED, false).setValue(DEPARTING, false).setValue(FACING, Direction.NORTH)
                .setValue(BRANCH, Branch.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DEPARTING, FACING, BRANCH);
    }

    // --- Ausrichtung -------------------------------------------------------------------------------------------

    private static RailShape straight(Direction facing) {
        return facing.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
    }

    /** Seite des Abzweigs oder {@code null}. */
    public static @Nullable Direction branchSide(BlockState state) {
        Direction facing = state.getValue(FACING);
        return switch (state.getValue(BRANCH)) {
            case LEFT -> facing.getCounterClockWise();
            case RIGHT -> facing.getClockWise();
            case NONE -> null;
        };
    }

    /** Die Kurve, die die Seiten {@code a} und {@code b} verbindet. */
    private static RailShape curve(Direction a, Direction b) {
        boolean north = a == Direction.NORTH || b == Direction.NORTH;
        boolean east = a == Direction.EAST || b == Direction.EAST;
        return north ? (east ? RailShape.NORTH_EAST : RailShape.NORTH_WEST) : (east ? RailShape.SOUTH_EAST : RailShape.SOUTH_WEST);
    }

    /** Der Abzweig liegt gegenüber einer Marktwaage links oder rechts vom Pfeil; bei keiner oder zweien gibt es keinen. */
    private static Branch branchFor(BlockGetter level, BlockPos pos, Direction facing) {
        boolean left = level.getBlockState(pos.relative(facing.getCounterClockWise())).getBlock() instanceof MarketScaleBlock;
        boolean right = level.getBlockState(pos.relative(facing.getClockWise())).getBlock() instanceof MarketScaleBlock;
        return left == right ? Branch.NONE : left ? Branch.RIGHT : Branch.LEFT;
    }

    /** Der Pfeil zeigt in Blickrichtung des Spielers. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        Direction facing = context.getHorizontalDirection();
        return state.setValue(FACING, facing).setValue(SHAPE, straight(facing))
                .setValue(BRANCH, branchFor(context.getLevel(), context.getClickedPos(), facing));
    }

    /** Keine automatische Formänderung durch Nachbarschienen: Form und Abzweig legt die Weiche selbst fest. */
    @Override
    protected BlockState updateDir(Level level, BlockPos pos, BlockState state, boolean first) {
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        BlockState now = level.getBlockState(pos);
        if (!level.isClientSide() && now.is(this)) {
            Branch branch = branchFor(level, pos, now.getValue(FACING));
            if (branch != now.getValue(BRANCH)) {
                level.setBlock(pos, now.setValue(BRANCH, branch), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction facing = rotation.rotate(state.getValue(FACING));
        return state.setValue(FACING, facing).setValue(SHAPE, straight(facing));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = mirror.mirror(state.getValue(FACING));
        Branch branch = state.getValue(BRANCH);
        if (mirror != Mirror.NONE) {
            branch = branch == Branch.LEFT ? Branch.RIGHT : branch == Branch.RIGHT ? Branch.LEFT : Branch.NONE;
        }
        return state.setValue(FACING, facing).setValue(SHAPE, straight(facing)).setValue(BRANCH, branch);
    }

    // --- Strom: nur die eigene Abfahrt --------------------------------------------------------------------------

    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
        boolean shouldPower = state.getValue(DEPARTING);
        if (shouldPower != state.getValue(POWERED)) {
            level.setBlockAndUpdate(pos, state.setValue(POWERED, shouldPower));
        }
    }

    /** Leitet keinen Strom von oder zu benachbarten Antriebsschienen weiter. */
    @Override
    protected boolean findPoweredRailSignal(Level level, BlockPos pos, BlockState state, boolean forward, int searchDepth) {
        return false;
    }

    // --- Form je Lore -------------------------------------------------------------------------------------------

    /**
     * Ohne Lore (Anzeige, Nachbarschienen) gerade. Mit Lore die Form ihrer Durchfahrt. Nebenbei sorgt der Aufruf —
     * er kommt in jedem Server-Tick der Lore — dafür, dass die Weiche prüft, ob die Lore schon steht.
     */
    @Override
    public RailShape getRailDirection(BlockState state, BlockGetter world, BlockPos pos, @Nullable AbstractMinecart cart) {
        Direction facing = state.getValue(FACING);
        if (cart == null || !(cart.level() instanceof ServerLevel level)) {
            return straight(facing);
        }
        Passage passage = passage(cart, pos, state);
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, POLL_TICKS);
        }
        Direction branch = branchSide(state);
        return passage.curve && branch != null ? curve(facing.getOpposite(), branch) : straight(facing);
    }

    /** Die laufende Durchfahrt der Lore über diese Weiche; eine neue, sobald sie eine andere Weiche befährt. */
    private static Passage passage(AbstractMinecart cart, BlockPos pos, BlockState state) {
        Passage passage = PASSAGES.get(cart);
        if (passage == null || !passage.pos.equals(pos)) {
            Direction from = cameFrom(cart);
            Direction branch = branchSide(state);
            passage = new Passage(pos.immutable(), from, branch != null && from == branch);
            PASSAGES.put(cart, passage);
        }
        return passage;
    }

    /** Die Seite, von der die Lore kommt: entgegen ihrer Bewegung. {@code null}, wenn sie steht. */
    private static @Nullable Direction cameFrom(AbstractMinecart cart) {
        double x = cart.getDeltaMovement().x;
        double z = cart.getDeltaMovement().z;
        if (x * x + z * z < 1.0E-8) {
            return null;
        }
        if (Math.abs(x) >= Math.abs(z)) {
            return x > 0 ? Direction.WEST : Direction.EAST;
        }
        return z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    // --- Ablauf: bremsen, warten, entscheiden, anschieben --------------------------------------------------------

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DEPARTING)) {
            BlockState off = state.setValue(DEPARTING, false);
            level.setBlock(pos, off, Block.UPDATE_ALL);
            updateState(off, level, pos, this);
            return;
        }
        List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, new AABB(pos).inflate(0.5),
                c -> c.isAlive() && pos.equals(c.getCurrentBlockPosOrRailBelow()));
        AbstractMinecart stopped = carts.stream().filter(c -> c.getDeltaMovement().horizontalDistance() < 0.01).findFirst().orElse(null);
        if (stopped == null) {
            if (!carts.isEmpty()) {
                level.scheduleTick(pos, this, POLL_TICKS);
            }
            return;
        }
        Passage passage = passage(stopped, pos, state);
        if (!passage.waiting) {
            passage.waiting = true;
            level.scheduleTick(pos, this, PAUSE_TICKS);
            return;
        }
        Direction facing = state.getValue(FACING);
        Direction branch = branchSide(state);
        Direction exit;
        if (branch != null && passage.from == branch) {
            exit = facing.getOpposite();
        } else if (passage.from == facing) {
            exit = facing.getOpposite();
        } else {
            passage.curve = branch != null && matches(level, pos, branch, stopped);
            exit = passage.curve ? branch : facing;
        }
        BlockState departing = state.setValue(DEPARTING, true);
        level.setBlock(pos, departing, Block.UPDATE_ALL);
        updateState(departing, level, pos, this);
        MarketRailBlock.nudge(level, pos, exit);
        level.scheduleTick(pos, this, DEPART_TICKS);
    }

    /** Liegt das Item der Marktwaage (gegenüber dem Abzweig) irgendwo in der Kistenlore? */
    private static boolean matches(ServerLevel level, BlockPos pos, Direction branch, AbstractMinecart cart) {
        if (!(cart instanceof MinecartChest chest)
                || !(level.getBlockEntity(pos.relative(branch.getOpposite())) instanceof MarketScaleBlockEntity scale)) {
            return false;
        }
        ItemStack filter = scale.filter();
        if (filter.isEmpty()) {
            return false;
        }
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(filter.getItem())) {
                return true;
            }
        }
        return false;
    }
}
