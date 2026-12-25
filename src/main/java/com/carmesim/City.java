package com.carmesim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Cidade de 3 x 3 quarteirões de 16 blocos, com ruas em volta de cada um. */
public final class City {
    public static final int PLOT = 16;
    public static final int CAFE = 0, CCG = 1, PLAZA = 2, HIDEOUT = 3, HOUSE = 4, HOSPITAL = 5;

    /** Ordem dos quarteirões: praça no centro, o resto embaralhado. */
    public static List<Integer> layout(RandomSource random) {
        List<Integer> kinds = new ArrayList<>(List.of(CAFE, CCG, HIDEOUT, HOSPITAL, HOUSE, HOUSE, HOUSE, HOUSE));
        for (int i = kinds.size() - 1; i > 0; i--) java.util.Collections.swap(kinds, i, random.nextInt(i + 1));
        kinds.add(4, PLAZA);
        return kinds;
    }

    public static void plot(WorldGenLevel level, BlockPos origin, int kind, @Nullable BoundingBox clip) {
        Buildings.Site s = new Buildings.Site(level, origin, clip);
        ground(s);
        switch (kind) {
            case CAFE, CCG -> Buildings.build(level, origin.offset(3, 0, 3), kind == CCG, clip);
            case PLAZA -> plaza(s);
            case HOSPITAL -> Buildings.hospital(level, origin.offset(3, 0, 3), clip);
            case HIDEOUT -> hideout(s);
            default -> house(s, Math.floorMod(origin.getX() / PLOT + origin.getZ() / PLOT * 3, 3));
        }
    }

    private static void ground(Buildings.Site s) {
        for (int x = 0; x < PLOT; x++) {
            for (int z = 0; z < PLOT; z++) {
                boolean road = x < 2 || z < 2 || x >= PLOT - 2 || z >= PLOT - 2;
                for (int y = -4; y < -1; y++) s.set(x, y, z, Blocks.COBBLESTONE);
                s.set(x, -1, z, road ? Blocks.GRAY_CONCRETE : Blocks.STONE_BRICKS);
                for (int y = 0; y < 13; y++) s.set(x, y, z, Blocks.AIR);
            }
        }
        // postes nas esquinas
        for (int c : new int[]{2, PLOT - 3}) {
            for (int y = 0; y < 3; y++) s.set(c, y, c, Blocks.IRON_BARS);
            s.set(c, 3, c, Blocks.LANTERN);
        }
    }

    /** Casa de 9 x 9 (quarteirão 4..12). */
    private static void shell(Buildings.Site s, Block floor, Block wall, Block corner) {
        for (int x = 4; x <= 12; x++) {
            for (int z = 4; z <= 12; z++) {
                boolean edgeX = x == 4 || x == 12, edgeZ = z == 4 || z == 12;
                s.set(x, -1, z, floor);
                for (int y = 0; y < 4; y++) {
                    if (edgeX && edgeZ) s.set(x, y, z, corner);
                    else if (edgeX || edgeZ) {
                        int along = edgeX ? z : x;
                        s.set(x, y, z, y == 1 && (along == 6 || along == 10) ? Blocks.GLASS : wall);
                    }
                }
                s.set(x, 4, z, floor);
            }
        }
        s.set(8, 0, 4, Blocks.AIR);
        s.set(8, 1, 4, Blocks.AIR);
        s.set(8, 3, 8, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void house(Buildings.Site s, int style) {
        Block[] walls = {Blocks.WHITE_CONCRETE, Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA};
        Block[] floors = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS};
        shell(s, floors[style], walls[style], Blocks.STRIPPED_OAK_LOG);
        BlockState bed = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        s.set(5, 0, 10, bed.setValue(BedBlock.PART, BedPart.FOOT));
        s.set(5, 0, 11, bed.setValue(BedBlock.PART, BedPart.HEAD));
        s.set(11, 0, 11, Blocks.BARREL);
        s.set(11, 0, 8, Blocks.OAK_FENCE);
        s.set(11, 1, 8, Blocks.WHITE_CARPET);
        s.human(7, 0, 8);
        s.human(9, 0, 3);
    }

    private static void plaza(Buildings.Site s) {
        for (int x = 5; x <= 10; x++) {
            for (int z = 5; z <= 10; z++) {
                boolean rim = x == 5 || x == 10 || z == 5 || z == 10;
                s.set(x, -1, z, rim ? Blocks.STONE_BRICKS : Blocks.WATER);
                if (rim) s.set(x, 0, z, Blocks.STONE_BRICK_SLAB);
            }
        }
        BlockState bench = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int x = 6; x <= 9; x++) s.set(x, 0, 13, bench);
        s.human(3, 0, 8);
        s.human(12, 0, 8);
        s.human(8, 0, 3);
        s.npc(12, 0, 11, ModEntities.MERCHANT.get());
    }

    /** Casa abandonada com um alçapão que leva ao porão do Mascareiro. */
    private static void hideout(Buildings.Site s) {
        shell(s, Blocks.DARK_OAK_PLANKS, Blocks.MOSSY_STONE_BRICKS, Blocks.DARK_OAK_LOG);
        s.set(5, 3, 5, Blocks.COBWEB);
        s.set(11, 3, 5, Blocks.COBWEB);
        s.set(5, 0, 11, Blocks.BARREL);
        for (int x = 4; x <= 12; x++) {
            for (int z = 4; z <= 12; z++) {
                boolean edge = x == 4 || x == 12 || z == 4 || z == 12;
                s.set(x, -7, z, Blocks.DEEPSLATE_BRICKS);
                for (int y = -6; y < -1; y++) s.set(x, y, z, edge ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = -6; y < -1; y++) s.set(11, y, 11, ladder);
        s.set(11, -1, 11, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, Direction.NORTH).setValue(TrapDoorBlock.HALF, Half.TOP));
        s.set(6, -6, 6, Blocks.SOUL_LANTERN);
        s.set(10, -6, 6, Blocks.SOUL_LANTERN);
        for (int x = 6; x <= 10; x++) s.set(x, -6, 9, Blocks.DARK_OAK_SLAB);
        s.npc(8, -6, 7, ModEntities.MASKER.get());
    }
}
