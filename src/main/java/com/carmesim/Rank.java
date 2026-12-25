package com.carmesim;

/** Graus no estilo dos mods de feitiçaria: 4 é o mais fraco. */
public enum Rank {
    QUATRO("Nível 4", 0, 1.0F, 0),
    TRES("Nível 3", 100, 1.25F, 2),
    DOIS("Nível 2", 300, 1.5F, 4),
    UM("Nível 1", 700, 1.9F, 8),
    ESPECIAL("Especial", 1500, 2.4F, 12);

    public final String label;
    public final int xp, extraHealth;
    public final float damage;

    Rank(String label, int xp, float damage, int extraHealth) {
        this.label = label;
        this.xp = xp;
        this.damage = damage;
        this.extraHealth = extraHealth;
    }

    public static Rank byIndex(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }

    public static Rank byXp(int xp) {
        Rank result = QUATRO;
        for (Rank r : values()) if (xp >= r.xp) result = r;
        return result;
    }
}
