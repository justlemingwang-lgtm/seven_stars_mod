package com.example.examplemod.entity;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.HitResult;

public class GoldenFingerProjectileEntity extends ThrowableItemProjectile {
    private float damage = 10.0F;
    private double maxRange = 16.0D;
    private int drainQi = 40;
    private double startX;
    private double startY;
    private double startZ;

    public GoldenFingerProjectileEntity(EntityType<? extends GoldenFingerProjectileEntity> type, Level level) {
        super(type, level);
    }

    public void setSkillValues(float damage, double maxRange, int drainQi) {
        this.damage = damage;
        this.maxRange = maxRange;
        this.drainQi = drainQi;
        this.startX = getX();
        this.startY = getY();
        this.startZ = getZ();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SPELL_FRAGMENT.get();
    }

    private static final double RADIUS = 1.5;

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide || result.getType() == HitResult.Type.MISS) return;
        if (getOwner() instanceof LivingEntity source) {
            Vec3 point = result.getLocation();
            if (result instanceof BlockHitResult block) {
                point = point.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.02));
            } else if (result instanceof EntityHitResult entity) {
                point = new Vec3(point.x, entity.getEntity().getY() + 0.1, point.z);
            }
            BlockHitResult floor = SkillEffectEntity.blockHit(source, point, point.add(0, -6, 0));
            erupt(source, floor.getType() == HitResult.Type.BLOCK ? floor.getLocation() : point);
        }
        discard();
    }

    private void erupt(LivingEntity source, Vec3 base) {
        SkillEffectEntity.spawn(source, SkillEffectEntity.Art.GOLD, base, RADIUS);
        level().playSound(null, base.x, base.y, base.z, SoundEvents.AMETHYST_BLOCK_BREAK,
                source.getSoundSource(), 1.1F, 0.65F);
        AABB area = new AABB(base, base.add(0, 2.6, 0)).inflate(RADIUS, 0.05, RADIUS);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area,
                t -> t != source && t.isAlive() && !t.isSpectator())) {
            if (target.position().subtract(base).horizontalDistanceSqr() > RADIUS * RADIUS) continue;
            if (SkillEffectEntity.blockHit(source, base.add(0, 0.12, 0), target.getBoundingBox().getCenter())
                    .getType() == HitResult.Type.BLOCK) continue;
            if (source instanceof ServerPlayer caster) {
                if (SkillManager.applySkillDamage(caster, target, damage))
                    SkillManager.applySkillQiDrain(caster, target, drainQi);
            } else {
                target.hurt(SkillManager.magicFrom(this), damage);
            }
        }
    }

    @Override
    public void tick() {
        try (var attack = com.example.examplemod.relic.TrialAttack.resume(this)) {
            tickCast();
        }
    }

    private void tickCast() {
        super.tick();
        if (!level().isClientSide && !isRemoved() && (tickCount > 100 || distanceToSqr(startX, startY, startZ) >= maxRange * maxRange)) {
            if (getOwner() instanceof LivingEntity source) {
                BlockHitResult floor = SkillEffectEntity.blockHit(source, position(), position().add(0, -6, 0));
                if (floor.getType() == HitResult.Type.BLOCK) erupt(source, floor.getLocation());
            }
            discard();
        }
    }
}
