package com.example.examplemod.entity;

import com.example.examplemod.Config;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.impl.AzureDragonSkill;
import com.example.examplemod.relic.BowlItem;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.stage3.ArmorDisableManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.example.examplemod.stage3.Stage3Constants.*;

/** One short-lived, server-owned cast. The model is never a mob or a damageable target. */
public final class AzureEchoEntity extends Entity implements IEntityAdditionalSpawnData {
    public static final int SLASH_END = 8, TURN_END = 14, SWING_START = TURN_END + 20;
    public static final int SWING_FRAMES = 8, SWEEP_TICKS = SWING_START + SWING_FRAMES + 4, ASCENT_TICKS = 20, BREATH_TICKS = 60, FIRST_SLASH = 5;
    public static final int BREATH_START = SWEEP_TICKS + ASCENT_TICKS;
    public static final int TREMBLE_TICKS = ASCENT_TICKS + BREATH_TICKS;
    private static final EntityDataAccessor<Boolean> TRANSFORMED =
            SynchedEntityData.defineId(AzureEchoEntity.class, EntityDataSerializers.BOOLEAN);
    public static final double BREATH_RANGE = 12, SWEEP_RADIUS = 4.5, CLEAVE_RANGE = 4;
    private static final Map<UUID, AzureEchoEntity> ACTIVE = new HashMap<>();
    private final java.util.Set<UUID> drained = new java.util.HashSet<>();
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final Map<LivingEntity, Integer> contact = new HashMap<>();
    private ServerPlayer caster;
    private int casterId;
    private SkillRank rank = SkillRank.NORMAL;
    private float initialYaw;

    public AzureEchoEntity(EntityType<? extends AzureEchoEntity> type, Level level) {
        super(type, level);
        noPhysics = noCulling = true;
    }

    public static boolean cast(ServerPlayer player, SkillRank rank) {
        if (busy(player)) return false;
        AzureEchoEntity echo = new AzureEchoEntity(ModEntities.AZURE_ECHO.get(), player.level());
        echo.caster = player;
        echo.casterId = player.getId();
        echo.initialYaw = player.getYRot();
        echo.rank = rank;
        echo.setPos(player.position());
        if (!player.level().addFreshEntity(echo)) return false;
        ACTIVE.put(player.getUUID(), echo);
        return true;
    }

    public static AzureEchoEntity current(Player player) {
        if (player.level().isClientSide()) {
            return player.level().getEntitiesOfClass(AzureEchoEntity.class, player.getBoundingBox().inflate(5),
                    e -> e.casterId == player.getId() && e.tickCount < e.duration()).stream().findFirst().orElse(null);
        }
        AzureEchoEntity echo = ACTIVE.get(player.getUUID());
        return echo != null && echo.caster == player && echo.level() == player.level() && !echo.isRemoved() ? echo : null;
    }

    public static boolean busy(Player player) { return current(player) != null; }
    public static boolean locked(Player player) {
        AzureEchoEntity echo = current(player);
        return echo != null && echo.transformed();
    }

    @Override public void onRemovedFromWorld() {
        if (caster != null) ACTIVE.remove(caster.getUUID(), this);
        super.onRemovedFromWorld();
    }

    public void holdPosition() {
        if (!transformed() || caster == null || !caster.isAlive()) return;
        caster.setDeltaMovement(Vec3.ZERO);
        caster.fallDistance = 0;
        if (caster.distanceToSqr(position()) > 0.0001) {
            caster.connection.teleport(getX(), getY(), getZ(), caster.getYRot(), caster.getXRot());
        }
    }

    public int duration() {
        return switch (rank) {
            case NORMAL -> 9;
            case MEDIUM -> transformed() ? BREATH_START + BREATH_TICKS : SWEEP_TICKS;
            case ULTIMATE -> FIRST_SLASH + BULL_SLASH_COUNT * BULL_SLASH_INTERVAL;
        };
    }

    @Override public void tick() {
        try (var attack = com.example.examplemod.relic.TrialAttack.resume(this)) {
            tickCast();
        }
    }

    private void tickCast() {
        super.tick();
        if (level().isClientSide()) return;
        if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.level() != level() || caster.isSpectator()) {
            discard();
            return;
        }
        if (transformed()) holdPosition();
        else setPos(caster.position());
        if (rank == SkillRank.NORMAL && tickCount == 4) strike(false);
        if (rank == SkillRank.ULTIMATE && tickCount >= FIRST_SLASH && tickCount < duration()
                && (tickCount - FIRST_SLASH) % BULL_SLASH_INTERVAL == 0) strike(true);
        if (rank == SkillRank.MEDIUM && tickCount == 4) strike(false);
        if (rank == SkillRank.MEDIUM && tickCount == TURN_END)
            level().playSound(null, blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.55F, 0.6F);
        if (rank == SkillRank.MEDIUM && tickCount > SWING_START && tickCount <= SWEEP_TICKS) sweep();
        if (rank == SkillRank.MEDIUM && tickCount == SWEEP_TICKS) {
            boolean caught = false;
            for (LivingEntity target : contact.keySet()) {
                if (hits.containsKey(target.getUUID()) && target.isAlive() && target.level() == level()) {
                    tremble(target);
                    caught = true;
                }
            }
            contact.clear();
            if (caught) {
                entityData.set(TRANSFORMED, true);
                caster.stopUsingItem();
                holdPosition();
            }
        }
        if (transformed() && tickCount >= BREATH_START && tickCount < duration()) {
            if (tickCount == BREATH_START) sound(true);
            if ((tickCount - BREATH_START) % AZURE_BREATH_PULSE_INTERVAL == 0) breathe();
        }
        if (tickCount >= duration()) discard();
    }

    private boolean enemy(LivingEntity target) {
        if (target == caster || !target.isAlive() || !target.isAttackable() || target.isSpectator()
                || caster.isAlliedTo(target) || target instanceof OwnableEntity pet && caster.equals(pet.getOwner())) return false;
        if (target instanceof Player player && (player.isCreative() || !caster.canHarmPlayer(player)
                || !caster.serverLevel().getServer().isPvpAllowed())) return false;
        return caster.hasLineOfSight(target);
    }

    private void tremble(LivingEntity target) {
        applyDebuff(target, ModEffects.TREMBLING.get(), TREMBLE_TICKS);
        target.stopUsingItem();
        if (target instanceof Mob mob) mob.setTarget(null);
    }

    // Each tick covers the entire angular interval traversed since the previous frame.
    private void sweep() {
        int frame = tickCount - SWING_START - 1;
        if (frame == 0) sound(false);
        if (frame < SWING_FRAMES) {
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class,
                    caster.getBoundingBox().inflate(SWEEP_RADIUS, 1.25, SWEEP_RADIUS), this::enemy)) {
                Vec3 offset = target.position().subtract(position());
                if (offset.horizontalDistanceSqr() > SWEEP_RADIUS * SWEEP_RADIUS) continue;
                double angle = Math.toDegrees(Math.atan2(-offset.x, offset.z)) - initialYaw;
                double turn = angle / 360 - Math.floor(angle / 360);
                if ((int) (turn * SWING_FRAMES) == frame) contact.putIfAbsent(target, tickCount);
            }
        }
        int accent = -1;
        for (var entry : contact.entrySet()) {
            LivingEntity target = entry.getKey();
            int dt = tickCount - entry.getValue();
            if ((dt == 0 || dt == 2 || dt == 4) && target.level() == level() && enemy(target)
                    && target.position().subtract(position()).horizontalDistanceSqr() <= SWEEP_RADIUS * SWEEP_RADIUS) {
                if (damage(target, dt == 4 ? 4 : 2)) {
                    accent = Math.max(accent, dt);
                    if (target.isAlive()) tremble(target);
                }
            }
        }
        // One impact per beat even when the sweep crosses a crowd.
        if (accent >= 0) level().playSound(null, blockPosition(), accent == 4
                ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, accent == 4 ? 1.15F : 0.72F, 1.1F - accent * 0.12F);
    }

    public static Vec3 breathEnd(Player source, Vec3 origin, Vec3 direction) {
        return SkillEffectEntity.blockHit(source, origin, origin.add(direction.scale(BREATH_RANGE))).getLocation();
    }

    private void breathe() {
        Vec3 origin = caster.getEyePosition();
        Vec3 aim = caster.getLookAngle();
        Vec3 end = breathEnd(caster, origin, aim);
        double reach = origin.distanceTo(end);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(origin, end).inflate(2), this::enemy)) {
            double depth = target.getBoundingBox().getCenter().subtract(origin).dot(aim);
            if (depth < 0 || depth > reach + target.getBbWidth() * 0.5) continue;
            double radius = 0.42 + Math.min(reach, depth) * 0.105;
            AABB bounds = target.getBoundingBox().inflate(radius);
            if (bounds.contains(origin) || bounds.clip(origin, end).isPresent()) damage(target, AZURE_BREATH_DAMAGE);
        }
    }

    private void strike(boolean ultimate) {
        sound(false);
        double reach = ultimate ? BULL_SLASH_RANGE : CLEAVE_RANGE;
        Vec3 forward = Vec3.directionFromRotation(0, ultimate ? caster.getYRot() : initialYaw);
        double minDot = Math.cos(Math.toRadians(ultimate ? BULL_SLASH_HALF_ANGLE : 55));
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(reach, 1.75, reach), this::enemy)) {
            Vec3 offset = target.position().subtract(position()).multiply(1, 0, 1);
            if (offset.lengthSqr() > reach * reach || offset.dot(forward) < offset.length() * minDot) continue;
            // The opening cut applies control. All eight damage points belong to the tail.
            if (rank == SkillRank.MEDIUM) {
                if (target instanceof ServerPlayer p && BowlItem.guarding(p)) continue;
                tremble(target);
                continue;
            }
            if (damage(target, ultimate ? Config.azureEightfoldDamagePerHit : 10) && ultimate && target.isAlive()
                    && hits.get(target.getUUID()) == 7) {
                applyDebuff(target, ModEffects.ARMOR_BREAK.get(), BULL_SLASH_ARMOR_DISABLE_TICKS);
                if (target.getUseItem().canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)) target.stopUsingItem();
                if (target instanceof ServerPlayer player) ArmorDisableManager.disableArmor(player, BULL_SLASH_ARMOR_DISABLE_TICKS);
                level().playSound(null, target.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1, 0.8F);
            }
        }
    }

    private void applyDebuff(LivingEntity target, MobEffect effect, int ticks) {
        MobEffectInstance instance = new MobEffectInstance(effect, ticks, 0, false, false, true);
        instance.setCurativeItems(new java.util.ArrayList<>());
        target.addEffect(instance, caster);
    }

    private boolean damage(LivingEntity target, float amount) {
        // Only consecutive hits of this cast can bypass vanilla's damage cooldown.
        boolean repeat = hits.containsKey(target.getUUID());
        int old = target.invulnerableTime;
        if (repeat) target.invulnerableTime = 0;
        try {
            if (!SkillManager.applySkillDamage(caster, target, amount)) return false;
            target.setLastHurtByPlayer(caster);
            hits.merge(target.getUUID(), 1, Integer::sum);
            // A protected hit does not spend this budget. Slash eight can follow a break on slash seven.
            if (!drained.contains(target.getUUID()) && SkillManager.applySkillQiDrain(caster, target, AzureDragonSkill.cost(rank)))
                drained.add(target.getUUID());
            return true;
        } finally {
            if (repeat) target.invulnerableTime = old;
        }
    }

    private void sound(boolean roar) {
        level().playSound(null, blockPosition(), roar ? SoundEvents.ENDER_DRAGON_SHOOT : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, roar ? 0.7F : 1, 0.8F + random.nextFloat() * 0.35F);
    }

    public SkillRank rank() { return rank; }
    public boolean transformed() { return entityData.get(TRANSFORMED); }
    public float initialYaw() { return initialYaw; }
    public Entity owner() { return level().getEntity(casterId); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 80 * 80; }
    @Override public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(casterId).writeEnum(rank).writeFloat(initialYaw);
        buf.writeVarInt(tickCount);
    }
    @Override public void readSpawnData(FriendlyByteBuf buf) {
        casterId = buf.readVarInt();
        rank = buf.readEnum(SkillRank.class);
        initialYaw = buf.readFloat();
        tickCount = buf.readVarInt();
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override protected void defineSynchedData() { entityData.define(TRANSFORMED, false); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
