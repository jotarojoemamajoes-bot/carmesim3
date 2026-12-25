package com.carmesim;

import com.carmesim.entity.GhoulEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.UUID;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class ServerEvents {

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        PlayerData.applyRank(p);
        PlayerData.sync(p);
        if (PlayerData.race(p) == Race.NENHUMA) {
            p.sendSystemMessage(Component.literal("Carmesim: escolha sua raça (clique)"));
            p.sendSystemMessage(button("[Humano]", "humano", ChatFormatting.AQUA)
                    .copy().append("  ").append(button("[Ghoul]", "ghoul", ChatFormatting.RED)));
        }
    }

    private static Component button(String text, String arg, ChatFormatting color) {
        return Component.literal(text).withStyle(s -> s.withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/carmesim raca " + arg)));
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("carmesim")
                .then(Commands.literal("raca")
                        .then(choose("humano", Race.HUMANO))
                        .then(choose("ghoul", Race.VORAX)))
                .then(Commands.literal("xp").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("valor", IntegerArgumentType.integer(0, 10000)).executes(ctx -> {
                            PlayerData.addXp(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "valor"));
                            return 1;
                        })))
                .then(Commands.literal("dinheiro").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("valor", IntegerArgumentType.integer(0, 100000)).executes(ctx -> {
                            PlayerData.addMoney(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "valor"));
                            return 1;
                        })))
                .then(Commands.literal("hospital")
                        .then(treat("protese")).then(treat("cirurgia")).then(treat("transplante")))
                .then(Commands.literal("curar").requires(src -> src.hasPermission(2)).executes(ctx -> {
                    Body.set(ctx.getSource().getPlayerOrException(), 0, 0);
                    return 1;
                }))
                .then(Commands.literal("loja").then(Commands.argument("item", IntegerArgumentType.integer(0, 8))
                        .executes(ctx -> Shop.buyClothes(ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "item")))))
                .then(Commands.literal("comprar").then(Commands.argument("modelo", IntegerArgumentType.integer(1, 3))
                        .executes(ctx -> Shop.buy(ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "modelo")))))
                .then(Commands.literal("construir").requires(src -> src.hasPermission(2))
                        .then(build("cafe", false))
                        .then(build("ccg", true))
                        .then(Commands.literal("hospital").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            Buildings.hospital(p.serverLevel(), p.blockPosition().offset(-5, 0, 3), null);
                            return 1;
                        }))
                        .then(Commands.literal("cidade").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            var kinds = City.layout(p.getRandom());
                            var corner = p.blockPosition().offset(-24, 0, 3);
                            for (int i = 0; i < 9; i++) {
                                City.plot(p.serverLevel(), corner.offset(i % 3 * City.PLOT, 0, i / 3 * City.PLOT),
                                        kinds.get(i), null);
                            }
                            return 1;
                        })))
                .then(Commands.literal("evento").requires(src -> src.hasPermission(2))
                        .then(event("invasao", Events.Kind.INVASAO))
                        .then(event("patrulha", Events.Kind.PATRULHA))
                        .then(event("procurado", Events.Kind.PROCURADO))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> treat(String what) {
        return Commands.literal(what).executes(ctx -> Hospital.treat(ctx.getSource().getPlayerOrException(), what));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> event(String name, Events.Kind kind) {
        return Commands.literal(name).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            return Events.start(p.serverLevel(), p.blockPosition(), kind) ? 1 : 0;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String name, boolean ccg) {
        return Commands.literal(name).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            Buildings.build(p.serverLevel(), p.blockPosition().offset(-5, 0, 3), ccg, null);
            return 1;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> choose(String name, Race race) {
        return Commands.literal(name).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            if (PlayerData.race(p) != Race.NENHUMA && !ctx.getSource().hasPermission(2)) {
                ctx.getSource().sendFailure(Component.literal("Você já escolheu. Use um soro para mudar."));
                return 0;
            }
            PlayerData.setRace(p, race);
            // quem nasce ghoul tem 10% de chance de ser meio-ghoul
            if (race == Race.VORAX && p.getRandom().nextInt(10) == 0) {
                PlayerData.tag(p).putBoolean("half", true);
                p.sendSystemMessage(Component.literal("Você nasceu meio-ghoul! +15% de dano e energia em dobro."));
                PlayerData.sync(p);
            }
            String extra = race == Race.VORAX ? " - órgão: " + PlayerData.organ(p).label : "";
            p.sendSystemMessage(Component.literal("Você agora é " + race.label + extra));
            return 1;
        });
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (PlayerData.race(p) == Race.NENHUMA) return;
        kaguneMelee(p);
        Skills.apply(p);
        if (p.tickCount % 10 != 0) return;
        PlayerData.broadcastKagune(p);
        int energy = PlayerData.energy(p);
        PlayerData.setEnergy(p, energy + (PlayerData.half(p) ? 2 : 1));
        // regeneração do Vorax: gasta energia para curar
        if (PlayerData.race(p) == Race.VORAX && p.tickCount % 40 == 0 && energy > 50
                && p.isAlive() && p.getHealth() < p.getMaxHealth()) {
            p.heal(1F);
            PlayerData.setEnergy(p, energy - 5);
        }
        PlayerData.sync(p);
    }

    private static final UUID MELEE_ID = UUID.fromString("2c9a6f0e-8d4b-4f1a-bb0e-3e7a91c5d214");

    /** Com a kagune ativa e a mão vazia, o golpe é da própria kagune. */
    private static void kaguneMelee(ServerPlayer p) {
        var attack = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) return;
        int bonus = PlayerData.revealing(p) && p.getMainHandItem().isEmpty() ? PlayerData.organ(p).melee : 0;
        var current = attack.getModifier(MELEE_ID);
        if (current != null && current.getAmount() == bonus) return;
        attack.removeModifier(MELEE_ID);
        if (bonus > 0) attack.addTransientModifier(new AttributeModifier(MELEE_ID, "carmesim_kagune", bonus,
                AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        Entity killer = event.getSource().getEntity();
        if (killer instanceof ServerPlayer p && p != victim) {
            Progress.playerKill(p, victim);
            if (Skills.has(p, Skill.FOME)) p.heal(4F);
        }
        // ghouls mob se alimentam de quem abatem
        if (killer instanceof GhoulEntity ghoul && !(victim instanceof GhoulEntity)) ghoul.feed();
        if (victim instanceof ServerPlayer dead) {
            PlayerData.tag(dead).putBoolean("active", false);
            if (PlayerData.race(dead) != Race.NENHUMA) {
                // morrer custa 10% do dinheiro e do XP
                int money = PlayerData.money(dead) / 10, xp = PlayerData.xp(dead) / 10;
                PlayerData.tag(dead).putInt("money", PlayerData.money(dead) - money);
                PlayerData.tag(dead).putInt("xp", PlayerData.xp(dead) - xp);
                dead.sendSystemMessage(Component.literal("Você perdeu " + money + " ienes e " + xp + " XP."));
            }
        }
    }

    @SubscribeEvent
    public static void defense(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            event.setAmount(event.getAmount() * (1F - 0.07F * Skills.level(p, Skill.DEFESA)));
        }
    }

    /** O nível do jogador aumenta o dano dele (corpo a corpo e habilidades). */
    @SubscribeEvent
    public static void damage(LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof ServerPlayer p && PlayerData.race(p) != Race.NENHUMA) {
            event.setAmount(event.getAmount() * PlayerData.rank(p).damage * (PlayerData.half(p) ? 1.15F : 1F)
                    * (1F + 0.08F * Skills.level(p, Skill.FORCA)));
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            // renascer devolve o corpo inteiro (voltar do End não conta)
            if (!event.isEndConquered()) Body.set(p, 0, 0);
            PlayerData.applyRank(p);
            p.setHealth(p.getMaxHealth());
            PlayerData.setEnergy(p, PlayerData.MAX_ENERGY);
            PlayerData.sync(p);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) PlayerData.sync(p);
    }
}
