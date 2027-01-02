package com.example.examplemod.entity;

import com.example.examplemod.Config;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class FrostMobProjectileEntity extends ThrowableItemProjectile {
    private float damage = 3.0F;
    private double maxRange = 8.0D;
    private int drainQi = 6;
    private int slowTicks = 30;
    private double startX;
    private double startY;
    private double startZ;

    public FrostMobProjectileEntity(EntityType<? extends FrostMobProjectileEntity> type, Level level) {
        super(type, level);
    }

    public void setValues(float damage, double maxRange, int drainQi, int slowTicks) {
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
        return ModItems.FROST_POWDER.get();
    }

    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity other) {
        if (getOwner() instanceof GoatHunterButcherEntity butcher) {
            if (butcher.hasActiveRaid() && other instanceof net.minecraft.world.entity.raid.Raider ally
                    && ally.getCurrentRaid() == butcher.getCurrentRaid()) return false;
            if (butcher.getPersistentData().getBoolean("SevenStarsHunt")
                    && other.getPersistentData().getBoolean("SevenStarsHunt")) return false;
        }
        return super.canHitEntity(other);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide() && result.getEntity() instanceof LivingEntity target && result.getEntity() != getOwner()) {
            if (!SkillManager.hurtWithExplicitQi(target, SkillManager.magicFrom(this), damage)) { discard(); return; }
            SkillManager.applyCombatQiDrain(target, drainQi);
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
        super.onHit(result);
        SkillEffectEntity.at(level(), SkillEffectEntity.Art.SHATTER, result.getLocation(), .8, 0);
        if (!level().isClientSide() && result.getType() == HitResult.Type.BLOCK) {
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && distanceToSqr(startX, startY, startZ) > maxRange * maxRange) {
            discard();
        }
    }
}
