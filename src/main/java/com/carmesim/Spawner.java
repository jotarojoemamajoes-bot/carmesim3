package com.carmesim;

import com.carmesim.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Povoa os arredores dos jogadores; os limites mudam entre dia e noite. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Spawner {
    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % 100 != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        boolean day = level.getDayTime() % 24000 < 13000;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            fill(level, p, ModEntities.HUMAN.get(), HumanEntity.class, day ? 8 : 5);
            fill(level, p, ModEntities.CCG.get(), CcgEntity.class, day ? 1 : 5);
            if (level.getDifficulty() != Difficulty.PEACEFUL) {
                fill(level, p, ModEntities.GHOUL.get(), GhoulEntity.class, day ? 1 : 8);
            }
        }
    }

    private static <T extends CarmesimMob> void fill(ServerLevel level, ServerPlayer p, EntityType<T> type,
                                                     Class<T> kind, int limit) {
        if (level.getEntitiesOfClass(kind, p.getBoundingBox().inflate(64)).size() >= limit) return;
        spawnAround(level, p.blockPosition(), type, 24, 48, 24);
    }

    /** Uma tentativa de criar o mob no chão, em um anel ao redor do centro. */
    static <T extends CarmesimMob> T spawnAround(ServerLevel level, BlockPos center, EntityType<T> type,
                                                 int min, int max, int maxRise) {
        double angle = level.random.nextDouble() * Math.PI * 2;
        double distance = min + level.random.nextInt(max - min);
        int x = (int) Math.floor(center.getX() + Math.cos(angle) * distance);
        int z = (int) Math.floor(center.getZ() + Math.sin(angle) * distance);
        if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) return null;
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        // evita nascer em cima dos telhados
        if (pos.getY() > center.getY() + maxRise) return null;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return null;
        if (!level.getFluidState(pos).isEmpty()) return null;
        // o café e o prédio da CCG são zonas seguras
        if (!level.getEntitiesOfClass(NpcEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(12),
                n -> n.getType() == ModEntities.WAITER.get() || n.getType() == ModEntities.TRAINER.get()).isEmpty()) return null;
        T mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(x + 0.5, pos.getY(), z + 0.5, level.random.nextFloat() * 360F, 0F);
        if (!level.noCollision(mob)) return null;
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(mob);
        return mob;
    }
}
