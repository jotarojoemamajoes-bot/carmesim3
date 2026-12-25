package com.carmesim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Uma missão por vez, escolhida conforme o nível do jogador. */
public final class Missions {
    public static final int NONE = 0, HUNT_HUMANS = 1, HUNT_CCG = 2, KILL_GHOULS = 3, SAVE_HUMANS = 4;

    public static String name(int type) {
        return switch (type) {
            case HUNT_HUMANS -> "Caçar humanos";
            case HUNT_CCG -> "Eliminar agentes da CCG";
            case KILL_GHOULS -> "Exterminar ghouls";
            case SAVE_HUMANS -> "Salvar humanos";
            default -> "";
        };
    }

    public static void clear(ServerPlayer p) {
        CompoundTag t = PlayerData.tag(p);
        t.putInt("mType", NONE);
        t.putInt("mDone", 0);
        t.putInt("mGoal", 0);
    }

    /** Oferece uma missão, ou mostra o andamento da atual. */
    public static void talk(ServerPlayer p, String speaker, int first, int second) {
        CompoundTag t = PlayerData.tag(p);
        int type = t.getInt("mType");
        if (type != NONE) {
            say(p, speaker, "Sua missão: " + name(type) + " (" + t.getInt("mDone") + "/" + t.getInt("mGoal")
                    + "). Agache e clique no quadro para desistir.");
            return;
        }
        Rank rank = PlayerData.rank(p);
        type = p.getRandom().nextBoolean() ? first : second;
        int goal = 2 + rank.ordinal();
        // alvo mínimo: um nível abaixo do seu (humanos não têm nível)
        int min = type == HUNT_HUMANS ? 0 : Math.max(0, rank.ordinal() - 1);
        t.putInt("mType", type);
        t.putInt("mDone", 0);
        t.putInt("mGoal", goal);
        t.putInt("mMin", min);
        String target = min > 0 ? " (alvos de " + Rank.byIndex(min).label + " ou mais forte)" : "";
        say(p, speaker, "Nova missão: " + name(type) + " x" + goal + target + ". Recompensa: " + reward(rank) + " XP e " + reward(rank) * 4 + " ienes.");
        PlayerData.sync(p);
    }

    private static int reward(Rank rank) {
        return 50 * (rank.ordinal() + 1);
    }

    public static void progress(ServerPlayer p, int type, int targetRank) {
        CompoundTag t = PlayerData.tag(p);
        if (t.getInt("mType") != type || targetRank < t.getInt("mMin")) return;
        t.putInt("mDone", t.getInt("mDone") + 1);
        if (t.getInt("mDone") >= t.getInt("mGoal")) {
            int xp = reward(PlayerData.rank(p));
            int money = xp * 4;
            clear(p);
            p.sendSystemMessage(Component.literal("Missão concluída: " + name(type) + "! +" + xp + " XP, +" + money + " ienes"));
            PlayerData.addMoney(p, money);
            PlayerData.addXp(p, xp);
        }
        PlayerData.sync(p);
    }

    private static void say(ServerPlayer p, String speaker, String text) {
        p.sendSystemMessage(Component.literal("<" + speaker + "> " + text));
    }
}
