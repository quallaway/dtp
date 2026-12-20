package dev.dtp.client;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import dev.dtp.Dtp;
import dev.dtp.beacon.BeaconEffectSync;
import dev.dtp.upgrade.ServerUpgrade;
import dev.dtp.upgrade.UpgradeIcon;

/**
 * Effektzeile oben rechts: alle Beacon-Effekte, die an der eigenen Position wirken — die Vanilla-basierten (Sprungkraft,
 * Nachtsicht …, die der Beacon ohne eigenes Symbol vergibt) und die eigenen (Imker, Landwirtschaft, Stallmeister …).
 * Die Zeile liegt unter den Vanilla-Statuseffekten (positive oben, negative darunter) im Rahmen der Beacon-Effekte.
 * Mit F1 ausgeblendet, ebenso in Fenstern, die die Effekte selbst zeigen.
 */
@EventBusSubscriber(modid = Dtp.MODID, value = Dist.CLIENT)
public final class BeaconEffectsHud {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("hud/effect_background_ambient");
    private static final int BOX = 24;
    private static final int STEP = 25;
    private static final int ROW = 26;

    private BeaconEffectsHud() {
    }

    @SubscribeEvent
    static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EFFECTS, Identifier.fromNamespaceAndPath(Dtp.MODID, "beacon_effects"), BeaconEffectsHud::render);
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BeaconEffectSync.clearClient();
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        List<ServerUpgrade> effects = BeaconEffectSync.clientEffects();
        if (player == null || effects.isEmpty() || mc.gui.hud.isHidden()
                || mc.gui.screen() != null && mc.gui.screen().showsActiveEffects()) {
            return;
        }
        // Gleiche Zeilen wie Vanilla: positive Effekte in der ersten, negative in der zweiten Zeile.
        boolean beneficial = false;
        boolean harmful = false;
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.showIcon() && IClientMobEffectExtensions.of(instance).isVisibleInGui(instance)) {
                if (instance.getEffect().value().isBeneficial()) {
                    beneficial = true;
                } else {
                    harmful = true;
                }
            }
        }
        int y = 1 + (mc.isDemo() ? 15 : 0) + (harmful ? 2 * ROW : beneficial ? ROW : 0);
        int x = g.guiWidth();
        for (ServerUpgrade effect : effects) {
            x -= STEP;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, BOX, BOX);
            UpgradeIcon icon = effect.effect != null ? UpgradeIcon.sprite(Hud.getMobEffectSprite(effect.effect))
                    : UpgradeIcon.item(BuiltInRegistries.ITEM.getKey(effect.icon));
            Gui.icon(g, icon, x, y, BOX, 1.0f);
        }
    }
}
