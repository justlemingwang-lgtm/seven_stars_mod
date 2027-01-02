package com.example.examplemod.entity;

import com.example.examplemod.Config;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class IceDipperProjectileEntity extends ThrowableItemProjectile {
    private float damage = 3.0F;
    private double maxRange = 14.0D;
    private int drainQi = 8;
    private int slowTicks = 40;
    private double startX;
    private double startY;
    private double startZ;

    public IceDipperProjectileEntity(EntityType<? extends IceDipperProjectileEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void setSkillValues(float damage, double maxRange, int drainQi, int slowTicks) {
        this.damage = damage;
        this.maxRange = maxRange;
        this.drainQi = drainQi;
        this.slowTicks = slowTicks;
        this.startX = getX();
        this.startY = getY();
        this.startZ = getZ();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ICE_DIPPER_SHOT_SCROLL.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide() && result.getEntity() instanceof LivingEntity target && result.getEntity() != getOwner()) {
            if (getOwner() instanceof ServerPlayer caster) {
                if (!SkillManager.applySkillDamage(caster, target, damage)) { discard(); return; }
                SkillManager.applySkillQiDrain(caster, target, drainQi);
            } else {
                if (!target.hurt(SkillManager.magicFrom(this), damage)) { discard(); return; }
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 0,false,false,true));
            applyQiExhaustion(target);
            discard();
        }
    }

    private void applyQiExhaustion(LivingEntity target) {
        MobEffectInstance existing = target.getEffect(ModEffects.QI_EXHAUSTION.get());
        if (existing == null || existing.getDuration() < Config.qiExhaustionFromIceTicks) {
            target.addEffect(new MobEffectInstance(ModEffects.QI_EXHAUSTION.get(), Config.qiExhaustionFromIceTicks, 0,false,false,true));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (!level().isClientSide) extinguish(position(), result.getLocation());
        if (!level().isClientSide && !isRemoved() && getOwner() instanceof LivingEntity caster) {
            SkillEffectEntity.spawn(caster, SkillEffectEntity.Art.SHATTER, result.getLocation(), 0.85);
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_BREAK,
                    caster.getSoundSource(), 0.65F, 1.55F);
        }
        super.onHit(result);
        if (!level().isClientSide() && result.getType() != HitResult.Type.MISS) {
            discard();
        }
    }

    @Override
    public void tick() {
        try (var attack = com.example.examplemod.relic.TrialAttack.resume(this)) {
            tickCast();
        }
    }

    private void extinguish(Vec3 from, Vec3 to) {
        int samples = Math.max(1, (int) Math.ceil(from.distanceTo(to) * 5));
        for (int i = 0; i <= samples; i++) {
            BlockPos pos = BlockPos.containing(from.lerp(to, i / (double) samples));
            if (level().getBlockState(pos).is(BlockTags.FIRE)
                    && (!(getOwner() instanceof ServerPlayer player) || level().mayInteract(player, pos))) {
                level().removeBlock(pos, false);
                SkillEffectEntity.at(level(), SkillEffectEntity.Art.SHATTER, pos.getCenter(), .48, 0);
                level().playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,
                        net.minecraft.sounds.SoundSource.BLOCKS, .5F, 1.4F);
            }
        }
    }

    private void tickCast() {
        if (!level().isClientSide) {
            double remaining = maxRange - Math.sqrt(distanceToSqr(startX, startY, startZ));
            if (remaining <= 0.001 || tickCount >= 100) {
                discard();
                return;
            }
            if (getDeltaMovement().length() > remaining) setDeltaMovement(getDeltaMovement().normalize().scale(remaining));
        }
        Vec3 before = position();
        super.tick();
        if (!level().isClientSide && !isRemoved()) extinguish(before, position());
        if (!level().isClientSide() && distanceToSqr(startX, startY, startZ) > maxRange * maxRange) {
            discard();
        }
    }
}
