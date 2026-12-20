package dev.dtp.contraband;

import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.AABB;

/**
 * Jetpack: trägt den Spieler {@code seconds} lang beschleunigend nach oben, mit Standardwerten rund 65 Blöcke. Um die
 * Landung kümmert er sich selbst.
 * <p>
 * Der Schub ist der Vanilla-Effekt <i>Schweben</i> mit der Stufe {@code strength}, unsichtbar und ohne Symbol. Vanilla
 * nähert die Steiggeschwindigkeit je Tick um ein Fünftel an {@code 0.05 × (Stufe + 1)} an. Das gibt das Beschleunigen
 * von selbst, und der Client rechnet es flüssig vor. Die Flug-Prüfung des Servers nimmt <i>Schweben</i> aus. Solange es
 * wirkt, öffnet sich die Elytra nicht (Vanilla {@code canGlide}); ein Gleitflug wird unterbrochen, danach kann der
 * Spieler sie wieder öffnen. Die Fallhöhe zählt erst ab dem Ende des Schubs.
 * <p>
 * Verweigert (ohne Kosten, ohne Meldung, nur Rauch und Zischen) wird die Zündung unter einer Decke in {@code clearance}
 * Blöcken, in Wasser und Lava (dort wirkt <i>Schweben</i> nicht), im Kreativflug und auf einem Reittier.
 */
public class JetpackItem extends ContrabandItem {
    public static final ContrabandDefinition DEFAULTS = new ContrabandDefinition(12, 1, 6.0, 300, false,
            Map.of("strength", 26.0, "seconds", 2.5, "clearance", 3.0));

    public JetpackItem(Properties properties) {
        super(properties, DEFAULTS);
    }

    @Override
    protected UseOutcome activate(ServerLevel level, Player player, ItemStack stack, ContrabandDefinition def) {
        int strength = (int) Math.clamp(def.param("strength", 26.0), 0.0, 127.0);
        int ticks = (int) Math.round(Math.clamp(def.param("seconds", 2.5), 0.25, 10.0) * 20.0);
        double clearance = Math.clamp(def.param("clearance", 3.0), 0.0, 16.0);
        if (!canLaunch(level, player, clearance)) {
            fizzle(level, player);
            return UseOutcome.SILENT;
        }
        player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, ticks, strength, false, false, false));
        fountain(level, player);
        steamColumn(level, player, ticks);
        return UseOutcome.USED;
    }

    /** Ob der Schub hier etwas bewirkt: kein Kreativflug, kein Reittier, keine Flüssigkeit, frei über dem Kopf. */
    public static boolean canLaunch(ServerLevel level, Player player, double clearance) {
        if (player.getAbilities().flying || player.isPassenger() || player.isInLiquid()) {
            return false;
        }
        return hasClearance(level, player, clearance);
    }

    /** Ob über dem Kopf {@code clearance} Blöcke ohne Kollision frei sind. */
    public static boolean hasClearance(ServerLevel level, Player player, double clearance) {
        if (clearance <= 0.0) {
            return true;
        }
        AABB box = player.getBoundingBox();
        AABB above = new AABB(box.minX, box.maxY, box.minZ, box.maxX, box.maxY + clearance, box.maxZ).deflate(0.01);
        return level.noBlockCollision(player, above);
    }

    /** Geysir beim Start: eine Dampffontäne aus den Füßen und ein Spritzring, dazu Zischen und Rauschen. */
    private static void fountain(ServerLevel level, Player player) {
        RandomSource random = player.getRandom();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        for (int i = 0; i < 40; i++) {
            // count 0: die Offsets sind die Geschwindigkeit des einzelnen Partikels — hier steil nach oben.
            level.sendParticles(ParticleTypes.CLOUD, x + random.nextGaussian() * 0.15, y, z + random.nextGaussian() * 0.15, 0,
                    random.nextGaussian() * 0.04, 0.4 + random.nextDouble() * 0.5, random.nextGaussian() * 0.04, 1.0);
        }
        level.sendParticles(ParticleTypes.SPLASH, x, y + 0.1, z, 60, 0.6, 0.05, 0.6, 0.3);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, x, y, z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    /** Dampfsäule unter dem Spieler für die Dauer des Schubs, alle 10 Ticks über die zuletzt geflogene Strecke verteilt. */
    private static void steamColumn(ServerLevel level, Player player, int ticks) {
        double[] lastY = { player.getY() };
        Lingering.forPlayer(level, player, ticks, sp -> {
            double top = sp.getY();
            double bottom = Math.min(lastY[0], top);
            int points = (int) Math.clamp((top - bottom) * 3.0, 4.0, 48.0);
            for (int i = 0; i < points; i++) {
                double py = bottom + (top - bottom) * i / points;
                level.sendParticles(i % 3 == 0 ? ParticleTypes.WHITE_SMOKE : ParticleTypes.CLOUD,
                        sp.getX(), py, sp.getZ(), 1, 0.15, 0.1, 0.15, 0.01);
            }
            lastY[0] = top;
        });
    }

    /** Fehlzündung: ein Rauchwölkchen und ein kurzes Zischen, keine Meldung. */
    private static void fizzle(ServerLevel level, Player player) {
        level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.3, player.getZ(), 8, 0.2, 0.1, 0.2, 0.01);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 1.6F);
    }

    @Override
    protected SoundEvent useSound() {
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        builder.accept(Component.translatable("item.dtp.jetpack.hint").withStyle(ChatFormatting.GRAY));
    }
}
