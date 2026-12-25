package com.carmesim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Dados salvos no jogador. A tag PERSISTED sobrevive à morte. */
public final class PlayerData {
    public static final int MAX_ENERGY = 100;
    public static final int TRIAL = 1, MEMBER = 2;
    private static final UUID HEALTH_ID = UUID.fromString("7b0f2a54-3c1e-4d8a-9a2b-5f6c1d0e9a41");

    public static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!saved.contains(Carmesim.ID)) saved.put(Carmesim.ID, new CompoundTag());
        return saved.getCompound(Carmesim.ID);
    }

    public static Race race(Player p) { return Race.values()[tag(p).getInt("race")]; }
    public static Organ organ(Player p) { return Organ.values()[tag(p).getInt("organ")]; }
    public static int energy(Player p) { return tag(p).getInt("energy"); }
    public static boolean active(Player p) { return tag(p).getBoolean("active"); }

    public static boolean half(Player p) { return race(p) == Race.VORAX && tag(p).getBoolean("half"); }
    public static int money(Player p) { return tag(p).getInt("money"); }

    public static void addMoney(ServerPlayer p, int amount) {
        tag(p).putInt("money", Math.max(0, money(p) + amount));
        sync(p);
    }

    /** Ghoul com a kagune à mostra. */
    public static boolean revealing(Player p) { return race(p) == Race.VORAX && active(p); }

    public static boolean masked(Player p) {
        return p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem() instanceof MaskItem;
    }

    public static int xp(Player p) { return tag(p).getInt("xp"); }
    public static Rank rank(Player p) { return Rank.byXp(xp(p)); }
    public static int ccg(Player p) { return tag(p).getInt("ccg"); }

    public static void addXp(ServerPlayer p, int amount) {
        Rank before = rank(p);
        int pointsBefore = Skills.points(p);
        tag(p).putInt("xp", Math.max(0, xp(p) + amount));
        tag(p).putInt("xpMax", Math.max(tag(p).getInt("xpMax"), xp(p)));
        if (Skills.points(p) > pointsBefore) {
            p.sendSystemMessage(Component.literal("Ponto de habilidade! Aperte K."));
        }
        Rank after = rank(p);
        if (after != before) {
            applyRank(p);
            p.setHealth(p.getMaxHealth());
            p.sendSystemMessage(Component.literal("Você subiu para " + after.label + "!"));
        }
        sync(p);
    }

    /** Vida extra conforme o nível. */
    public static void applyRank(ServerPlayer p) {
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        health.removeModifier(HEALTH_ID);
        int extra = rank(p).extraHealth;
        if (extra > 0) {
            health.addPermanentModifier(new AttributeModifier(HEALTH_ID, "carmesim_rank", extra,
                    AttributeModifier.Operation.ADDITION));
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    public static void setEnergy(Player p, int value) {
        tag(p).putInt("energy", Math.max(0, Math.min(MAX_ENERGY, value)));
    }

    public static void setRace(ServerPlayer p, Race race) {
        CompoundTag t = tag(p);
        t.putInt("race", race.ordinal());
        t.putInt("organ", p.getRandom().nextInt(Organ.values().length));
        t.putBoolean("active", false);
        setEnergy(p, MAX_ENERGY);
        // trocar de raça recomeça a progressão
        t.putInt("xp", 0);
        t.putInt("ccg", 0);
        t.putBoolean("half", false);
        Missions.clear(p);
        Skills.reset(p);
        applyRank(p);
        sync(p);
    }

    /** Ticks que faltam para a habilidade recarregar. */
    public static int cooldown(Player p, int slot) {
        long left = tag(p).getLong("cd" + slot) - p.level().getGameTime();
        return left > 0 && left <= 200 ? (int) left : 0;
    }

    /** Avisa quem está vendo o jogador qual kagune desenhar. */
    public static void broadcastKagune(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new Net.Kagune(p.getId(), revealing(p) ? organ(p).ordinal() : -1));
    }

    public static void sync(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new Net.Sync(cooldown(p, 1), cooldown(p, 2), race(p).ordinal(), organ(p).ordinal(), energy(p), xp(p), ccg(p),
                        money(p), half(p) ? 1 : 0, tag(p).getInt("mType"), tag(p).getInt("mDone"), tag(p).getInt("mGoal")));
    }
}
