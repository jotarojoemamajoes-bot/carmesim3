package com.carmesim;

public enum Race {
    NENHUMA("Sem raça"), HUMANO("Humano"), VORAX("Ghoul");

    public final String label;

    Race(String label) { this.label = label; }
}
