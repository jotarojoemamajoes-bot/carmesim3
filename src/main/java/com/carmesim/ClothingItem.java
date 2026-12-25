package com.carmesim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Roupas que protegem: casual, reforçada e blindada. */
public class ClothingItem extends ArmorItem {
    private final String tier;

    public ClothingItem(ArmorMaterial material, ArmorItem.Type type, String tier) {
        super(material, type, new Item.Properties());
        this.tier = tier;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
        return Carmesim.ID + ":textures/models/armor/roupa_" + tier + "_layer_" + layer + ".png";
    }
}
