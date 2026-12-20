package dev.dtp.upgrade;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import dev.dtp.Dtp;

/**
 * Modul Expeditionsvorbereitung (docs/31-module-und-faehigkeiten.md): Getrunkene Tränke halten länger und bleiben
 * manchmal erhalten, Essen sättigt stärker — überall, solange das Modul steckt. Tränke bleiben Tränke: Das Modul senkt
 * den Aufwand drumherum, Beacon-Effekte sind nicht betroffen. Werte aus {@code params} im Datapack:
 * {@code potion_duration} (Prozent der normalen Dauer), {@code potion_keep_chance} und {@code saturation_bonus} (Prozent).
 */
@EventBusSubscriber(modid = Dtp.MODID)
public final class ExpeditionPrep {
    private ExpeditionPrep() {
    }

    @SubscribeEvent
    static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !active(player)) {
            return;
        }
        ItemStack used = event.getItem();
        if (used.is(Items.POTION)) {
            extendPotion(player, used);
            if (keepsPotion(player, player.getRandom().nextInt(100))) {
                event.setResultStack(used.copy());
            }
        } else {
            FoodProperties food = used.get(DataComponents.FOOD);
            if (food != null) {
                feed(player, food);
            }
        }
    }

    /** Steckt das Modul? Ohne Datapack-Eintrag wirkt es nie. */
    public static boolean active(Player player) {
        return PlayerUpgradeDefinitions.get(PlayerUpgrade.EXPEDITION) != null
                && PlayerUpgrades.level(player, PlayerUpgrade.EXPEDITION) > 0;
    }

    private static double param(String name, double fallback) {
        PlayerUpgradeDefinitions.Definition def = PlayerUpgradeDefinitions.get(PlayerUpgrade.EXPEDITION);
        return def == null ? fallback : def.param(name, fallback);
    }

    /**
     * Vergibt die Effekte des Tranks noch einmal mit verlängerter Dauer. Vanilla hat sie gerade vergeben; gleiche Stufe
     * mit längerer Dauer ersetzt den Effekt. Sofortwirkungen (Heilung, Schaden) bleiben einmalig.
     */
    public static void extendPotion(Player player, ItemStack potion) {
        PotionContents contents = potion.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return;
        }
        float scale = potion.getOrDefault(DataComponents.POTION_DURATION_SCALE, 1.0f) * (float) param("potion_duration", 200) / 100f;
        contents.forEachEffect(effect -> {
            if (!effect.getEffect().value().isInstantaneous()) {
                player.addEffect(new MobEffectInstance(effect));
            }
        }, scale);
    }

    /** @param roll Wurf von 0 bis 99; der Trank bleibt, wenn er unter der Chance liegt. */
    public static boolean keepsPotion(Player player, int roll) {
        return active(player) && roll < param("potion_keep_chance", 25);
    }

    /** Zusätzliche Sättigung, höchstens bis zur Hungerleiste (wie Vanilla). */
    public static void feed(Player player, FoodProperties food) {
        FoodData data = player.getFoodData();
        float extra = food.saturation() * (float) param("saturation_bonus", 50) / 100f;
        data.setSaturation(Math.min(data.getSaturationLevel() + extra, data.getFoodLevel()));
    }
}
