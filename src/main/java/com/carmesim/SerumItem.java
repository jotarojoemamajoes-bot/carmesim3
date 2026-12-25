package com.carmesim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public class SerumItem extends Item {
    private final Race race;

    public SerumItem(Race race) {
        super(new Item.Properties().stacksTo(1));
        this.race = race;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (!sp.getAbilities().instabuild) stack.shrink(1);
            PlayerData.setRace(sp, race);
            String extra = race == Race.VORAX ? " - órgão: " + PlayerData.organ(sp).label : "";
            sp.displayClientMessage(Component.literal("Você agora é " + race.label + extra), false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
