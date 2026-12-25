package com.carmesim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Máscara: quem não viu seu rosto não reconhece você. */
public class MaskItem extends ArmorItem {
    private final int model;

    public MaskItem(int model) {
        super(ArmorMaterials.LEATHER, ArmorItem.Type.HELMET, new Item.Properties());
        this.model = model;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return Carmesim.ID + ":textures/models/armor/mascara_" + model + ".png";
    }
}
