package com.carmesim;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Kakuhou ou kagune retirados de um ghoul; guardam o tipo. */
public class OrganDropItem extends Item {
    public OrganDropItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static ItemStack of(Item item, Organ organ) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putInt("organ", organ.ordinal());
        return stack;
    }

    public static Organ organ(ItemStack stack) {
        int index = stack.hasTag() ? stack.getTag().getInt("organ") : 0;
        return Organ.values()[Math.floorMod(index, Organ.values().length)];
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Tipo: " + organ(stack).label));
    }
}
