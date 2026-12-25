package com.carmesim;

public enum BodyPart {
    BRACO_D("braço direito", true), BRACO_E("braço esquerdo", true),
    PERNA_D("perna direita", true), PERNA_E("perna esquerda", true),
    OLHO("olho", false), PULMAO("pulmão", false), RIM("rim", false);

    public final String label;
    public final boolean limb;

    BodyPart(String label, boolean limb) {
        this.label = label;
        this.limb = limb;
    }

    public int bit() { return 1 << ordinal(); }
}
