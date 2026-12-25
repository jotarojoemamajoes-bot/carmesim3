package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Carmesim.ID);
    public static final List<RegistryObject<Item>> EGGS = new ArrayList<>();

    public static final RegistryObject<EntityType<GhoulEntity>> GHOUL = mob("ghoul", GhoulEntity::new);
    public static final RegistryObject<EntityType<HumanEntity>> HUMAN = mob("humano", HumanEntity::new);
    public static final RegistryObject<EntityType<CcgEntity>> CCG = mob("agente_ccg", CcgEntity::new);
    public static final RegistryObject<EntityType<NpcEntity>> WAITER = mob("garcom", NpcEntity::new);
    public static final RegistryObject<EntityType<NpcEntity>> TRAINER = mob("treinador", NpcEntity::new);
    public static final RegistryObject<EntityType<NpcEntity>> MASKER = mob("mascareiro", NpcEntity::new);
    public static final RegistryObject<EntityType<NpcEntity>> DOCTOR = mob("medico", NpcEntity::new);
    public static final RegistryObject<EntityType<NpcEntity>> MERCHANT = mob("mercante", NpcEntity::new);

    static {
        egg("ghoul", GHOUL, 0x1A1A1A, 0xC0102A);
        egg("humano", HUMAN, 0xC68E6A, 0x2E5A88);
        egg("agente_ccg", CCG, 0xE8E8E8, 0x20242C);
        egg("garcom", WAITER, 0x3B2416, 0xF2F2F2);
        egg("treinador", TRAINER, 0x20242C, 0xD4A017);
        egg("mascareiro", MASKER, 0x2A0F2E, 0xE8E8E8);
        egg("medico", DOCTOR, 0xF4F4F4, 0xC81E1E);
        egg("mercante", MERCHANT, 0x2E6B4F, 0xE0B040);
    }

    private static <T extends CarmesimMob> RegistryObject<EntityType<T>> mob(String name, EntityType.EntityFactory<T> factory) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(0.6F, 1.95F).clientTrackingRange(8).build(name));
    }

    private static <T extends CarmesimMob> void egg(String name, RegistryObject<EntityType<T>> type, int base, int spots) {
        EGGS.add(Carmesim.ITEMS.register(name + "_spawn_egg",
                () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties())));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(ModEntities::attributes);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(GHOUL.get(), CarmesimMob.attributes().build());
        event.put(HUMAN.get(), CarmesimMob.attributes().build());
        event.put(CCG.get(), CarmesimMob.attributes().build());
        event.put(WAITER.get(), CarmesimMob.attributes().build());
        event.put(TRAINER.get(), CarmesimMob.attributes().build());
        event.put(MASKER.get(), CarmesimMob.attributes().build());
        event.put(DOCTOR.get(), CarmesimMob.attributes().build());
        event.put(MERCHANT.get(), CarmesimMob.attributes().build());
    }
}
