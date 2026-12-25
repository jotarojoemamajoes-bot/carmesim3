package com.carmesim;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String V = "7";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Carmesim.ID, "main"), () -> V, V::equals, V::equals);

    /** Cliente -> servidor: 0 = arma, 1 = habilidade 1, 2 = habilidade 2. */
    public record Action(int id) {}

    /** Servidor -> cliente: dados para o HUD. */
    public record Dialog(int entity, String name, String line, int bond, boolean following) {}

    public record Choice(int entity, int choice) {}

    public record SkillState(int race, int points, int levels) {}

    public record SkillBuy(int skill) {}

    public record BodyState(int entity, int lost, int prosthetic) {}

    public record Kagune(int entity, int organ) {}

    public record Anim(int entity, int slot) {}

    public record Sync(int cd1, int cd2, int race, int organ, int energy, int xp, int ccg,
                       int money, int half, int mission, int done, int goal) {}

    public static void register() {
        CHANNEL.registerMessage(7, SkillState.class,
                (SkillState m, FriendlyByteBuf b) -> {
                    b.writeInt(m.race());
                    b.writeInt(m.points());
                    b.writeInt(m.levels());
                },
                (FriendlyByteBuf b) -> new SkillState(b.readInt(), b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientSkills.open(m)));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(8, SkillBuy.class,
                (SkillBuy m, FriendlyByteBuf b) -> b.writeInt(m.skill()),
                (FriendlyByteBuf b) -> new SkillBuy(b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        var sender = ctx.get().getSender();
                        if (sender != null) Skills.buy(sender, m.skill());
                    });
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(6, BodyState.class,
                (BodyState m, FriendlyByteBuf b) -> {
                    b.writeInt(m.entity());
                    b.writeInt(m.lost());
                    b.writeInt(m.prosthetic());
                },
                (FriendlyByteBuf b) -> new BodyState(b.readInt(), b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> ClientState.body(m));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(4, Dialog.class,
                (Dialog m, FriendlyByteBuf b) -> {
                    b.writeInt(m.entity());
                    b.writeUtf(m.name());
                    b.writeUtf(m.line());
                    b.writeInt(m.bond());
                    b.writeBoolean(m.following());
                },
                (FriendlyByteBuf b) -> new Dialog(b.readInt(), b.readUtf(), b.readUtf(), b.readInt(), b.readBoolean()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientDialog.open(m)));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(5, Choice.class,
                (Choice m, FriendlyByteBuf b) -> {
                    b.writeInt(m.entity());
                    b.writeInt(m.choice());
                },
                (FriendlyByteBuf b) -> new Choice(b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        var sender = ctx.get().getSender();
                        if (sender != null) Social.choose(sender, m.entity(), m.choice());
                    });
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(2, Kagune.class,
                (Kagune m, FriendlyByteBuf b) -> {
                    b.writeInt(m.entity());
                    b.writeInt(m.organ());
                },
                (FriendlyByteBuf b) -> new Kagune(b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> ClientState.kagune(m));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(3, Anim.class,
                (Anim m, FriendlyByteBuf b) -> {
                    b.writeInt(m.entity());
                    b.writeInt(m.slot());
                },
                (FriendlyByteBuf b) -> new Anim(b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientAnims.play(m.entity(), m.slot())));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(0, Action.class,
                (Action m, FriendlyByteBuf b) -> b.writeVarInt(m.id()),
                (FriendlyByteBuf b) -> new Action(b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        var player = ctx.get().getSender();
                        if (player != null) Abilities.handle(player, m.id());
                    });
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, Sync.class,
                (Sync m, FriendlyByteBuf b) -> {
                    b.writeVarInt(m.cd1());
                    b.writeVarInt(m.cd2());
                    b.writeVarInt(m.race());
                    b.writeVarInt(m.organ());
                    b.writeVarInt(m.energy());
                    b.writeVarInt(m.xp());
                    b.writeVarInt(m.ccg());
                    b.writeVarInt(m.money());
                    b.writeVarInt(m.half());
                    b.writeVarInt(m.mission());
                    b.writeVarInt(m.done());
                    b.writeVarInt(m.goal());
                },
                (FriendlyByteBuf b) -> new Sync(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                        b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                        b.readVarInt(), b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> ClientState.apply(m));
                    ctx.get().setPacketHandled(true);
                });
    }
}
