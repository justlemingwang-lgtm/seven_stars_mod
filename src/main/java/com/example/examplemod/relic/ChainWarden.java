package com.example.examplemod.relic;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** One combat clock per warden. A ship owns the encounter, but never treats the hook as a death bond. */
public final class ChainWarden extends Monster {
    public enum Move { SEEK, SLASH, SWEEP, HOOK, WINCH, REEL, RECOVER, KNEEL, PYRE, ERUPT }
    public static final int SLASH_RECOVERY = 10;
    private static final int SLASH_COOLDOWN = 40;
    private static final double SLASH_REACH = 3;
    public static final int PYRE_TICKS = 26, WINCH_TICKS = 30, ERUPT_TICKS = 8;
    public static final double PYRE_RADIUS = 2.75;
    private static final int PYRE_COST = 36, PILLAR_COST = 24;
    private static final double PYRE_RANGE = 18;
    // Chain strikes seal the bowl. The independent fire spell respects a functioning defense.
    private enum Strike {
        SLASH(8, 16, false, true), SWEEP(13, 12, false, true), COLLISION(12, 44, true, true), PYRE(8, 32, true, false);

        final int damage, drain;
        final boolean magic, sealsBowl;

        Strike(int damage, int drain, boolean magic, boolean sealsBowl) {
            this.damage = damage;
            this.drain = drain;
            this.magic = magic;
            this.sealsBowl = sealsBowl;
        }
    }
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(ChainWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(ChainWarden.class, EntityDataSerializers.INT);
    private ChainPost pillar;
    private int remaining, slashCooldown, sweepCooldown, hookCooldown, pyreCooldown;
    private UUID lastVictim;
    private Vec3 aim = Vec3.ZERO;
    private static final EntityDataAccessor<org.joml.Vector3f> IMPACT = SynchedEntityData.defineId(ChainWarden.class, EntityDataSerializers.VECTOR3);
    public Vec3 impact() { return new Vec3(entityData.get(IMPACT)); }
    private float ringDamage;

    public ChainWarden(EntityType<? extends ChainWarden> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 96).add(Attributes.ARMOR, 10)
                .add(Attributes.MOVEMENT_SPEED, .26).add(Attributes.KNOCKBACK_RESISTANCE, .4)
                .add(Attributes.ATTACK_DAMAGE, Strike.SWEEP.damage).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOVE, 0);
        entityData.define(START, 0);
        entityData.define(IMPACT, new org.joml.Vector3f());
    }

    public Move moveType() { return Move.values()[entityData.get(MOVE)]; }
    public int elapsed() { return Math.max(0, (int)level().getGameTime() - entityData.get(START)); }
    ChainPost pillar() { return pillar; }
    public boolean exposed() { return moveType() == Move.WINCH || moveType() == Move.REEL; }

    private void clearPillar() {
        if (pillar != null) {
            pillar.discard();
            pillar = null;
        }
    }

    @Override public void remove(RemovalReason reason) {
        clearPillar();
        super.remove(reason);
    }

    private void start(Move move, int ticks) {
        entityData.set(MOVE, move.ordinal());
        entityData.set(START, (int)level().getGameTime());
        remaining = ticks;
        if (!exposed()) clearPillar();
        if (move != Move.SEEK) getNavigation().stop();
    }

    @Override public void aiStep() {
        super.aiStep();
        // Spawn eggs also work away from a ship, using the same summoned pillar and spell rotation.
        if (level() instanceof ServerLevel server && isAlive() && !isNoAi() && !getPersistentData().contains(ShipTrial.SITE)) {
            var nearby = server.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(22),
                    p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && !isAlliedTo(p));
            if (nearby.isEmpty()) {
                if (moveType() != Move.SEEK) start(Move.SEEK, 0);
                getNavigation().stop();
                if (getTarget() != null) setTarget(null);
            } else fight(nearby);
        }
    }

    private void face(Vec3 direction) {
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    private void track(ServerPlayer target) {
        aim = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        face(aim);
    }

    void fight(List<ServerPlayer> players) {
        if (slashCooldown > 0) slashCooldown--;
        if (sweepCooldown > 0) sweepCooldown--;
        if (hookCooldown > 0) hookCooldown--;
        if (pyreCooldown > 0) pyreCooldown--;
        if (remaining > 0) remaining--;
        var target = players.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElseThrow();
        switch (moveType()) {
            case SEEK -> {
                // Strike on entry, never during another windup, stagger, or recovery.
                if (slashCooldown == 0 && distanceToSqr(target) <= SLASH_REACH * SLASH_REACH) {
                    var close = players.stream().filter(p -> distanceToSqr(p) <= SLASH_REACH * SLASH_REACH && hasLineOfSight(p))
                            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                    if (close != null) {
                        slash(close);
                        break;
                    }
                }
                if (hookCooldown == 0 && QiManager.getQi(this) >= PILLAR_COST && (distanceTo(target) > 3 || getHealth() <= getMaxHealth() / 2)) {
                    var aimTarget = players.stream().filter(p -> distanceToSqr(p) <= 100 && hasLineOfSight(p))
                            .min(Comparator.comparing((ServerPlayer p) -> p.getUUID().equals(lastVictim))
                                    .thenComparingDouble(this::distanceToSqr)).orElse(null);
                    if (aimTarget != null) {
                        setTarget(aimTarget);
                        track(aimTarget);
                        start(Move.HOOK, 26);
                        playSound(SoundEvents.CHAIN_PLACE, 1.2F, .65F);
                        hookCooldown = 200;
                        break;
                    }
                }
                // Punish kiting and follow up a sweep. Commit to one spot for the whole windup.
                if (pyreCooldown == 0 && (sweepCooldown > 0 || distanceToSqr(target) > 12.25)) {
                    var spellTarget = players.stream().filter(p -> distanceToSqr(p) <= PYRE_RANGE * PYRE_RANGE
                                    && hasLineOfSight(p))
                            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                    if (spellTarget != null && QiManager.consumeQi(this, PYRE_COST)) {
                        track(spellTarget);
                        entityData.set(IMPACT, spellTarget.position().toVector3f());
                        start(Move.PYRE, PYRE_TICKS);
                        pyreCooldown = 120;
                        playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.1F, .85F);
                        break;
                    }
                }
                track(target);
                if (distanceToSqr(target) <= 12.25 && sweepCooldown == 0 && hasLineOfSight(target)) {
                    sweepCooldown = 60;
                    start(Move.SWEEP, 18);
                    playSound(SoundEvents.CHAIN_HIT, 1, .7F);
                } else if (distanceToSqr(target) > 4) getNavigation().moveTo(target, 1.1);
                else getNavigation().stop();
            }
            case SWEEP -> {
                face(aim);
                if (remaining == 0) {
                    var forward = aim.multiply(1,0,1).normalize();
                    for (ServerPlayer p : players) {
                        Vec3 delta = p.position().subtract(position()).multiply(1,0,1);
                        if (distanceToSqr(p) <= 12.25 && delta.normalize().dot(forward) >= Math.cos(Math.toRadians(50))
                                && hasLineOfSight(p)) hit(p, Strike.SWEEP);
                    }
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, .7F);
                    start(Move.RECOVER, 20);
                }
            }
            case PYRE -> {
                face(aim);
                if (remaining == 0) {
                    Vec3 center = impact();
                    for (ServerPlayer p : players) {
                        Vec3 offset = p.position().subtract(center);
                        if (offset.horizontalDistanceSqr() <= PYRE_RADIUS * PYRE_RADIUS && Math.abs(offset.y) <= 2
                                && hasLineOfSight(p)) hit(p, Strike.PYRE);
                    }
                    erupt(center);
                    start(Move.ERUPT, ERUPT_TICKS);
                }
            }
            case ERUPT -> {
                if (remaining == 0) {
                    start(Move.RECOVER, 24 - ERUPT_TICKS);
                }
            }
            case HOOK -> {
                if (!(getTarget() instanceof ServerPlayer victim) || !players.contains(victim)
                        || distanceToSqr(victim) > 196 || !hasLineOfSight(victim)) {
                    start(Move.RECOVER, 20);
                    break;
                }
                track(victim);
                if (remaining == 0) {
                    pillar = QiManager.getQi(this) >= PILLAR_COST ? ChainPost.summon(this, victim) : null;
                    if (pillar == null || !QiManager.consumeQi(this, PILLAR_COST)) {
                        start(Move.RECOVER, 20);
                        break;
                    }
                    ringDamage = 0;
                    lastVictim = victim.getUUID();
                    start(Move.WINCH, WINCH_TICKS);
                    playSound(SoundEvents.CHAIN_PLACE, 1, 1.25F);
                }
            }
            case WINCH, REEL -> {
                var victim = players.stream().filter(p -> p.getUUID().equals(lastVictim)).findFirst().orElse(null);
                if (victim == null || pillar == null || !pillar.isAlive() || victim.getId() != pillar.targetId()
                        || victim.distanceToSqr(pillar) > 256) {
                    start(Move.RECOVER, 30);
                    break;
                }
                track(victim);
                if (moveType() == Move.WINCH) {
                    if (remaining > 0) break;
                    start(Move.REEL, 30);
                    playSound(SoundEvents.CHAIN_FALL, 1, .65F);
                }
                var result = pillar.reel(victim);
                if (result == ChainPost.Result.HIT) {
                    pillar.playSound(SoundEvents.ANVIL_LAND, .7F, .65F);
                    hit(victim, Strike.COLLISION);
                }
                if (result != ChainPost.Result.MOVING || remaining == 0) start(Move.RECOVER, 36);
            }
            case SLASH, KNEEL, RECOVER -> {
                if (remaining == 0) start(Move.SEEK, 0);
            }
        }
    }

    private void slash(ServerPlayer victim) {
        track(victim);
        start(Move.SLASH, SLASH_RECOVERY);
        slashCooldown = SLASH_COOLDOWN;
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .9F, 1.35F);
        Vec3 cut = getBoundingBox().getCenter().lerp(victim.getBoundingBox().getCenter(), .65);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SWEEP_ATTACK, cut.x, cut.y, cut.z, 1, 0, 0, 0, 0);
        hit(victim, Strike.SLASH);
    }

    private void erupt(Vec3 center) {
        if (!(level() instanceof ServerLevel server)) return;
        server.playSound(null, BlockPos.containing(center), SoundEvents.FIRECHARGE_USE,
                getSoundSource(), 1.3F, .6F);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            server.sendParticles(ParticleTypes.FLAME, center.x + Math.cos(a) * 1.8, center.y + .2,
                    center.z + Math.sin(a) * 1.8, 7, .16, .42, .16, .06);
        }
    }

    private boolean hit(ServerPlayer player, Strike strike) {
        DamageSource source = strike.magic ? damageSources().indirectMagic(this, this) : damageSources().mobAttack(this);
        // Let shields, active bowl guards and other cancellations resolve before applying on-hit effects.
        if (!SkillManager.hurtWithExplicitQi(player, source, strike.damage) || !player.isAlive()) return false;
        if (strike.sealsBowl) ChainLinks.seal(player);
        SkillManager.applyCombatQiDrain(player, strike.drain);
        return true;
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean accepted = super.hurt(source, amount);
        if (accepted && isAlive() && exposed()) {
            ringDamage += Math.max(0, before - getHealth());
            if (ringDamage >= 8) breakRing();
        }
        return accepted;
    }

    void breakRing() {
        if (!isAlive() || !exposed()) return;
        start(Move.KNEEL, 50);
        playSound(SoundEvents.CHAIN_BREAK, 1.2F, .7F);
        SkillManager.applyCombatQiDrain(this, 30);
    }
}
