package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Eventos das cidades: invasão, patrulha da CCG e ghoul procurado. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Events {
    public enum Kind {
        INVASAO("Invasão de ghouls", BossEvent.BossBarColor.RED, 6000),
        PATRULHA("Patrulha da CCG", BossEvent.BossBarColor.WHITE, 3600),
        PROCURADO("Ghoul procurado", BossEvent.BossBarColor.PURPLE, 6000);

        final String title;
        final BossEvent.BossBarColor color;
        final int duration;

        Kind(String title, BossEvent.BossBarColor color, int duration) {
            this.title = title;
            this.color = color;
            this.duration = duration;
        }
    }

    private static final class Active {
        Kind kind;
        ServerLevel level;
        BlockPos center;
        ServerBossEvent bar;
        final List<CarmesimMob> mobs = new ArrayList<>();
        int age;
    }

    private static final List<Active> ACTIVE = new ArrayList<>();
    /** Pausa mínima entre eventos perto do mesmo lugar. */
    private static long nextAllowed = 0;

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        nextAllowed = 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 20 != 0) return;
        ACTIVE.removeIf(Events::update);
        if (level.getGameTime() % 1200 != 0 || level.getGameTime() < nextAllowed || !ACTIVE.isEmpty()) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || level.random.nextInt(3) != 0) continue;
            if (!level.structureManager().getStructureWithPieceAt(p.blockPosition(), ModStructures.CITY_KEY).isValid()) {
                continue;
            }
            boolean night = level.getDayTime() % 24000 >= 13000;
            Kind kind = !night ? Kind.PATRULHA : level.random.nextBoolean() ? Kind.INVASAO : Kind.PROCURADO;
            start(level, p.blockPosition(), kind);
            break;
        }
    }

    public static boolean start(ServerLevel level, BlockPos center, Kind kind) {
        if (kind != Kind.PATRULHA && level.getDifficulty() == Difficulty.PEACEFUL) return false;
        Active a = new Active();
        a.kind = kind;
        a.level = level;
        a.center = center;
        int amount = switch (kind) {
            case INVASAO -> 6;
            case PATRULHA -> 4;
            case PROCURADO -> 1;
        };
        for (int i = 0; i < amount; i++) {
            var type = kind == Kind.PATRULHA ? ModEntities.CCG.get() : ModEntities.GHOUL.get();
            CarmesimMob mob = null;
            for (int attempt = 0; attempt < 12 && mob == null; attempt++) {
                mob = Spawner.spawnAround(level, center, type, 10, 22, 3);
            }
            if (mob == null) continue;
            if (kind == Kind.PROCURADO) mob.forceRank(3 + level.random.nextInt(2), "Procurado");
            if (mob instanceof GhoulEntity ghoul) ghoul.makeFrenzied();
            mob.setPersistenceRequired();
            a.mobs.add(mob);
        }
        if (a.mobs.isEmpty()) return false;
        a.bar = new ServerBossEvent(Component.literal(kind.title), kind.color, BossEvent.BossBarOverlay.PROGRESS);
        ACTIVE.add(a);
        for (ServerPlayer p : nearby(a)) p.sendSystemMessage(Component.literal("Evento: " + kind.title + "!"));
        nextAllowed = level.getGameTime() + 9600;
        return true;
    }

    private static List<ServerPlayer> nearby(Active a) {
        return a.level.players().stream()
                .filter(p -> p.blockPosition().closerThan(a.center, 64)).toList();
    }

    /** Devolve true quando o evento termina. */
    private static boolean update(Active a) {
        a.age += 20;
        long alive = a.mobs.stream().filter(m -> m.isAlive() && !m.isRemoved()).count();
        // todos abatidos (mobs só descarregados não contam como vitória)
        boolean defeated = a.mobs.stream().allMatch(m -> m.isDeadOrDying());
        var players = nearby(a);
        for (ServerPlayer p : new ArrayList<>(a.bar.getPlayers())) {
            if (!players.contains(p)) a.bar.removePlayer(p);
        }
        players.forEach(a.bar::addPlayer);
        a.bar.setProgress((float) alive / a.mobs.size());

        if (a.kind == Kind.PATRULHA && alive > 1) march(a);

        if (defeated && a.kind != Kind.PATRULHA) {
            for (ServerPlayer p : players) {
                if (PlayerData.race(p) != Race.HUMANO) continue;
                int money = a.kind == Kind.INVASAO ? 300 : 500;
                PlayerData.addMoney(p, money);
                PlayerData.addXp(p, money / 4);
                p.sendSystemMessage(Component.literal("A cidade está salva! +" + money + " ienes"));
            }
        }
        if (alive == 0 || a.age >= a.kind.duration) {
            a.mobs.stream().filter(m -> m.isAlive()).forEach(m -> m.discard());
            a.bar.removeAllPlayers();
            return true;
        }
        return false;
    }

    /** A patrulha anda junta, seguindo o primeiro agente vivo. */
    private static void march(Active a) {
        CarmesimMob leader = a.mobs.stream().filter(m -> m.isAlive() && !m.isRemoved()).findFirst().orElse(null);
        if (leader == null) return;
        for (CarmesimMob m : a.mobs) {
            if (m != leader && m.isAlive() && m.getTarget() == null && m.distanceTo(leader) > 4) {
                m.getNavigation().moveTo(leader, 1.0);
            }
        }
    }
}
