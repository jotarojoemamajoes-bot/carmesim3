package com.carmesim.entity;

import com.carmesim.PlayerData;
import com.carmesim.Rank;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/** Base dos mobs: 5 skins, nível de poder e um dos 5 poderes. */
public abstract class CarmesimMob extends PathfinderMob {
    public static final int VARIANTS = 10;
    /** Jogadores que este mob reconhece como ameaça. */
    private final java.util.Set<java.util.UUID> remembered = new java.util.HashSet<>();
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(CarmesimMob.class, EntityDataSerializers.INT);
    private int rank, power, cooldown = 60;

    protected CarmesimMob(EntityType<? extends CarmesimMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public abstract String skin();

    public boolean isEnemy(LivingEntity e) { return false; }

    public Rank rank() { return Rank.byIndex(rank); }

    protected int power() { return power; }

    public int variant() { return entityData.get(VARIANT); }

    private static final String[] NAMES = {"Aiko", "Haru", "Ren", "Yuki", "Sora", "Mika", "Daichi", "Nao",
            "Kenta", "Rin", "Akira", "Hina", "Toru", "Emi", "Shin", "Mei"};
    protected String firstName = "";
    /** Laço com cada jogador, de -100 a 100. */
    private final java.util.Map<java.util.UUID, Integer> bonds = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, Long> lastBond = new java.util.HashMap<>();
    private java.util.UUID following;
    /** Alvo escolhido para proteger um amigo. */
    protected LivingEntity defending;

    public int bond(LivingEntity e) { return bonds.getOrDefault(e.getUUID(), 0); }

    public boolean hasBonds() { return !bonds.isEmpty(); }

    public void addBond(net.minecraft.world.entity.player.Player p, int amount) {
        bonds.put(p.getUUID(), Math.max(-100, Math.min(100, bond(p) + amount)));
        setPersistenceRequired();
        if (bond(p) < 60 && isFollowing(p)) following = null;
    }

    /** Ganho de laço por conversa, no máximo uma vez a cada 30 segundos. */
    public boolean earnBond(net.minecraft.world.entity.player.Player p, int amount) {
        long now = level().getGameTime();
        if (now - lastBond.getOrDefault(p.getUUID(), -10000L) < 600) return false;
        lastBond.put(p.getUUID(), now);
        addBond(p, amount);
        return true;
    }

    public boolean isFollowing(net.minecraft.world.entity.player.Player p) { return p.getUUID().equals(following); }

    public void toggleFollow(net.minecraft.world.entity.player.Player p) {
        following = isFollowing(p) ? null : p.getUUID();
    }

    /** Nome mostrado ao olhar para o mob; vazio para NPCs. */
    protected String label() { return firstName; }

    public void refreshName() {
        if (!label().isEmpty()) setCustomName(Component.literal(label()));
    }

    public String displayName() { return firstName.isEmpty() ? "Estranho" : firstName; }

    /** Anda atrás do amigo que pediu companhia. */
    protected net.minecraft.world.entity.ai.goal.Goal followFriend() {
        return new net.minecraft.world.entity.ai.goal.Goal() {
            private net.minecraft.world.entity.player.Player friend;

            {
                setFlags(java.util.EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                friend = following == null ? null : level().getPlayerByUUID(following);
                return friend != null && getTarget() == null && distanceTo(friend) > 4;
            }

            @Override
            public boolean canContinueToUse() {
                return following != null && friend.isAlive() && getTarget() == null && distanceTo(friend) > 3;
            }

            @Override
            public void tick() {
                if (tickCount % 10 == 0) getNavigation().moveTo(friend, 1.1);
            }
        };
    }

    /** Amigos próximos (70+) reagem a quem ataca o jogador. */
    protected void defendFriends() {
        if (defending != null && (!defending.isAlive() || distanceTo(defending) > 24)) {
            if (getTarget() == defending) setTarget(null);
            defending = null;
        }
        if (tickCount % 10 != 0 || getTarget() != null) return;
        for (var p : level().players()) {
            if (bond(p) < 70 || distanceTo(p) > 16) continue;
            LivingEntity attacker = p.getLastHurtByMob();
            if (attacker != null && attacker != this && attacker.isAlive()
                    && p.tickCount - p.getLastHurtByMobTimestamp() < 100) {
                defending = attacker;
                setTarget(attacker);
            }
        }
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player,
                                                              net.minecraft.world.InteractionHand hand) {
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || getTarget() != null) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer p) com.carmesim.Social.open(p, this);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    public boolean knows(LivingEntity e) { return remembered.contains(e.getUUID()); }

    public void remember(net.minecraft.world.entity.player.Player p) {
        if (remembered.add(p.getUUID())) setPersistenceRequired();
    }

    protected boolean accepts(LivingEntity e) { return bond(e) >= 75; }

    /** Guarda o rosto de ghouls vistos com a kagune e sem máscara. */
    protected void watch() {
        if (tickCount % 10 != 0) return;
        for (var p : level().players()) {
            if (p.isCreative() || p.isSpectator() || distanceTo(p) > 16) continue;
            if (PlayerData.revealing(p) && !PlayerData.masked(p) && hasLineOfSight(p) && !accepts(p) && !knows(p)) {
                if (bond(p) > 0) addBond(p, -bond(p));
                remember(p);
            }
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && source.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && !PlayerData.masked(p)) {
            remember(p);
            addBond(p, -40);
        }
        return result;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(VARIANT, random.nextInt(VARIANTS));
        power = random.nextInt(5);
        firstName = NAMES[random.nextInt(NAMES.length)];
        // nível 4 é o mais comum, Especial é raro
        int roll = random.nextInt(100);
        rank = roll < 45 ? 0 : roll < 75 ? 1 : roll < 90 ? 2 : roll < 98 ? 3 : 4;
        onSpawned();
        refreshName();
        return data;
    }

    protected void onSpawned() {}

    /** Ajusta vida, dano e nome conforme o nível (só ghouls e CCG). */
    protected void applyLevel() {
        Rank r = rank();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(20 + rank * 12);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3 * r.damage);
        setHealth(getMaxHealth());
    }

    public void forceRank(int level, String name) {
        rank = level;
        firstName = name;
        applyLevel();
        refreshName();
    }

    /** Usa uma habilidade no alvo de tempos em tempos; níveis altos usam mais. */
    protected void useSkills() {
        LivingEntity target = getTarget();
        if (--cooldown > 0 || target == null || !target.isAlive()) return;
        if (distanceTo(target) > 8 || !hasLineOfSight(target)) return;
        getLookControl().setLookAt(target);
        var look = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        cast(1 + random.nextInt(2), look, 0.35F + 0.15F * rank);
        cooldown = 160 - rank * 20;
    }

    protected void cast(int slot, net.minecraft.world.phys.Vec3 look, float mult) {}

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("variant", variant());
        tag.putInt("rank", rank);
        tag.putInt("power", power);
        var list = new net.minecraft.nbt.ListTag();
        remembered.forEach(id -> list.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        tag.put("remembered", list);
        tag.putString("firstName", firstName);
        if (following != null) tag.putUUID("following", following);
        var friends = new net.minecraft.nbt.ListTag();
        bonds.forEach((id, value) -> {
            var entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putInt("value", value);
            friends.add(entry);
        });
        tag.put("bonds", friends);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, Math.floorMod(tag.getInt("variant"), VARIANTS));
        rank = tag.getInt("rank");
        power = Math.floorMod(tag.getInt("power"), 5);
        firstName = tag.getString("firstName");
        following = tag.hasUUID("following") ? tag.getUUID("following") : null;
        bonds.clear();
        for (var entry : tag.getList("bonds", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var compound = (CompoundTag) entry;
            bonds.put(compound.getUUID("id"), compound.getInt("value"));
        }
        remembered.clear();
        for (var entry : tag.getList("remembered", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
            remembered.add(net.minecraft.nbt.NbtUtils.loadUUID(entry));
        }
    }
}
