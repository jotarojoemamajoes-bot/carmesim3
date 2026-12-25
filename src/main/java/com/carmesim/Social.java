package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.PacketDistributor;

/** Conversas e laços, decididos no servidor. */
public final class Social {
    public static final int TALK = 0, PRAISE = 1, GIFT = 2, RUMOR = 3, FOLLOW = 4, TEASE = 5;

    public static void open(ServerPlayer p, CarmesimMob mob) {
        String greeting = mob.knows(p) && mob.bond(p) < 0 ? "Você de novo? Fique longe de mim."
                : mob.bond(p) >= 50 ? "Que bom te ver!" : "Oi. Precisa de alguma coisa?";
        send(p, mob, greeting);
    }

    private static void send(ServerPlayer p, CarmesimMob mob, String line) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new Net.Dialog(mob.getId(), mob.displayName(), line, mob.bond(p), mob.isFollowing(p)));
    }

    private static String pick(ServerPlayer p, String... lines) {
        return lines[p.getRandom().nextInt(lines.length)];
    }

    public static void choose(ServerPlayer p, int entityId, int choice) {
        if (!(p.level().getEntity(entityId) instanceof CarmesimMob mob) || mob instanceof NpcEntity) return;
        if (!mob.isAlive() || mob.getTarget() != null || p.distanceTo(mob) > 6 || p.isSpectator()) return;
        // afinidade maior entre iguais
        boolean kindred = mob instanceof GhoulEntity && PlayerData.race(p) == Race.VORAX
                || mob instanceof CcgEntity && PlayerData.ccg(p) == PlayerData.MEMBER;
        int extra = kindred ? 3 : 0;
        String line;
        switch (choice) {
            case TALK -> {
                mob.earnBond(p, 5 + extra);
                if (mob instanceof GhoulEntity && mob.bond(p) >= 80) {
                    line = "Preciso te contar uma coisa... eu sou um ghoul. Guarda segredo?";
                } else if (mob instanceof CcgEntity) {
                    line = pick(p, "A patrulha da noite está puxada.", "Nunca baixe a guarda.",
                            "Perdi a conta de quantos relatórios escrevi hoje.");
                } else {
                    line = pick(p, "O café da esquina é ótimo.", "Meu dia foi corrido, e o seu?",
                            "Dizem que viram um ghoul à noite...", "Gosto de caminhar pela praça.");
                }
            }
            case PRAISE -> {
                if (mob.bond(p) < 0) {
                    line = "Não adianta bajular.";
                } else {
                    mob.earnBond(p, 7 + extra);
                    line = pick(p, "Ah, obrigado!", "Você é gentil.", "Assim eu fico sem graça.");
                }
            }
            case GIFT -> {
                ItemStack held = p.getMainHandItem();
                if (held.isEdible() || held.is(Items.EMERALD) || held.is(ItemTags.FLOWERS)) {
                    held.shrink(1);
                    mob.addBond(p, 10 + extra);
                    line = "Para mim? Muito obrigado!";
                } else {
                    line = "Segure comida, uma flor ou uma esmeralda para me presentear.";
                }
            }
            case RUMOR -> line = mob.bond(p) < 25 ? "Não te conheço o bastante para falar disso."
                    : pick(p, "Ghouls solitários só atacam quando não há ninguém olhando.",
                    "Algumas gangues andam de três ou mais.",
                    "Há um vendedor de máscaras no porão de uma casa abandonada.",
                    "Um ghoul pode ter a mesma cara de qualquer vizinho.");
            case FOLLOW -> {
                if (mob.bond(p) < 60) {
                    line = "Ainda não confio tanto em você.";
                } else {
                    mob.toggleFollow(p);
                    line = mob.isFollowing(p) ? "Vamos, eu te acompanho." : "Tudo bem, fico por aqui.";
                }
            }
            case TEASE -> {
                mob.addBond(p, -15);
                line = pick(p, "Qual é o seu problema?", "Que grosseria.", "Melhor você ir embora.");
            }
            default -> {
                return;
            }
        }
        send(p, mob, line);
    }
}
