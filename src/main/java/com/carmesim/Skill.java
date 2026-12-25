package com.carmesim;

import javax.annotation.Nullable;

/** Árvore de habilidades. race == null vale para as duas raças. */
public enum Skill {
    FORCA("Força", "+8% de dano por nível", null, 3, 1),
    DEFESA("Defesa", "-7% de dano recebido por nível", null, 3, 1),
    VELOCIDADE("Velocidade", "+5% de velocidade por nível", null, 3, 1),
    FOME("Fome Voraz", "Recupera vida ao matar", Race.VORAX, 1, 3),
    REGEN("Super Regeneração", "Cura vida e partes mais rápido", Race.VORAX, 1, 3),
    FRENESI("Frenesi", "Tecla B: força e velocidade", Race.VORAX, 1, 3),
    TATICA("Treino Tático", "Recarga 25% menor", Race.HUMANO, 1, 3),
    SOCORRO("Primeiros Socorros", "Metade da chance de perder partes", Race.HUMANO, 1, 3),
    ADRENALINA("Adrenalina", "Tecla B: velocidade e resistência", Race.HUMANO, 1, 3);

    public final String label, description;
    @Nullable
    public final Race race;
    public final int max, cost;

    Skill(String label, String description, @Nullable Race race, int max, int cost) {
        this.label = label;
        this.description = description;
        this.race = race;
        this.max = max;
        this.cost = cost;
    }
}
