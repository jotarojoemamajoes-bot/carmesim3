package com.carmesim;

public enum Organ {
    LAMINA("Lâmina", "Corte Veloz", "Redemoinho", 6),
    CHICOTE("Chicote", "Puxão", "Varredura", 5),
    ESPINHOS("Espinhos", "Lança Distante", "Chuva de Espinhos", 4),
    CARAPACA("Carapaça", "Endurecer", "Impacto", 7),
    CAUDA("Cauda", "Estocada", "Golpe Esmagador", 7);

    public final String label, skill1, skill2;

    /** Dano somado ao soco enquanto a kagune está ativa. */
    public final int melee;

    Organ(String label, String skill1, String skill2, int melee) {
        this.melee = melee;
        this.label = label;
        this.skill1 = skill1;
        this.skill2 = skill2;
    }
}
