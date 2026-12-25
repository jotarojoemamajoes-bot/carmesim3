package com.carmesim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Carmesim.ID);
    public static final RegistryObject<SoundEvent> KAGUNE_OPEN = sound("kagune_abrir");
    public static final RegistryObject<SoundEvent> KAGUNE_HIT = sound("kagune_golpe");
    public static final RegistryObject<SoundEvent> QUINQUE_HIT = sound("quinque_golpe");
    public static final RegistryObject<SoundEvent> PHONE = sound("telefone");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Carmesim.ID, name)));
    }
}
