package com.carmesim;

import com.carmesim.entity.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class Shop {
    public static final int PRICE = 150;

    public static void open(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("<Mascareiro> Cada máscara custa " + PRICE + " ienes. Clique:"));
        for (int i = 1; i <= 3; i++) {
            String command = "/carmesim comprar " + i;
            p.sendSystemMessage(Component.literal("  [Máscara " + i + "]").withStyle(s -> s.withColor(ChatFormatting.GOLD)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
    }

    private static final int[] TIER_PRICE = {60, 150, 350};

    public static void openClothes(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("<Mercante> Roupas com proteção. Clique para comprar:"));
        for (int i = 0; i < Carmesim.CLOTHES.size(); i++) {
            String command = "/carmesim loja " + i;
            var name = new ItemStack(Carmesim.CLOTHES.get(i).get()).getHoverName().copy();
            p.sendSystemMessage(Component.literal("  ").append(name).append(" - " + TIER_PRICE[i / 3] + " ienes")
                    .withStyle(s -> s.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
        if (PlayerData.race(p) == Race.VORAX) open(p);
    }

    public static int buyClothes(ServerPlayer p, int index) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MERCHANT.get()).isEmpty();
        int price = TIER_PRICE[index / 3];
        if (!near || PlayerData.money(p) < price) {
            p.sendSystemMessage(Component.literal(!near ? "Chegue perto do Mercante." : "Dinheiro insuficiente."));
            return 0;
        }
        PlayerData.addMoney(p, -price);
        PlayerData.give(p, new ItemStack(Carmesim.CLOTHES.get(index).get()));
        return 1;
    }

    public static int buy(ServerPlayer p, int model) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MASKER.get() || n.getType() == ModEntities.MERCHANT.get()).isEmpty();
        String problem = !near ? "Chegue perto de um vendedor de máscaras."
                : PlayerData.race(p) != Race.VORAX ? "Só vendo para ghouls."
                : PlayerData.money(p) < PRICE ? "Dinheiro insuficiente." : null;
        if (problem != null) {
            p.sendSystemMessage(Component.literal(problem));
            return 0;
        }
        PlayerData.addMoney(p, -PRICE);
        PlayerData.give(p, new ItemStack(Carmesim.MASKS.get(model - 1).get()));
        return 1;
    }
}
