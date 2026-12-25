package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Membros e órgãos: perda, regeneração dos ghouls e penalidades. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Body {
    private static final UUID ARM_ID = UUID.fromString("a1f0c3d2-6b7e-4c51-9d2a-1f8e3b4c5d61");
    private static final UUID LEG_ID = UUID.fromString("b2e1d4c3-7c8f-4d62-8e3b-2a9f4c5d6e72");
    private static final UUID KIDNEY_ID = UUID.fromString("c3d2e5b4-8d90-4e73-9f4c-3baf5d6e7f83");

    private static CompoundTag data(LivingEntity e) {
        return e instanceof Player p ? PlayerData.tag(p) : e.getPersistentData();
    }

    public static int lost(LivingEntity e) { return data(e).getInt("bodyLost"); }
    public static int prosthetic(LivingEntity e) { return data(e).getInt("bodyProsthetic"); }

    public static void set(LivingEntity e, int lost, int prosthetic) {
        data(e).putInt("bodyLost", lost);
        data(e).putInt("bodyProsthetic", prosthetic);
        apply(e);
        broadcast(e);
    }

    private static boolean isGhoul(LivingEntity e) {
        return e instanceof GhoulEntity || e instanceof Player p && PlayerData.race(p) == Race.VORAX;
    }

    private static boolean canBeHurt(LivingEntity e) {
        if (e instanceof Player p) return PlayerData.race(p) != Race.NENHUMA;
        return e instanceof CarmesimMob && !(e instanceof NpcEntity);
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || !canBeHurt(e)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity) || event.getAmount() >= e.getHealth()) return;
        // ghouls perdem partes com bem mais facilidade
        boolean ghoul = isGhoul(e);
        int chance = ghoul ? 18 : 5;
        if (!ghoul && e instanceof Player p && Skills.has(p, Skill.SOCORRO)) chance = 2;
        if (event.getAmount() < (ghoul ? 4 : 7) || e.getRandom().nextInt(100) >= chance) return;
        BodyPart part = BodyPart.values()[e.getRandom().nextInt(BodyPart.values().length)];
        if ((lost(e) & part.bit()) != 0) return;
        if (ghoul && lost(e) == 0) {
            data(e).putLong("regenAt", e.level().getGameTime() + (e instanceof Player ? 1200 : 600));
        }
        set(e, lost(e) | part.bit(), prosthetic(e) & ~part.bit());
        if (e instanceof ServerPlayer p) p.sendSystemMessage(Component.literal("Você perdeu: " + part.label + "!"));
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || e.tickCount % 20 != 0 || !canBeHurt(e)) return;
        int lost = lost(e);
        if (lost != 0 && isGhoul(e) && e.level().getGameTime() >= data(e).getLong("regenAt")) regenerate(e, lost);
        apply(e);
        if (lost(e) != 0 || prosthetic(e) != 0) broadcast(e);
    }

    /** Uma parte por vez; para jogadores custa 30 de energia. */
    private static void regenerate(LivingEntity e, int lost) {
        BodyPart part = BodyPart.values()[Integer.numberOfTrailingZeros(lost)];
        if (e instanceof ServerPlayer p) {
            if (PlayerData.energy(p) < 30) return;
            PlayerData.setEnergy(p, PlayerData.energy(p) - 30);
            p.sendSystemMessage(Component.literal("Regenerado: " + part.label));
        }
        int wait = e instanceof Player p ? (Skills.has(p, Skill.REGEN) ? 600 : 1200) : 600;
        data(e).putLong("regenAt", e.level().getGameTime() + wait);
        set(e, lost & ~part.bit(), prosthetic(e));
    }

    /** Parte ausente pesa 1; prótese pesa um quarto disso. */
    private static double weight(LivingEntity e, BodyPart part) {
        if ((lost(e) & part.bit()) != 0) return 1;
        return (prosthetic(e) & part.bit()) != 0 ? 0.25 : 0;
    }

    private static void apply(LivingEntity e) {
        double arms = weight(e, BodyPart.BRACO_D) + weight(e, BodyPart.BRACO_E);
        double legs = weight(e, BodyPart.PERNA_D) + weight(e, BodyPart.PERNA_E);
        modify(e, Attributes.ATTACK_DAMAGE, ARM_ID, -0.25 * arms, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modify(e, Attributes.MOVEMENT_SPEED, LEG_ID, -0.25 * legs - 0.1 * weight(e, BodyPart.PULMAO),
                AttributeModifier.Operation.MULTIPLY_TOTAL);
        modify(e, Attributes.MAX_HEALTH, KIDNEY_ID, -4 * weight(e, BodyPart.RIM),
                AttributeModifier.Operation.ADDITION);
        if (e.getHealth() > e.getMaxHealth()) e.setHealth(e.getMaxHealth());
        if (weight(e, BodyPart.PULMAO) == 1) {
            e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 0, false, false));
        }
    }

    private static void modify(LivingEntity e, Attribute attribute, UUID id, double amount,
                               AttributeModifier.Operation operation) {
        var instance = e.getAttribute(attribute);
        if (instance == null) return;
        var current = instance.getModifier(id);
        if (current != null && current.getAmount() == amount) return;
        instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, "carmesim_body", amount, operation));
    }

    private static void broadcast(LivingEntity e) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e),
                new Net.BodyState(e.getId(), lost(e), prosthetic(e)));
    }

    /** Ghouls abatidos podem deixar o kakuhou e a kagune. */
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof GhoulEntity ghoul) || ghoul.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer)) return;
        if (ghoul.getRandom().nextInt(100) < 20) ghoul.spawnAtLocation(OrganDropItem.of(Carmesim.KAKUHOU.get(), ghoul.organ()));
        if (ghoul.getRandom().nextInt(100) < 20) ghoul.spawnAtLocation(OrganDropItem.of(Carmesim.KAGUNE_ITEM.get(), ghoul.organ()));
    }
}
