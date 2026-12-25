package com.carmesim;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import java.util.List;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

@Mod(Carmesim.ID)
public class Carmesim {
    public static final String ID = "carmesim";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> LANCA = quinque("lanca", 4, -2.4F);
    public static final RegistryObject<Item> MARTELO = quinque("martelo", 7, -3.1F);
    public static final RegistryObject<Item> CANHAO = quinque("canhao", 3, -2.8F);
    public static final RegistryObject<Item> ESCUDO = quinque("escudo", 2, -2.4F);
    public static final RegistryObject<Item> FOICE = ITEMS.register("foice_cacador",
            () -> new SwordItem(Tiers.IRON, 5, -2.6F, new Item.Properties()));
    public static final RegistryObject<Item> SORO_VORAX = ITEMS.register("soro_vorax",
            () -> new SerumItem(Race.VORAX));
    public static final RegistryObject<Item> SORO_HUMANO = ITEMS.register("soro_humano",
            () -> new SerumItem(Race.HUMANO));

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<Block> CAFE_BOARD = board("quadro_cafe", false);
    public static final RegistryObject<Block> CCG_BOARD = board("quadro_ccg", true);
    public static final List<RegistryObject<Item>> MASKS = List.of(mask(1), mask(2), mask(3));

    private static RegistryObject<Block> board(String name, boolean ccg) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new BoardBlock(ccg));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Item> mask(int model) {
        return ITEMS.register("mascara_" + model, () -> new MaskItem(model));
    }

    public static final RegistryObject<Item> KAKUHOU = ITEMS.register("kakuhou", OrganDropItem::new);
    public static final RegistryObject<Item> KAGUNE_ITEM = ITEMS.register("kagune_extraida", OrganDropItem::new);

    /** Ordem: casual, reforçada, blindada; cada uma com casaco, calça e botas. */
    public static final List<RegistryObject<Item>> CLOTHES = new java.util.ArrayList<>();

    static {
        String[] tiers = {"casual", "reforcada", "blindada"};
        ArmorMaterial[] materials = {ArmorMaterials.LEATHER, ArmorMaterials.CHAIN, ArmorMaterials.IRON};
        String[] names = {"casaco", "calca", "botas"};
        ArmorItem.Type[] types = {ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        for (int t = 0; t < 3; t++) {
            for (int k = 0; k < 3; k++) {
                String tier = tiers[t];
                ArmorMaterial material = materials[t];
                ArmorItem.Type type = types[k];
                CLOTHES.add(ITEMS.register(names[k] + "_" + tier, () -> new ClothingItem(material, type, tier)));
            }
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.carmesim"))
            .icon(() -> new ItemStack(SORO_VORAX.get()))
            .displayItems((params, out) -> {
                out.accept(SORO_VORAX.get());
                out.accept(SORO_HUMANO.get());
                for (Weapon w : Weapon.values()) out.accept(w.item());
                MASKS.forEach(m -> out.accept(m.get()));
                out.accept(CAFE_BOARD.get());
                out.accept(CCG_BOARD.get());
                out.accept(KAKUHOU.get());
                out.accept(KAGUNE_ITEM.get());
                CLOTHES.forEach(c -> out.accept(c.get()));
                ModEntities.EGGS.forEach(egg -> out.accept(egg.get()));
            })
            .build());

    private static RegistryObject<Item> quinque(String name, int damage, float speed) {
        return ITEMS.register(name, () -> new SwordItem(Tiers.IRON, damage, speed, new Item.Properties()));
    }

    public Carmesim() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        ModEntities.register(bus);
        ModStructures.register(bus);
        ModSounds.SOUNDS.register(bus);
        Net.register();
    }
}
