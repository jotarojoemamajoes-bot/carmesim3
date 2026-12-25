package com.carmesim.entity;

import com.carmesim.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CcgEntity extends CarmesimMob {
    public CcgEntity(EntityType<? extends CcgEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, followFriend());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isEnemy));
    }

    /** Ghouls, e jogadores ghoul com o órgão à mostra. */
    @Override
    public boolean isEnemy(LivingEntity e) {
        // ghouls disfarçados passam despercebidos
        if (e instanceof GhoulEntity ghoul) return ghoul.kagune() >= 0;
        return e instanceof Player p && PlayerData.race(p) == Race.VORAX && (PlayerData.active(p) || knows(p));
    }

    @Override
    public String skin() { return "ccg_" + variant(); }

    @Override
    protected String label() { return "Agente " + firstName + " [" + rank().label + "]"; }

    @Override
    protected boolean accepts(LivingEntity e) { return false; }

    @Override
    protected void onSpawned() {
        applyLevel();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Weapon.values()[power()].item()));
        setDropChance(EquipmentSlot.MAINHAND, 0F);
    }

    @Override
    protected void cast(int slot, Vec3 look, float mult) {
        Powers.ccg(this, Weapon.values()[power()], slot, look, mult);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        watch();
        defendFriends();
        useSkills();
    }
}
