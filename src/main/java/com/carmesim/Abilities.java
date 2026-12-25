package com.carmesim;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Teclas do jogador: valida e delega para Powers. */
public final class Abilities {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.7F, 0.02F, 0.08F), 1.5F);

    public static void handle(ServerPlayer p, int action) {
        if (p.isSpectator() || !p.isAlive()) return;
        Race race = PlayerData.race(p);
        if (race == Race.NENHUMA) {
            say(p, "Escolha uma raça primeiro: /carmesim raca");
            return;
        }
        if (action == 3) {
            Skills.burst(p);
            return;
        }
        if (action == 4) {
            Skills.open(p);
            return;
        }
        if (action == 0) {
            toggle(p);
            return;
        }
        if (action != 1 && action != 2) return;
        if (race == Race.VORAX) {
            if (!PlayerData.active(p)) {
                say(p, "Ative sua kagune primeiro (R)");
                return;
            }
            if (pay(p, action)) {
                Powers.ghoul(p, PlayerData.organ(p), action, p.getLookAngle(), 1F);
                animate(p, action);
            }
        } else {
            Weapon weapon = Weapon.of(p.getMainHandItem());
            if (PlayerData.ccg(p) != PlayerData.MEMBER) {
                say(p, "Só membros da CCG usam essas armas. Fale com o Treinador.");
            } else if (weapon == null) {
                say(p, "Segure uma arma da CCG");
            } else if (pay(p, action)) {
                Powers.ccg(p, weapon, action, p.getLookAngle(), 1F);
                animate(p, action);
            }
        }
    }

    private static void toggle(ServerPlayer p) {
        if (PlayerData.race(p) != Race.VORAX) {
            say(p, "Humanos não têm kagune");
            return;
        }
        boolean on = !PlayerData.active(p);
        PlayerData.tag(p).putBoolean("active", on);
        if (on) {
            ((ServerLevel) p.level()).sendParticles(RED, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.5, 0.5, 0);
            p.level().playSound(null, p.blockPosition(), ModSounds.KAGUNE_OPEN.get(), SoundSource.PLAYERS, 1F, 1F);
            say(p, "Kagune desperta: " + PlayerData.organ(p).label);
        }
        PlayerData.broadcastKagune(p);
    }

    private static boolean pay(ServerPlayer p, int slot) {
        long now = p.level().getGameTime();
        String key = "cd" + slot;
        long ready = PlayerData.tag(p).getLong(key);
        int cooldown = slot == 1 ? 60 : 200;
        if (Skills.has(p, Skill.TATICA)) cooldown = cooldown * 3 / 4;
        // o limite evita travar se o relógio do mundo for outro
        if (ready > now && ready - now <= cooldown) {
            say(p, "Recarregando: " + ((ready - now + 19) / 20) + "s");
            return false;
        }
        int cost = slot == 1 ? 20 : 40;
        if (PlayerData.energy(p) < cost) {
            say(p, "Energia insuficiente");
            return false;
        }
        PlayerData.setEnergy(p, PlayerData.energy(p) - cost);
        PlayerData.tag(p).putLong(key, now + cooldown);
        PlayerData.sync(p);
        return true;
    }

    private static void animate(ServerPlayer p, int slot) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Net.Anim(p.getId(), slot));
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
