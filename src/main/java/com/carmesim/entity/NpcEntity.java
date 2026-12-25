package com.carmesim.entity;

import com.carmesim.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Garçom (ghouls) e Treinador (CCG): parados, invulneráveis, dão missões. */
public class NpcEntity extends CarmesimMob {
    public NpcEntity(EntityType<? extends NpcEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    private boolean waiter() { return getType() == ModEntities.WAITER.get(); }

    @Override
    protected String label() { return ""; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8F));
    }

    @Override
    public String skin() { if (getType() == ModEntities.DOCTOR.get()) return "doctor";
        if (getType() == ModEntities.MERCHANT.get()) return "merchant";
        return waiter() ? "waiter" : getType() == ModEntities.MASKER.get() ? "masker" : "trainer"; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (getType() == ModEntities.MASKER.get()) Shop.open(p);
            else if (getType() == ModEntities.DOCTOR.get()) Hospital.open(p);
            else if (getType() == ModEntities.MERCHANT.get()) Shop.openClothes(p);
            else if (waiter()) waiterTalk(p);
            else trainerTalk(p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void waiterTalk(ServerPlayer p) {
        if (PlayerData.race(p) != Race.VORAX) {
            say(p, "Bem-vindo! Aceita um café?");
            return;
        }
        // o café recupera as energias de um ghoul
        PlayerData.setEnergy(p, PlayerData.MAX_ENERGY);
        PlayerData.sync(p);
        say(p, "O café é por conta da casa. Se quiser trabalho, olhe o quadro.");
    }

    private void trainerTalk(ServerPlayer p) {
        Race race = PlayerData.race(p);
        if (race != Race.HUMANO) {
            // com máscara ou sem, o Treinador não entrega a CCG a um ghoul
            say(p, race == Race.VORAX ? "A CCG não aceita ghouls." : "Escolha sua raça antes: /carmesim raca humano");
            return;
        }
        switch (PlayerData.ccg(p)) {
            case 0 -> {
                PlayerData.tag(p).putInt("ccg", PlayerData.TRIAL);
                PlayerData.give(p, new ItemStack(Items.IRON_SWORD));
                PlayerData.sync(p);
                say(p, "Tome esta espada. Derrote um ghoul de Nível 4 e você será um de nós. Eles saem mais à noite.");
            }
            case PlayerData.TRIAL -> say(p, "Ainda falta derrotar um ghoul de Nível 4.");
            default -> say(p, "Bem-vindo, agente. As missões estão no quadro.");
        }
    }

    private void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("<" + (waiter() ? "Garçom" : "Treinador") + "> " + text));
    }
}
