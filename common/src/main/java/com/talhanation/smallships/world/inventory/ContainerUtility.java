package com.talhanation.smallships.world.inventory;

import com.talhanation.smallships.world.entity.ship.ContainerShip;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ContainerUtility {
    public static void openShipMenu(Player player, ContainerShip containerShip) {
        com.talhanation.smallships.world.inventory.fabric.ContainerUtilityImpl.openShipMenu(player, containerShip);
    }

    public static void loadAllItems(CompoundTag tag, NonNullList<ItemStack> itemStacks, HolderLookup.Provider levelRegistry) {
        ListTag listTag = tag.getList("Items").orElseGet(ListTag::new);
        var ops = levelRegistry.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);

        for (int i = 0; i < listTag.size(); ++i) {
            CompoundTag compoundTag = listTag.getCompound(i).orElse(null);
            if (compoundTag == null) continue;
            short slot = compoundTag.getShortOr("Slot", (short) -1);
            if (slot >= 0 && slot < itemStacks.size()) {
                itemStacks.set(slot, ItemStack.CODEC.parse(ops, compoundTag).result().orElse(ItemStack.EMPTY));
            }
        }
    }

    public static void saveAllItems(CompoundTag tag, NonNullList<ItemStack> itemStacks, HolderLookup.Provider levelRegistry) {
        ListTag listTag = new ListTag();
        var ops = levelRegistry.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);

        for (int i = 0; i < itemStacks.size(); ++i) {
            ItemStack itemStack = itemStacks.get(i);
            if (!itemStack.isEmpty()) {
                short slot = (short) i;
                ItemStack.CODEC.encodeStart(ops, itemStack).result().ifPresent(encoded -> {
                    if (encoded instanceof CompoundTag compound) {
                        compound.putShort("Slot", slot);
                        listTag.add(compound);
                    }
                });
            }
        }

        tag.put("Items", listTag);
    }
}
