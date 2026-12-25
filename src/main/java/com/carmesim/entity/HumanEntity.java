package com.carmesim.entity;

import com.carmesim.ModEntities;
import com.carmesim.PlayerData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Civil com temperamento: foge, chama a CCG ou enfrenta o ghoul. */
public class HumanEntity extends CarmesimMob {
    private static final int FLEE = 0, CALL = 1, FIGHT = 2;
    private int callTimer;
    private long nextCall;

    public HumanEntity(EntityType<? extends HumanEntity> type, Level level) {
        super(type, level);
    }

    private int temper() { return power() % 3; }

    /** Ghoul atacando, ghoul com kagune à mostra, ou alguém de quem se lembra. */
    private boolean threat(LivingEntity e) {
        if (e instanceof GhoulEntity ghoul) return ghoul.getTarget() != null;
        return e instanceof Player p && !accepts(p) && (PlayerData.revealing(p) || knows(p));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LivingEntity.class, 12F, 0.9, 1.15,
                e -> temper() != FIGHT && threat(e)));
        goalSelector.addGoal(2, new PanicGoal(this, 1.2) {
            @Override
            public boolean canUse() { return temper() != FIGHT && super.canUse(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, followFriend());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> temper() == FIGHT && threat(e)));
    }

    @Override
    public boolean isEnemy(LivingEntity e) { return e == defending || temper() == FIGHT && threat(e); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        watch();
        // para de perseguir quando a ameaça some
        if (getTarget() != null && getTarget() != defending && !threat(getTarget())) setTarget(null);
        defendFriends();
        if (temper() == CALL) callForHelp();
    }

    /** Leva 5 segundos ao telefone; abater quem liga impede a chamada. */
    private void callForHelp() {
        if (callTimer == 0) {
            if (tickCount % 20 != 0 || level().getGameTime() < nextCall) return;
            boolean sees = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12),
                    e -> e.isAlive() && threat(e) && hasLineOfSight(e)).isEmpty();
            if (sees) {
                callTimer = 100;
                playSound(com.carmesim.ModSounds.PHONE.get(), 1F, 1F);
                shout("Alô, CCG? Tem um ghoul aqui!");
            }
        } else if (--callTimer == 0) {
            nextCall = level().getGameTime() + 2400;
            CcgEntity agent = ModEntities.CCG.get().create(level());
            if (agent == null) return;
            agent.moveTo(getX() + 2, getY(), getZ() + 2, getYRot(), 0F);
            if (!level().noCollision(agent)) agent.moveTo(getX(), getY(), getZ(), getYRot(), 0F);
            ServerLevel server = (ServerLevel) level();
            agent.finalizeSpawn(server, server.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null, null);
            // o agente recebe a descrição de quem foi visto
            for (var p : server.players()) if (knows(p)) agent.remember(p);
            server.addFreshEntity(agent);
        }
    }

    private void shout(String text) {
        for (var p : level().players()) {
            if (distanceTo(p) < 24) p.sendSystemMessage(Component.literal("<Humano> " + text));
        }
    }

    @Override
    public String skin() { return "human_" + variant(); }
}
