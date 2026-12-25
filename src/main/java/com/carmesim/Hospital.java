package com.carmesim;

import com.carmesim.entity.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Hospital {
    private static final int PROSTHETIC = 100, SURGERY = 300, TRANSPLANT = 1000;

    public static void open(ServerPlayer p) {
        if (PlayerData.race(p) != Race.HUMANO) {
            say(p, PlayerData.race(p) == Race.VORAX ? "Não atendo ghouls." : "Escolha sua raça primeiro.");
            return;
        }
        say(p, "O que vai ser? Clique:");
        link(p, "[Prótese - " + PROSTHETIC + " por membro]", "protese");
        link(p, "[Cirurgia - " + SURGERY + " por parte]", "cirurgia");
        if (find(p, Carmesim.KAKUHOU.get()) != null && find(p, Carmesim.KAGUNE_ITEM.get()) != null) {
            link(p, "[Transplante: virar meio-ghoul - " + TRANSPLANT + "]", "transplante");
        }
    }

    public static int treat(ServerPlayer p, String what) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.DOCTOR.get()).isEmpty();
        if (!near || PlayerData.race(p) != Race.HUMANO) {
            say(p, "Só atendo humanos, e aqui no consultório.");
            return 0;
        }
        switch (what) {
            case "protese" -> prosthetics(p);
            case "cirurgia" -> surgery(p);
            default -> transplant(p);
        }
        return 1;
    }

    private static void prosthetics(ServerPlayer p) {
        int limbs = 0;
        for (BodyPart part : BodyPart.values()) if (part.limb) limbs |= part.bit();
        int missing = Body.lost(p) & limbs;
        if (missing == 0) {
            say(p, "Nenhum membro faltando.");
            return;
        }
        int cost = PROSTHETIC * Integer.bitCount(missing);
        // civis sem dinheiro recebem atendimento público
        if (PlayerData.money(p) < cost && PlayerData.ccg(p) != PlayerData.MEMBER) cost = 0;
        if (!pay(p, cost)) return;
        Body.set(p, Body.lost(p) & ~missing, Body.prosthetic(p) | missing);
        say(p, "Próteses colocadas.");
    }

    private static void surgery(ServerPlayer p) {
        int parts = Integer.bitCount(Body.lost(p) | Body.prosthetic(p));
        if (parts == 0) {
            say(p, "Você está inteiro.");
        } else if (pay(p, SURGERY * parts)) {
            Body.set(p, 0, 0);
            say(p, "Cirurgia concluída.");
        }
    }

    /** Segundo caminho para virar meio-ghoul; mantém o nível e sai da CCG. */
    private static void transplant(ServerPlayer p) {
        ItemStack kakuhou = find(p, Carmesim.KAKUHOU.get()), kagune = find(p, Carmesim.KAGUNE_ITEM.get());
        if (kakuhou == null || kagune == null) {
            say(p, "Preciso de um kakuhou e de uma kagune.");
            return;
        }
        if (!pay(p, TRANSPLANT)) return;
        Organ organ = OrganDropItem.organ(kagune);
        kakuhou.shrink(1);
        kagune.shrink(1);
        int xp = PlayerData.xp(p);
        PlayerData.setRace(p, Race.VORAX);
        PlayerData.tag(p).putInt("xp", xp);
        PlayerData.tag(p).putInt("xpMax", xp);
        PlayerData.tag(p).putInt("organ", organ.ordinal());
        PlayerData.tag(p).putBoolean("half", true);
        Body.set(p, 0, 0);
        PlayerData.applyRank(p);
        PlayerData.sync(p);
        say(p, "A operação funcionou. Você agora é um meio-ghoul.");
    }

    private static ItemStack find(ServerPlayer p, Item item) {
        for (ItemStack stack : p.getInventory().items) if (stack.is(item)) return stack;
        return null;
    }

    private static boolean pay(ServerPlayer p, int cost) {
        if (PlayerData.money(p) < cost) {
            say(p, "Custa " + cost + " ienes.");
            return false;
        }
        PlayerData.addMoney(p, -cost);
        return true;
    }

    private static void link(ServerPlayer p, String text, String action) {
        p.sendSystemMessage(Component.literal("  " + text).withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/carmesim hospital " + action))));
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("<Médico> " + text));
    }
}
