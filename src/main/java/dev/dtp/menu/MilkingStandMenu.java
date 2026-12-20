package dev.dtp.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.dtp.block.MilkingStandBlockEntity;
import dev.dtp.registry.ModMenus;

/**
 * Fenster des Melkstands, wie der Ofen: oben das Fach für leere Eimer, darunter die Milch. In das Milchfach legt man
 * nichts hinein; Shift-Klick schiebt leere Eimer nach oben und Milch zurück ins Inventar.
 */
public class MilkingStandMenu extends AbstractContainerMenu {
    public static final int SLOT_X = 80;
    public static final int BUCKETS_Y = 20;
    public static final int MILK_Y = 50;
    private static final int SLOTS = MilkingStandBlockEntity.SIZE;
    private static final int INV_START = SLOTS;
    private static final int INV_END = INV_START + 36;

    private final Container container;

    public MilkingStandMenu(int id, Inventory inventory, Container container) {
        super(ModMenus.MILKING_STAND.get(), id);
        checkContainerSize(container, SLOTS);
        this.container = container;
        addSlot(new Slot(container, MilkingStandBlockEntity.BUCKETS, SLOT_X, BUCKETS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BUCKET);
            }
        });
        addSlot(new Slot(container, MilkingStandBlockEntity.MILK, SLOT_X, MILK_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addStandardInventorySlots(inventory, 8, 84);
    }

    public static MilkingStandMenu fromNetwork(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        buf.readBlockPos();
        return new MilkingStandMenu(id, inventory, new SimpleContainer(SLOTS));
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!stack.is(Items.BUCKET)
                || !moveItemStackTo(stack, MilkingStandBlockEntity.BUCKETS, MilkingStandBlockEntity.BUCKETS + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == clicked.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return clicked;
    }
}
