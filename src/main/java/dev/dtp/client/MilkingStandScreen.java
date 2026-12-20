package dev.dtp.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import dev.dtp.block.MilkingStandBlockEntity;
import dev.dtp.menu.MilkingStandMenu;

/**
 * Fenster des Melkstands im Vanilla-Stil: oben das Fach für leere Eimer, darunter ein Pfeil und das Milchfach,
 * daneben je eine Beschriftung. Leere Fächer erklären per Tooltip, was hineingehört bzw. herauskommt.
 */
public class MilkingStandScreen extends AbstractContainerScreen<MilkingStandMenu> {
    private static final Identifier CONTAINER = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    /** Ab hier der Inventarteil der Kistentextur; die Inventarslots liegen 14 px tiefer (y = 84). */
    private static final int INVENTORY_TOP = 70;
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int ARROW = 0xFF8B8B8B;

    public MilkingStandScreen(MilkingStandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, INVENTORY_TOP + 96);
        this.inventoryLabelY = INVENTORY_TOP + 3;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        // Wie TwoSlotScreen: Kopfzeile der Kistentextur, eine leere Zeile gestreckt, dann das Inventar.
        g.blit(RenderPipelines.GUI_TEXTURED, CONTAINER, leftPos, topPos, 0.0F, 0.0F, imageWidth, 17, 256, 256);
        for (int y = 17; y < INVENTORY_TOP; y++) {
            g.blit(RenderPipelines.GUI_TEXTURED, CONTAINER, leftPos, topPos + y, 0.0F, 16.0F, imageWidth, 1, 256, 256);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, CONTAINER, leftPos, topPos + INVENTORY_TOP, 0.0F, 126.0F, imageWidth, 96, 256, 256);
        slotFrame(g, MilkingStandMenu.SLOT_X, MilkingStandMenu.BUCKETS_Y);
        slotFrame(g, MilkingStandMenu.SLOT_X, MilkingStandMenu.MILK_Y);
        // Pfeil nach unten zwischen den Fächern: Schaft und Spitze.
        int cx = leftPos + MilkingStandMenu.SLOT_X + 8;
        int top = topPos + MilkingStandMenu.BUCKETS_Y + 19;
        g.fill(cx - 1, top, cx + 1, top + 5, ARROW);
        for (int i = 0; i < 4; i++) {
            g.fill(cx - 4 + i, top + 5 + i, cx + 4 - i, top + 6 + i, ARROW);
        }
    }

    /** Ein Slot-Rahmen aus der Kistentextur, um die Item-Position herum. */
    private void slotFrame(GuiGraphicsExtractor g, int x, int y) {
        g.blit(RenderPipelines.GUI_TEXTURED, CONTAINER, leftPos + x - 1, topPos + y - 1, 7.0F, 17.0F, 18, 18, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        int x = MilkingStandMenu.SLOT_X + 22;
        g.text(font, Component.translatable("dtp.milking_stand.slot.buckets"), x, MilkingStandMenu.BUCKETS_Y + 4, LABEL_COLOR, false);
        g.text(font, Component.translatable("dtp.milking_stand.slot.milk"), x, MilkingStandMenu.MILK_Y + 4, LABEL_COLOR, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty() && hoveredSlot.index < MilkingStandBlockEntity.SIZE) {
            String key = hoveredSlot.index == MilkingStandBlockEntity.BUCKETS ? "dtp.milking_stand.slot.buckets.hint" : "dtp.milking_stand.slot.milk.hint";
            g.setTooltipForNextFrame(font.split(Component.translatable(key), 170), mouseX, mouseY);
        }
    }
}
