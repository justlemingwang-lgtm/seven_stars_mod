package com.example.examplemod.skill;

import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Resolve movement and contact from the same foot position, including low ceilings and slabs. */
public final class PegasusDash {
    private PegasusDash() {}

    public static LivingEntity move(LivingEntity rider, Vec3 aim, double range, boolean attack) {
        ServerLevel level = (ServerLevel) rider.level();
        if (rider.isPassenger() || rider.isSleeping()) return null;
        Vec3 start = rider.position();
        Vec3 direction = aim.normalize();
        if (rider.onGround() && direction.y < 0 && direction.horizontalDistanceSqr() > 0.01) {
            direction = direction.multiply(1, 0, 1).normalize();
        }
        AABB body = rider.getBoundingBox();
        Vec3 path = direction.scale(range);
        int steps = (int) Math.ceil(range * 8);
        Vec3 end = start;
        LivingEntity hit = null;
        List<LivingEntity> candidates = attack ? level.getEntitiesOfClass(LivingEntity.class,
                body.expandTowards(path).inflate(0.25), e -> e != rider && e.isAlive() && !e.isSpectator()
                        && e.isPickable() && !rider.isAlliedTo(e) && rider.hasLineOfSight(e)) : List.of();
        for (int i = 1; i <= steps; i++) {
            Vec3 offset = path.scale((double) i / steps);
            AABB next = body.move(offset);
            if (next.minY < level.getMinBuildHeight() || next.maxY > level.getMaxBuildHeight()
                    || !level.getWorldBorder().isWithinBounds(next)
                    || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(start.add(offset)))
                    || !level.noCollision(rider, next)) break;
            AABB contact = next.inflate(0.15, 0, 0.15);
            hit = candidates.stream().filter(e -> e.getBoundingBox().intersects(contact))
                    .min(Comparator.comparingDouble(rider::distanceToSqr)).orElse(null);
            if (hit != null) break;
            end = start.add(offset);
        }
        if (end.distanceToSqr(start) > 0.0001) {
            if (rider instanceof ServerPlayer player) {
                player.connection.teleport(end.x, end.y, end.z, player.getYRot(), player.getXRot());
            } else {
                rider.teleportTo(end.x, end.y, end.z);
            }
            rider.setDeltaMovement(Vec3.ZERO);
            rider.hurtMarked = true;
            rider.fallDistance = 0;
        }
        Vec3 trail = end.subtract(start);
        SkillEffectEntity.dash(rider, start, trail.lengthSqr() > 0.01 ? trail : direction.scale(0.2));
        level.playSound(null, rider.blockPosition(), SoundEvents.HORSE_GALLOP, rider.getSoundSource(), 0.9F, 1.4F);
        return hit;
    }
}
