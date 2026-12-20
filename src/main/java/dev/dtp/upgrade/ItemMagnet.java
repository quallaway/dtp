package dev.dtp.upgrade;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import dev.dtp.Dtp;

/**
 * Wie Sammel-Upgrades ihre Beute zum Spieler bringen, ohne am Aufsammeln vorbeizugehen:
 *
 * <ul>
 * <li>{@link #deliver}: Drops von Flächenabbau, Baumfällen, Vein Mining, Scheren, Fischernetz und Hacken-Ernte erscheinen als
 * Item-Entity an den Füßen des Spielers, ohne Aufsammelverzögerung. Vanilla hebt sie im nächsten Tick auf — mit
 * {@code ItemEntityPickupEvent}, also auch mit Pickup-, Filter- und Void-Upgrades anderer Mods (Sophisticated
 * Backpacks). Was nicht ins Inventar passt, bleibt liegen.</li>
 * <li>{@link #grant}: zeitweiser Magnet (Rausch, nach dem Baumfällen). Items im erweiterten Radius fliegen sichtbar
 * zum Spieler und werden bei Kontakt normal aufgehoben.</li>
 * </ul>
 *
 * Nur auf dem Server; der Magnet-Zustand ist flüchtig (Sekunden) und wird nicht gespeichert.
 */
@EventBusSubscriber(modid = Dtp.MODID)
public final class ItemMagnet {
    /** Fluggeschwindigkeit in Blöcken pro Tick. */
    public static final double PULL_SPEED = 0.35;

    private record Boost(long until, double range) {
    }

    private static final Map<UUID, Boost> ACTIVE = new HashMap<>();

    private ItemMagnet() {
    }

    /** Legt den Stapel als aufsammelbares Item an die Füße des Spielers. */
    public static void deliver(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.level().isClientSide()) {
            return;
        }
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack, 0, 0, 0);
        item.setNoPickUpDelay();
        player.level().addFreshEntity(item);
    }

    public static void deliverAll(Player player, Collection<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            deliver(player, stack);
        }
    }

    /** Gewährt einen Magneten mit {@code range} Blöcken mehr Reichweite für {@code ticks}; überlappende nehmen das Größere. */
    public static void grant(Player player, int ticks, double range) {
        if (player.level().isClientSide() || ticks <= 0 || range <= 0) {
            return;
        }
        long until = player.level().getGameTime() + ticks;
        ACTIVE.merge(player.getUUID(), new Boost(until, range),
                (old, now) -> new Boost(Math.max(old.until(), now.until()), Math.max(old.range(), now.range())));
    }

    /** Zusätzliche Reichweite gerade jetzt, 0 ohne Magnet. */
    public static double range(Player player) {
        Boost boost = ACTIVE.get(player.getUUID());
        if (boost == null) {
            return 0;
        }
        if (player.level().getGameTime() >= boost.until()) {
            ACTIVE.remove(player.getUUID());
            return 0;
        }
        return boost.range();
    }

    /** Zieht die Items im erweiterten Bereich einen Tick lang zum Spieler; gibt die Zahl der gezogenen zurück. */
    public static int pull(Player player) {
        double range = range(player);
        if (range <= 0 || player.isSpectator() || player.isDeadOrDying()) {
            return 0;
        }
        Vec3 target = player.position().add(0, player.getBbHeight() / 2, 0);
        int pulled = 0;
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(1.0 + range, 0.5 + range, 1.0 + range))) {
            if (item.isRemoved()) {
                continue;
            }
            Vec3 delta = target.subtract(item.position());
            double distance = delta.length();
            if (distance < 1.0e-3) {
                continue;
            }
            item.setDeltaMovement(delta.scale(Math.min(PULL_SPEED, distance) / distance));
            item.needsSync = true;
            pulled++;
        }
        return pulled;
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && !ACTIVE.isEmpty()) {
            pull(player);
        }
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            ACTIVE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
