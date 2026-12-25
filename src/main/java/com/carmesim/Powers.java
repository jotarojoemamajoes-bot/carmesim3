package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.carmesim.entity.NpcEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** Habilidades usadas tanto por jogadores quanto por mobs. */
public final class Powers {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.7F, 0.02F, 0.08F), 1.5F);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.85F, 0.9F, 1.0F), 1.5F);

    private record Cast(LivingEntity user, Vec3 look, float mult, DustParticleOptions color) {}

    public static void ghoul(LivingEntity user, Organ organ, int slot, Vec3 look, float mult) {
        Cast c = new Cast(user, look, mult, RED);
        switch (organ) {
            case LAMINA -> {
                if (slot == 1) {
                    for (LivingEntity e : cone(c, 6, 0.8)) hit(c, e, 9F, 0.4);
                    dash(c, 1.2);
                } else {
                    for (LivingEntity e : around(c, 4.5)) hit(c, e, 13F, 0.8);
                    ring(c, 3.5);
                }
            }
            case CHICOTE -> {
                if (slot == 1) {
                    for (LivingEntity e : cone(c, 10, 0.95)) {
                        hit(c, e, 6F, 0);
                        Vec3 pull = user.position().subtract(e.position()).normalize().scale(1.3);
                        e.setDeltaMovement(pull.x, 0.4, pull.z);
                        e.hurtMarked = true;
                    }
                    line(c, 10);
                } else {
                    for (LivingEntity e : cone(c, 6, 0.2)) hit(c, e, 11F, 1.6);
                    ring(c, 5);
                }
            }
            case ESPINHOS -> {
                if (slot == 1) {
                    for (LivingEntity e : cone(c, 16, 0.97)) hit(c, e, 8F, 0.3);
                    line(c, 16);
                } else {
                    for (LivingEntity e : cone(c, 12, 0.75)) {
                        hit(c, e, 12F, 0.5);
                        burst(c, e.position().add(0, 1, 0), 30, 0.4);
                    }
                    line(c, 12);
                }
            }
            case CARAPACA -> {
                if (slot == 1) guard(c);
                else slam(c, 5, 10F);
            }
            case CAUDA -> {
                if (slot == 1) {
                    dash(c, 1.0);
                    for (LivingEntity e : cone(c, 7, 0.9)) hit(c, e, 10F, 0.6);
                    line(c, 7);
                } else {
                    for (LivingEntity e : cone(c, 5, 0.5)) hit(c, e, 15F, 1.4);
                    ring(c, 3);
                }
            }
        }
        finish(user, ModSounds.KAGUNE_HIT.get());
    }

    public static void ccg(LivingEntity user, Weapon weapon, int slot, Vec3 look, float mult) {
        Cast c = new Cast(user, look, mult, WHITE);
        switch (weapon) {
            case FOICE -> {
                if (slot == 1) {
                    dash(c, 1.4);
                    user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
                } else {
                    for (LivingEntity e : cone(c, 4.5, 0.5)) hit(c, e, 16F, 1.0);
                    ring(c, 3);
                }
            }
            case LANCA -> {
                if (slot == 1) {
                    for (LivingEntity e : cone(c, 7, 0.93)) hit(c, e, 11F, 0.8);
                    line(c, 7);
                } else {
                    for (LivingEntity e : cone(c, 18, 0.97)) hit(c, e, 10F, 0.4);
                    line(c, 18);
                }
            }
            case MARTELO -> {
                if (slot == 1) {
                    slam(c, 4, 10F);
                } else {
                    dash(c, 1.0);
                    for (LivingEntity e : around(c, 5)) hit(c, e, 15F, 1.5);
                    ring(c, 5);
                }
            }
            case CANHAO -> {
                if (slot == 1) {
                    for (LivingEntity e : cone(c, 20, 0.98)) hit(c, e, 9F, 0.5);
                    line(c, 20);
                } else {
                    for (LivingEntity e : cone(c, 12, 0.8)) hit(c, e, 12F, 0.7);
                    line(c, 12);
                }
            }
            case ESCUDO -> {
                if (slot == 1) {
                    guard(c);
                } else {
                    dash(c, 1.3);
                    for (LivingEntity e : cone(c, 5, 0.6)) hit(c, e, 9F, 2.0);
                }
            }
        }
        finish(user, ModSounds.QUINQUE_HIT.get());
    }

    private static void finish(LivingEntity user, SoundEvent sound) {
        user.swing(InteractionHand.MAIN_HAND, true);
        user.level().playSound(null, user.blockPosition(), sound, SoundSource.PLAYERS, 1F, 1F);
    }

    private static void guard(Cast c) {
        c.user().addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2));
        burst(c, c.user().position().add(0, 1, 0), 80, 0.7);
    }

    private static void slam(Cast c, double radius, float damage) {
        for (LivingEntity e : around(c, radius)) {
            hit(c, e, damage, 1.2);
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
            e.hurtMarked = true;
        }
        ring(c, radius - 1);
    }

    private static boolean canHit(LivingEntity user, LivingEntity e) {
        if (e instanceof NpcEntity || user.isAlliedTo(e)) return false;
        // mobs só ferem inimigos; jogadores ferem qualquer um (respeitando o PvP)
        if (user instanceof CarmesimMob mob) return mob.isEnemy(e) || mob.getTarget() == e;
        if (user instanceof Player p && e instanceof Player other) return p.canHarmPlayer(other);
        return true;
    }

    private static List<LivingEntity> around(Cast c, double radius) {
        LivingEntity u = c.user();
        return u.level().getEntitiesOfClass(LivingEntity.class, u.getBoundingBox().inflate(radius),
                e -> e != u && e.isAlive() && e.distanceTo(u) <= radius && canHit(u, e) && u.hasLineOfSight(e));
    }

    /** Alvos à frente; minDot perto de 1 = cone estreito. */
    private static List<LivingEntity> cone(Cast c, double range, double minDot) {
        return around(c, range).stream()
                .filter(e -> e.getBoundingBox().getCenter().subtract(c.user().getEyePosition())
                        .normalize().dot(c.look()) >= minDot)
                .toList();
    }

    private static void hit(Cast c, LivingEntity target, float damage, double knockback) {
        LivingEntity u = c.user();
        var source = u instanceof Player p ? u.damageSources().playerAttack(p) : u.damageSources().mobAttack(u);
        if (target.hurt(source, damage * c.mult()) && knockback > 0) {
            target.knockback(knockback, u.getX() - target.getX(), u.getZ() - target.getZ());
        }
    }

    private static void dash(Cast c, double power) {
        c.user().setDeltaMovement(c.look().x * power, 0.35, c.look().z * power);
        c.user().hurtMarked = true;
    }

    private static void burst(Cast c, Vec3 at, int count, double spread) {
        ((ServerLevel) c.user().level()).sendParticles(c.color(), at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    private static void line(Cast c, double range) {
        for (double d = 1; d <= range; d += 0.5) {
            burst(c, c.user().getEyePosition().add(c.look().scale(d)), 3, 0.08);
        }
    }

    private static void ring(Cast c, double radius) {
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            burst(c, c.user().position().add(Math.cos(a) * radius, 0.8, Math.sin(a) * radius), 4, 0.1);
        }
    }
}
