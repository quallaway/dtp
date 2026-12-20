package dev.dtp.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import dev.dtp.Dtp;
import dev.dtp.currency.Money;
import dev.dtp.currency.Taler;

/** Taler, Beutel und Säcke zeigen ihren Wert — den des ganzen Stapels, ab zwei Stück mit Einzelwert dahinter. */
@EventBusSubscriber(modid = Dtp.MODID, value = Dist.CLIENT)
public final class TalerTooltip {
    private TalerTooltip() {
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Taler taler = Taler.of(stack);
        if (taler == null) {
            return;
        }
        Component line = stack.getCount() > 1
                ? Component.translatable("dtp.taler.value_each", Money.component(Taler.valueOf(stack)), Money.format(taler.value))
                : Component.translatable("dtp.taler.value", Money.component(taler.value));
        event.getToolTip().add(1, line.copy().withStyle(ChatFormatting.GRAY));
    }
}
