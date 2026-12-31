package com.example.examplemod.ember;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Navigation shared by the nest's patrols and the dragon. Attacks own their own timing. */
final class NestMovement {
    private final Mob mob;
    private int nextPatrol, nextPath;
    private boolean returning;
    private Vec3 destination;

    NestMovement(Mob mob) {
        this.mob = mob;
        nextPatrol = 3 + mob.getRandom().nextInt(10);
    }

    // Older nests could generate basalt pillars through their initial garrison. Relocate only
    // intersecting residents inside a real nest, once, without changing blocks in saved worlds.
    boolean freeBuriedGuard(ServerLevel level) {
        var box = mob.getBoundingBox();
        if (!mob.isPersistenceRequired() || !BlockPos.betweenClosedStream(box.deflate(1e-5)).anyMatch(p -> {
            var state = level.getBlockState(p);
            return state.is(Blocks.BASALT) || state.is(Blocks.BONE_BLOCK);
        })) return false;
        var structure = ResourceKey.create(Registries.STRUCTURE, EmberNest.SITE_ID);
        if (!level.structureManager().getStructureWithPieceAt(mob.blockPosition(), structure).isValid()) return false;
        for (var pos : BlockPos.withinManhattan(mob.blockPosition(), 10, 1, 10)) {
            if (!level.hasChunkAt(pos)) continue;
            var floor = pos.below();
            var state = level.getBlockState(floor);
            if (!state.isFaceSturdy(level, floor, Direction.UP) || state.is(Blocks.MAGMA_BLOCK)
                    || state.getBlock() instanceof NestTrap) continue;
            var feet = Vec3.atBottomCenterOf(pos);
            var body = box.move(feet.subtract(mob.position()));
            if (!level.noCollision(mob, body) || level.containsAnyLiquid(body)
                    || !level.getEntitiesOfClass(LivingEntity.class, body, other -> other != mob).isEmpty()) continue;
            mob.moveTo(feet.x, feet.y, feet.z, mob.getYRot(), mob.getXRot());
            stop();
            return true;
        }
        return false;
    }

    void stop() {
        mob.getNavigation().stop();
        destination = null;
        nextPath = 0;
    }

    void target(LivingEntity next) {
        if (mob.getTarget() == next) return;
        stop();
        mob.setTarget(next);
        mob.setAggressive(next != null);
        nextPatrol = 0;
    }

    // Finish returning well inside the leash before taking aggro again.
    boolean returnToPost(BlockPos post, int radius) {
        double distance = post.distToCenterSqr(mob.position());
        if (!returning && distance > radius * radius) {
            returning = true;
            target(null);
            stop();
        }
        if (!returning) return false;
        if (distance < 6 * 6) {
            returning = false;
            stop();
            return false;
        }
        approach(Vec3.atBottomCenterOf(post), 1.14);
        return true;
    }

    void approach(Vec3 point, double speed) {
        if (mob.tickCount < nextPath && destination != null && destination.distanceToSqr(point) < 9) return;
        destination = point;
        nextPath = mob.tickCount + 7;
        mob.getNavigation().moveTo(point.x, point.y, point.z, speed);
    }

    void patrol(BlockPos home, int radius) {
        target(null);
        if (mob.tickCount < nextPatrol || !mob.getNavigation().isDone()) return;
        Vec3 origin = Vec3.atBottomCenterOf(home);
        double angle = mob.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 6; ++i) {
            angle += 2.4;
            double r = radius * (.54 + .46 * mob.getRandom().nextDouble());
            Vec3 point = origin.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
            if (point.distanceToSqr(mob.position()) >= 9 && walkTo(point, .87)) {
                nextPatrol = mob.tickCount + 32 + mob.getRandom().nextInt(23);
                return;
            }
        }
        nextPatrol = mob.tickCount + 10 + mob.getRandom().nextInt(10);
    }

    // Move to one side of the firing line while recharging. Try the other side if blocked.
    void flank(LivingEntity target, BlockPos home, boolean ranged) {
        if (mob.tickCount < nextPath || !mob.getNavigation().isDone()) return;
        nextPath = mob.tickCount + 14;
        Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (away.lengthSqr() < .01) away = new Vec3(1, 0, 0);
        int side = mob.getRandom().nextBoolean() ? 1 : -1;
        for (int i = 0; i < 2; ++i, side = -side) {
            Vec3 point = target.position().add(away.scale(ranged ? 7 : 1.65))
                    .add(away.z * side * (ranged ? 4 : 1.8), 0, -away.x * side * (ranged ? 4 : 1.8));
            if (home.distToCenterSqr(point) < 16 * 16 && walkTo(point, ranged ? 1.06 : .94)) return;
        }
    }

    private boolean walkTo(Vec3 point, double speed) {
        var level = mob.level();
        var at = BlockPos.containing(point);
        if (!level.hasChunkAt(at)) return false;
        for (int dy = 1; dy >= -2; --dy) {
            var feet = at.offset(0, dy, 0);
            var floor = feet.below();
            var state = level.getBlockState(floor);
            if (!state.isFaceSturdy(level, floor, Direction.UP) || state.is(Blocks.MAGMA_BLOCK)
                    || state.getBlock() instanceof NestTrap || !level.getFluidState(feet).isEmpty()) continue;
            Vec3 goal = Vec3.atBottomCenterOf(feet);
            if (!level.noCollision(mob, mob.getBoundingBox().move(goal.subtract(mob.position())))) continue;
            var path = mob.getNavigation().createPath(feet, 1);
            if (path == null || path.getNodeCount() < 2) return false;
            destination = goal;
            return mob.getNavigation().moveTo(path, speed);
        }
        return false;
    }
}
