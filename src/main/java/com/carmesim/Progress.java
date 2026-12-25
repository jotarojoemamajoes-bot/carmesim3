package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** O que o jogador ganha ao abater alguém. */
public final class Progress {
    public static void playerKill(ServerPlayer p, LivingEntity victim) {
        Race race = PlayerData.race(p);
        if (race == Race.VORAX) {
            PlayerData.setEnergy(p, PlayerData.energy(p) + 25);
            if (victim instanceof HumanEntity) {
                // humanos são comida
                p.getFoodData().eat(8, 0.8F);
                p.heal(6F);
                PlayerData.addXp(p, 5);
                PlayerData.addMoney(p, 10);
                Missions.progress(p, Missions.HUNT_HUMANS, 0);
            } else if (victim instanceof CcgEntity ccg) {
                PlayerData.addXp(p, 20 * (ccg.rank().ordinal() + 1));
                PlayerData.addMoney(p, 30 * (ccg.rank().ordinal() + 1));
                Missions.progress(p, Missions.HUNT_CCG, ccg.rank().ordinal());
            }
            PlayerData.sync(p);
            return;
        }
        if (race != Race.HUMANO || !(victim instanceof GhoulEntity ghoul)) return;
        if (PlayerData.ccg(p) == PlayerData.TRIAL && ghoul.rank() == Rank.QUATRO) {
            PlayerData.tag(p).putInt("ccg", PlayerData.MEMBER);
            Weapon weapon = Weapon.values()[p.getRandom().nextInt(Weapon.values().length)];
            PlayerData.give(p, new net.minecraft.world.item.ItemStack(weapon.item()));
            p.sendSystemMessage(Component.literal("Você foi aceito na CCG! Arma recebida: " + weapon.label
                    + ". Volte ao Treinador para pegar missões."));
            PlayerData.sync(p);
        }
        if (PlayerData.ccg(p) == PlayerData.MEMBER) {
            PlayerData.addXp(p, 15 * (ghoul.rank().ordinal() + 1));
            PlayerData.addMoney(p, 25 * (ghoul.rank().ordinal() + 1));
            Missions.progress(p, Missions.KILL_GHOULS, ghoul.rank().ordinal());
            if (ghoul.threatenedHuman()) Missions.progress(p, Missions.SAVE_HUMANS, ghoul.rank().ordinal());
        }
    }
}
