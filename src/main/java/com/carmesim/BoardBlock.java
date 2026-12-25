package com.carmesim;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Quadro de missões do café (ghouls) ou da CCG (membros). */
public class BoardBlock extends Block {
    private final boolean ccg;

    public BoardBlock(boolean ccg) {
        super(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS));
        this.ccg = ccg;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p) {
            boolean allowed = ccg
                    ? PlayerData.race(p) == Race.HUMANO && PlayerData.ccg(p) == PlayerData.MEMBER
                    : PlayerData.race(p) == Race.VORAX;
            if (!allowed) {
                p.sendSystemMessage(Component.literal(ccg ? "Quadro exclusivo para membros da CCG."
                        : "Só um quadro cheio de rabiscos... que você não entende."));
            } else if (p.isShiftKeyDown()) {
                Missions.clear(p);
                PlayerData.sync(p);
                p.sendSystemMessage(Component.literal("Missão cancelada."));
            } else if (ccg) {
                Missions.talk(p, "Quadro da CCG", Missions.KILL_GHOULS, Missions.SAVE_HUMANS);
            } else {
                Missions.talk(p, "Quadro do café", Missions.HUNT_HUMANS, Missions.HUNT_CCG);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
