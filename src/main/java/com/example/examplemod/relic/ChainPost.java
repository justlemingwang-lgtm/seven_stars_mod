package com.example.examplemod.relic;

import com.example.examplemod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.MoverType;
import net.minecraftforge.network.NetworkHooks;

/** A temporary moving obstacle driven by its caster's combat clock. No blocks are placed. */
public final class ChainPost extends Entity {
    public enum Result { MOVING, HIT, MISS }
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(ChainPost.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(ChainPost.class, EntityDataSerializers.LONG);
    private ChainWarden owner;
    private Vec3 course;

    public ChainPost(EntityType<? extends ChainPost> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData() {
        entityData.define(TARGET, -1);
        entityData.define(START, 0L);
    }

    public int targetId() { return entityData.get(TARGET); }
    public int age() { return (int) (level().getGameTime() - entityData.get(START)); }

    static ChainPost summon(ChainWarden caster, ServerPlayer target) {
        Level level = caster.level();
        ChainPost post = ModEntities.CHAIN_POST.get().create(level);
        if (post == null) return null;
        Vec3 toward = caster.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (toward.lengthSqr() < .01) toward = new Vec3(1, 0, 0);
        // Try either side of the caster first, then shorter offsets in tight spaces.
        for (int distance : new int[]{6, 4, 3}) {
            for (int degrees : new int[]{25, -25, 0, 65, -65, 110, -110, 180}) {
                Vec3 point = target.position().add(toward.yRot((float)Math.toRadians(degrees)).scale(distance));
                post.setPos(point);
                if (!level.hasChunkAt(post.blockPosition()) || !level.getWorldBorder().isWithinBounds(post.getBoundingBox())
                        || !level.noCollision(post) || post.getBoundingBox().intersects(caster.getBoundingBox())
                        || !post.clearLine(target)) continue;
                post.owner = caster;
                post.entityData.set(TARGET, target.getId());
                post.entityData.set(START, level.getGameTime());
                return level.addFreshEntity(post) ? post : null;
            }
        }
        return null;
    }

    private boolean clearLine(ServerPlayer target) {
        return level().clip(new ClipContext(getBoundingBox().getCenter(), target.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    Result reel(ServerPlayer target) {
        if (!clearLine(target)) return Result.MISS;
        if (getBoundingBox().intersects(target.getBoundingBox())) return Result.HIT;
        // Lock the charge direction once. Pull along the chain but preserve lateral movement for dodging.
        Vec3 delta = target.position().subtract(position());
        boolean launch = course == null;
        if (launch) course = delta.normalize();
        if (course.dot(delta) <= 0) return Result.MISS;
        Vec3 step = course.scale(Math.min(.58, delta.length()));
        Vec3 before = position();
        move(MoverType.SELF, step);
        if (getBoundingBox().intersects(target.getBoundingBox()) && clearLine(target)) return Result.HIT;
        if (position().subtract(before).distanceToSqr(step) > 1.0e-5) return Result.MISS;
        // One impulse leaves subsequent client input free to sidestep the charging post.
        if (launch && !target.isPassenger()) {
            Vec3 pull = position().subtract(target.position()).multiply(1, 0, 1).normalize();
            Vec3 velocity = target.getDeltaMovement();
            double impulse = Math.min(.52, .42 - velocity.dot(pull));
            if (impulse > 0) {
                target.setDeltaMovement(velocity.add(pull.scale(impulse)));
                target.hurtMarked = true;
            }
        }
        return Result.MOVING;
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && (owner == null || !owner.isAlive() || owner.level() != level()
                || owner.pillar() != this || age() > 80)) discard();
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
