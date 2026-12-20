package dev.dtp.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import dev.dtp.DtpConfig;
import dev.dtp.menu.MilkingStandMenu;
import dev.dtp.registry.ModAttachments;
import dev.dtp.registry.ModBlocks;

/**
 * Inhalt und Arbeit des Melkstands, aufgebaut wie ein Ofen: Fach 0 nimmt leere Eimer, Fach 1 den fertigen Milcheimer
 * (Milch stapelt nicht, ein Trichter darunter holt ihn ab). Einmal pro Sekunde sucht er
 * vor seiner Front eine erwachsene Kuh, deren Abklingzeit abgelaufen ist, und macht aus einem leeren Eimer einen
 * Milcheimer. Die Abklingzeit hängt an der Kuh ({@link ModAttachments#MILKED_AT}), nicht am Stand — zwei Stände an
 * derselben Kuh melken nicht doppelt.
 */
public class MilkingStandBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int BUCKETS = 0;
    public static final int MILK = 1;
    public static final int SIZE = 2;
    /** Prüfabstand in Ticks. */
    public static final int CHECK_TICKS = 20;

    private static final int[] SLOTS_FOR_INPUT = {BUCKETS};
    private static final int[] SLOTS_FOR_DOWN = {MILK};

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public MilkingStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MILKING_STAND_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MilkingStandBlockEntity stand) {
        if (level instanceof ServerLevel serverLevel && (level.getGameTime() + pos.asLong()) % CHECK_TICKS == 0) {
            stand.tryMilk(serverLevel, state);
        }
    }

    /** Melkt einmal, falls möglich. @return ob gemolken wurde */
    public boolean tryMilk(ServerLevel level, BlockState state) {
        if (!items.get(MILK).isEmpty() || !items.get(BUCKETS).is(Items.BUCKET)) {
            return false;
        }
        AbstractCow cow = cowInFront(level, state);
        if (cow == null) {
            return false;
        }
        cow.setData(ModAttachments.MILKED_AT, level.getGameTime());
        items.get(BUCKETS).shrink(1);
        items.set(MILK, new ItemStack(Items.MILK_BUCKET));
        level.playSound(null, cow.getX(), cow.getY(), cow.getZ(), SoundEvents.COW_MILK, SoundSource.BLOCKS, 1.0f, 1.0f);
        setChanged();
        return true;
    }

    /** Die erste erwachsene Kuh im Block vor der Front, deren Abklingzeit abgelaufen ist. */
    public @Nullable AbstractCow cowInFront(ServerLevel level, BlockState state) {
        BlockPos front = worldPosition.relative(state.getValue(MilkingStandBlock.FACING));
        long cooldown = DtpConfig.MILKING_COOLDOWN.get() * 20L;
        long now = level.getGameTime();
        for (AbstractCow cow : level.getEntitiesOfClass(AbstractCow.class, new AABB(front))) {
            long milkedAt = cow.getData(ModAttachments.MILKED_AT);
            if (cow.isAlive() && !cow.isBaby() && (milkedAt < 0 || now - milkedAt >= cooldown)) {
                return cow;
            }
        }
        return null;
    }

    /** Von Hand und per Hopper: leere Eimer nur ins Eingangsfach, Milch nur in die Ausgabe. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == BUCKETS ? stack.is(Items.BUCKET) : stack.is(Items.MILK_BUCKET);
    }

    @Override
    public int[] getSlotsForFace(Direction direction) {
        return direction == Direction.DOWN ? SLOTS_FOR_DOWN : SLOTS_FOR_INPUT;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return slot == BUCKETS && stack.is(Items.BUCKET);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return direction == Direction.DOWN && slot == MILK;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.dtp.milking_stand");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new MilkingStandMenu(containerId, inventory, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }
}
