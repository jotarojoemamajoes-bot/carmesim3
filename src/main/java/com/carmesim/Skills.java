package com.carmesim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

public final class Skills {
    private static final UUID SPEED_ID = UUID.fromString("d4e3f6c5-9ea1-4f84-8a5d-4cb06e7f8a94");
    /** XP necessário para cada ponto. */
    private static final int XP_PER_POINT = 50;

    public static int level(Player p, Skill skill) { return PlayerData.tag(p).getInt("sk_" + skill.name()); }

    public static boolean has(Player p, Skill skill) { return level(p, skill) > 0; }

    /** Pontos vêm do maior XP já alcançado, então morrer não tira habilidades. */
    public static int points(Player p) {
        int best = Math.max(PlayerData.tag(p).getInt("xpMax"), PlayerData.xp(p));
        int spent = 0;
        for (Skill s : Skill.values()) spent += level(p, s) * s.cost;
        return best / XP_PER_POINT - spent;
    }

    public static void reset(Player p) {
        for (Skill s : Skill.values()) PlayerData.tag(p).remove("sk_" + s.name());
        PlayerData.tag(p).putInt("xpMax", 0);
    }

    public static void open(ServerPlayer p) {
        int packed = 0;
        for (Skill s : Skill.values()) packed |= level(p, s) << (s.ordinal() * 2);
        Net.SkillState state = new Net.SkillState(PlayerData.race(p).ordinal(), points(p), packed);
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), state);
    }

    public static void buy(ServerPlayer p, int index) {
        if (index < 0 || index >= Skill.values().length) return;
        Skill skill = Skill.values()[index];
        if (skill.race != null && skill.race != PlayerData.race(p)) return;
        int passives = level(p, Skill.FORCA) + level(p, Skill.DEFESA) + level(p, Skill.VELOCIDADE);
        String problem = level(p, skill) >= skill.max ? "Já está no máximo."
                : points(p) < skill.cost ? "Pontos insuficientes."
                : skill.race != null && passives < 3 ? "Invista 3 pontos em passivas primeiro." : null;
        if (problem != null) {
            p.sendSystemMessage(Component.literal(problem));
        } else {
            PlayerData.tag(p).putInt("sk_" + skill.name(), level(p, skill) + 1);
        }
        open(p);
    }

    /** Habilidade única ativa (tecla B), com 60 s de recarga. */
    public static void burst(ServerPlayer p) {
        boolean ghoul = PlayerData.race(p) == Race.VORAX;
        Skill skill = ghoul ? Skill.FRENESI : Skill.ADRENALINA;
        long now = p.level().getGameTime(), ready = PlayerData.tag(p).getLong("cd3");
        String problem = !has(p, skill) ? "Desbloqueie " + skill.label + " na árvore (K)."
                : ready > now && ready - now <= 1200 ? "Recarregando: " + (ready - now + 19) / 20 + "s"
                : PlayerData.energy(p) < 30 ? "Energia insuficiente" : null;
        if (problem != null) {
            p.displayClientMessage(Component.literal(problem), true);
            return;
        }
        PlayerData.setEnergy(p, PlayerData.energy(p) - 30);
        PlayerData.tag(p).putLong("cd3", now + 1200);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
        p.addEffect(new MobEffectInstance(ghoul ? MobEffects.DAMAGE_BOOST : MobEffects.DAMAGE_RESISTANCE, 200, 1));
        p.displayClientMessage(Component.literal(skill.label + "!"), true);
        PlayerData.sync(p);
    }

    /** Passivas aplicadas todo tick. */
    public static void apply(ServerPlayer p) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double bonus = 0.05 * level(p, Skill.VELOCIDADE);
            var current = speed.getModifier(SPEED_ID);
            if (current == null ? bonus != 0 : current.getAmount() != bonus) {
                speed.removeModifier(SPEED_ID);
                if (bonus != 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "carmesim_skill", bonus,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        if (p.tickCount % 40 == 0 && has(p, Skill.REGEN) && PlayerData.race(p) == Race.VORAX) p.heal(1F);
    }
}
