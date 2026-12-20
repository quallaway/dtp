package dev.dtp.beacon;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import dev.dtp.Dtp;
import dev.dtp.upgrade.ServerUpgrade;

/**
 * Welche Beacon-Effekte an der Position eines Spielers wirken, auch auf seinem Client — für die Effektzeile oben rechts
 * ({@code BeaconEffectsHud}). Eigene Effekte wie Imker oder Stallmeister sind keine Statuseffekte, der Client wüsste
 * sonst nichts von ihnen. Der Server schickt den Stand im Takt von {@link BeaconLogic#applyEffects} (80 Ticks), aber
 * nur, wenn er sich für den Spieler geändert hat.
 */
@EventBusSubscriber(modid = Dtp.MODID)
public final class BeaconEffectSync {
    /** Serverseitig: zuletzt an jeden Spieler gesendeter Stand. */
    private static final Map<UUID, Set<ServerUpgrade>> SENT = new ConcurrentHashMap<>();
    /** Clientseitig: zuletzt empfangener Stand, in fester Reihenfolge (wie {@link ServerUpgrade}). */
    private static volatile List<ServerUpgrade> clientEffects = List.of();

    private BeaconEffectSync() {
    }

    public record Payload(List<String> effects) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Dtp.MODID, "beacon_effects"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Payload::effects,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }

        public static void handle(Payload payload, IPayloadContext context) {
            clientEffects = payload.effects().stream().map(ServerUpgrade::byId).filter(Objects::nonNull)
                    .filter(ServerUpgrade::isEffect).toList();
        }
    }

    /** Schickt dem Spieler seine Effekte, wenn sie sich seit dem letzten Mal geändert haben. */
    public static void update(ServerPlayer player, Set<ServerUpgrade> effects) {
        Set<ServerUpgrade> now = effects.isEmpty() ? EnumSet.noneOf(ServerUpgrade.class) : EnumSet.copyOf(effects);
        // Ohne Verbindung (Testspieler) nur merken.
        if (now.equals(SENT.put(player.getUUID(), now)) || player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new Payload(now.stream().map(u -> u.id).toList()));
    }

    /** Für Tests: der zuletzt an diesen Spieler gesendete Stand, leer, wenn noch nichts gesendet wurde. */
    public static Set<ServerUpgrade> sent(ServerPlayer player) {
        return SENT.getOrDefault(player.getUUID(), Set.of());
    }

    /** Für den Client: die Effekte an der eigenen Position. */
    public static List<ServerUpgrade> clientEffects() {
        return clientEffects;
    }

    /** Für den Client beim Verlassen der Welt. */
    public static void clearClient() {
        clientEffects = List.of();
    }

    /** Nach dem Einloggen schickt der nächste Durchlauf den Stand neu, auch wenn er sich nicht geändert hat. */
    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
