package me.desht.modularrouters.porting.items;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

public class ItemStackHandler implements IItemHandlerModifiable {
    protected NonNullList<ItemStack> stacks;

    public ItemStackHandler() {
        this(1);
    }

    public ItemStackHandler(int size) {
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    public ItemStackHandler(NonNullList<ItemStack> stacks) {
        this.stacks = stacks;
    }

    public void setSize(int size) {
        NonNullList<ItemStack> resized = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(size, stacks.size()); i++) {
            resized.set(i, stacks.get(i));
        }
        stacks = resized;
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        stacks.set(slot, stack);
        onContentsChanged(slot);
    }

    @Override
    public int getSlots() {
        return stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        validateSlotIndex(slot);
        return stacks.get(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (!isItemValid(slot, stack)) return stack;

        validateSlotIndex(slot);
        ItemStack existing = stacks.get(slot);
        int limit = Math.min(getSlotLimit(slot), getStackLimit(slot, stack));

        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(stack, existing)) return stack;
            limit -= existing.getCount();
        }
        if (limit <= 0) return stack;

        int inserted = Math.min(stack.getCount(), limit);
        if (!simulate) {
            if (existing.isEmpty()) {
                stacks.set(slot, inserted == stack.getCount() ? stack.copy() : stack.copyWithCount(inserted));
            } else {
                existing.grow(inserted);
            }
            onContentsChanged(slot);
        }
        return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        validateSlotIndex(slot);

        ItemStack existing = stacks.get(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;

        int extracted = Math.min(amount, existing.getCount());
        if (!simulate) {
            if (extracted == existing.getCount()) {
                stacks.set(slot, ItemStack.EMPTY);
            } else {
                existing.shrink(extracted);
            }
            onContentsChanged(slot);
        }
        return existing.copyWithCount(extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    protected int getStackLimit(int slot, ItemStack stack) {
        return stack.getMaxStackSize();
    }

    protected void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= stacks.size()) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range [0," + stacks.size() + ")");
        }
    }

    protected void onContentsChanged(int slot) {
    }

    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte("Slot", (byte) i);
                try {
                    itemTag.put("Stack", stack.save(provider));
                } catch (IllegalStateException e) {
                    throw new IllegalStateException("Failed to serialize item handler stack slot=" + i
                            + " item=" + BuiltInRegistries.ITEM.getKey(stack.getItem())
                            + " count=" + stack.getCount()
                            + " components=" + stack.getComponents(), e);
                }
                items.add(itemTag);
            }
        }
        tag.put("Items", items);
        tag.putInt("Size", stacks.size());
        return tag;
    }

    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        int size = tag.contains("Size", Tag.TAG_INT) ? tag.getInt("Size") : stacks.size();
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
        ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getByte("Slot") & 0xff;
            if (slot >= 0 && slot < stacks.size()) {
                ItemStack.parse(provider, itemTag.getCompound("Stack")).ifPresent(stack -> stacks.set(slot, stack));
            }
        }
    }

    public ItemStackHandler copy() {
        NonNullList<ItemStack> copied = NonNullList.withSize(stacks.size(), ItemStack.EMPTY);
        for (int i = 0; i < stacks.size(); i++) copied.set(i, stacks.get(i).copy());
        return new ItemStackHandler(copied);
    }

    public ItemContainerContents asContainerContents() {
        List<ItemStack> copy = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) copy.add(stack.copy());
        return ItemContainerContents.fromItems(copy);
    }

    public void fillFrom(ItemContainerContents contents) {
        List<ItemStack> items = contents.stream().toList();
        for (int i = 0; i < stacks.size(); i++) {
            stacks.set(i, i < items.size() ? items.get(i).copy() : ItemStack.EMPTY);
        }
    }
}
