package com.carmesim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Armas da CCG: uma para cada um dos 5 poderes. */
public enum Weapon {
    FOICE("Foice", "Investida", "Golpe Preciso"),
    LANCA("Lança", "Estocada", "Arremesso"),
    MARTELO("Martelo", "Quebra-Chão", "Salto Esmagador"),
    CANHAO("Canhão", "Disparo", "Rajada"),
    ESCUDO("Escudo", "Muralha", "Carga");

    public final String label, skill1, skill2;

    Weapon(String label, String skill1, String skill2) {
        this.label = label;
        this.skill1 = skill1;
        this.skill2 = skill2;
    }

    public Item item() {
        return switch (this) {
            case FOICE -> Carmesim.FOICE.get();
            case LANCA -> Carmesim.LANCA.get();
            case MARTELO -> Carmesim.MARTELO.get();
            case CANHAO -> Carmesim.CANHAO.get();
            case ESCUDO -> Carmesim.ESCUDO.get();
        };
    }

    public static Weapon of(ItemStack stack) {
        for (Weapon w : values()) if (stack.is(w.item())) return w;
        return null;
    }
}
