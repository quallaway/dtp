package dev.dtp.blackmarket;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import dev.dtp.Dtp;
import dev.dtp.contraband.ContrabandDefinition;
import dev.dtp.contraband.GunItem;
import dev.dtp.registry.ModItems;

/**
 * Der Schwarzmarkthändler (Todo v4, Punkt 5): ein fahrender Händler, der von Talern in Einzahlkisten angelockt wird.
 * KI, Händleroberfläche und Unsichtbarkeit in der Nacht kommen vom Vanilla-Händler. Die Angebote kommen aus den
 * Datenpack-Sets {@code dtp:blackmarket/*} (Registries {@code trade_set} und {@code villager_trade}); bezahlt wird
 * mit Silberbeuteln.
 *
 * <p>Der Händler verschwindet zu einem festen Spielzeitpunkt ({@link #expiresAt}), auch wenn sein Chunk zwischendurch
 * nicht geladen war. Sonst könnte ein vergessener Händler in einem entladenen Chunk ewig liegen bleiben.
 *
 * <p>Greift ihn ein Spieler an, wehrt er sich ({@link #defend}): Er zieht die Gun, zielt {@link #AIM_TICKS} auf den
 * Angreifer, schießt mit dem Schaden der Gun-Datei, rennt {@link #FLEE_TICKS} davon und verschwindet. Gehandelt wird
 * ab dem ersten Treffer nicht mehr.
 */
public class BlackmarketTrader extends WanderingTrader {
    public static final List<ResourceKey<TradeSet>> TRADE_SETS = List.of(
            set("blackmarket/crates"), set("blackmarket/contraband"), set("blackmarket/rare"));

    /** Zielzeit vor dem Schuss: 1 s. */
    public static final int AIM_TICKS = 20;
    /** Flucht nach dem Schuss: 10 s. */
    public static final int FLEE_TICKS = 200;

    /** Spielzeit (Overworld-Ticks), ab der der Händler verschwindet; 0 = nur Vanilla-Despawn. */
    private long expiresAt;
    /** Ticks seit dem ersten Angriff; −1 = wehrt sich nicht. */
    private int defenseTicks = -1;
    /** Wer ihn angegriffen hat. */
    private UUID attacker;
    /** Der Angreifer selbst, solange nicht neu geladen; danach per {@link #attacker} gesucht. */
    private Entity attackerEntity;

    public BlackmarketTrader(EntityType<? extends BlackmarketTrader> type, Level level) {
        super(type, level);
    }

    private static ResourceKey<TradeSet> set(String path) {
        return ResourceKey.create(Registries.TRADE_SET, Identifier.fromNamespaceAndPath(Dtp.MODID, path));
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        MerchantOffers offers = getOffers();
        BlackmarketData data = BlackmarketData.get(level.getServer());
        for (ResourceKey<TradeSet> set : TRADE_SETS) {
            addOffersWithoutRepeat(level, offers, set, data);
        }
    }

    /**
     * Wie {@code addOffersFromTradeSet}, aber ohne die Trades, die der vorige Händler aus diesem Set anbot — solange
     * danach noch genug übrig bleiben. Gezogen wird weiter gleichverteilt und ohne Beutel: Seltenes bleibt selten, nur
     * dasselbe Angebot kommt nicht zweimal hintereinander.
     */
    private void addOffersWithoutRepeat(ServerLevel level, MerchantOffers offers, ResourceKey<TradeSet> key, BlackmarketData data) {
        Optional<TradeSet> found = registryAccess().lookupOrThrow(Registries.TRADE_SET).getOptional(key);
        if (found.isEmpty()) {
            Dtp.LOGGER.warn("Missing blackmarket trade set {}", key.identifier());
            return;
        }
        TradeSet set = found.get();
        LootContext context = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(LootContextParamSets.VILLAGER_TRADE))
                .create(set.randomSequence());
        int amount = set.calculateNumberOfTrades(context);
        String setId = key.identifier().toString();
        List<String> previous = data.lastOffers(setId);
        List<Holder<VillagerTrade>> pool = new ArrayList<>();
        set.trades().forEach(pool::add);
        List<Holder<VillagerTrade>> fresh = pool.stream().filter(h -> !previous.contains(tradeId(h))).toList();
        if (fresh.size() >= amount) {
            pool = new ArrayList<>(fresh);
        }
        List<String> chosen = new ArrayList<>();
        while (chosen.size() < amount && !pool.isEmpty()) {
            Holder<VillagerTrade> trade = pool.remove(context.getRandom().nextInt(pool.size()));
            MerchantOffer offer = trade.value().getOffer(context);
            if (offer != null) {
                offers.add(offer);
                chosen.add(tradeId(trade));
            }
        }
        data.setLastOffers(setId, chosen);
    }

    private static String tradeId(Holder<VillagerTrade> trade) {
        return trade.unwrapKey().map(k -> k.identifier().toString()).orElse("");
    }

    /** Lässt den Händler {@code ticks} Spielticks bleiben. */
    public void stayFor(int ticks) {
        setDespawnDelay(ticks);
        expiresAt = level().getGameTime() + ticks;
    }

    public long expiresAt() {
        return expiresAt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && defenseTicks >= 0) {
            defend(level);
            return;
        }
        if (!level().isClientSide() && expiresAt > 0 && level().getGameTime() >= expiresAt && !isTrading()) {
            discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (defenseTicks < 0 && source.getEntity() instanceof Player player && !player.isSpectator()) {
            defenseTicks = 0;
            attacker = player.getUUID();
            attackerEntity = player;
            stopTrading();
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.GUN.get()));
            clearHome();
            stayFor(AIM_TICKS + FLEE_TICKS + 1);
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return defenseTicks >= 0 ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    /** Wehrt sich gerade gegen einen Angreifer? */
    public boolean defending() {
        return defenseTicks >= 0;
    }

    /** Ticks seit dem Angriff, −1 ohne Angriff. */
    public int defenseTicks() {
        return defenseTicks;
    }

    /** Ein Tick der Abwehr: zielen, schießen, fliehen, verschwinden. */
    private void defend(ServerLevel level) {
        Entity target = attackerEntity != null && !attackerEntity.isRemoved() ? attackerEntity
                : attacker == null ? null : level.getEntity(attacker);
        if (defenseTicks < AIM_TICKS) {
            // Steht still beim Zielen — auch gegen den Fluchtimpuls der Vanilla-Panik.
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (target != null) {
                getLookControl().setLookAt(target, 90.0F, 90.0F);
            }
        } else if (defenseTicks == AIM_TICKS) {
            if (target instanceof LivingEntity living && living.isAlive()) {
                lookAt(living, 360.0F, 360.0F);
                Vec3 from = getEyePosition();
                ContrabandDefinition def = ModItems.GUN.get().definition();
                GunItem.shoot(level, this, from, living.getEyePosition().subtract(from), GunItem.range(def), GunItem.damage(def));
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
        } else if (defenseTicks < AIM_TICKS + FLEE_TICKS) {
            if (getNavigation().isDone() || defenseTicks % 20 == 0) {
                Vec3 away = DefaultRandomPos.getPosAway(this, 16, 7, target != null ? target.position() : position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 0.7);
                }
            }
        } else {
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            discard();
            return;
        }
        defenseTicks++;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("dtp_expires_at", expiresAt);
        output.putInt("dtp_defense_ticks", defenseTicks);
        output.storeNullable("dtp_attacker", UUIDUtil.CODEC, attacker);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        expiresAt = input.getLongOr("dtp_expires_at", 0L);
        defenseTicks = input.getIntOr("dtp_defense_ticks", -1);
        attacker = input.read("dtp_attacker", UUIDUtil.CODEC).orElse(null);
    }
}
