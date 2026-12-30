package com.example.examplemod.entity;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class GoatHornSpikeProjectileEntity extends ThrowableItemProjectile {
    // Six projectiles share a short-lived budget for this volley only.
    public static final class Volley {
        private final java.util.Map<Integer, Integer> spent = new java.util.HashMap<>();

        void drain(ServerPlayer caster, LivingEntity target, int amount) {
            int paid = spent.getOrDefault(target.getId(), 0);
            int drain = Math.min(amount, 48 - paid);
            if (drain > 0 && SkillManager.applySkillQiDrain(caster, target, drain))
                spent.put(target.getId(), paid + drain);
        }
    }

    private Volley volley = new Volley();
    public void setVolley(Volley volley) { this.volley = volley; }

    private float damage = com.example.examplemod.stage2.Stage2Constants.GOAT_HORN_SPIKE_DAMAGE;
    private double maxRange = 18.0D;
    private int drainQi = com.example.examplemod.stage2.Stage2Constants.GOAT_HORN_SPIKE_DRAIN_QI;
    private double startX;
    private double startY;
    private double startZ;

    public GoatHornSpikeProjectileEntity(EntityType<? extends GoatHornSpikeProjectileEntity> type, Level level) {
        super(type, level);
        ItemStack displayStack = new ItemStack(ModItems.COMPLETE_GOAT_HORN.get());
        displayStack.getOrCreateTag().putInt("CustomModelData", 1);
        setItem(displayStack);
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
        return ModItems.COMPLETE_GOAT_HORN.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide() && result.getEntity() instanceof LivingEntity target && target != getOwner()) {
            if (getOwner() instanceof ServerPlayer caster) {
                if (SkillManager.applySkillDamage(caster, target, damage))
                    volley.drain(caster, target, drainQi);
            } else {
                target.hurt(damageSources().magic(), damage);
            }
            spawnHitParticles();
            discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide() && result.getType() == HitResult.Type.BLOCK) {
            spawnHitParticles();
            discard();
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
        if (!level().isClientSide() && distanceToSqr(startX, startY, startZ) > maxRange * maxRange) {
            discard();
        }
    }

    private void spawnHitParticles() {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.WAX_OFF, getX(), getY(), getZ(), 8, 0.15D, 0.15D, 0.15D, 0.02D);
            serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 3, 0.08D, 0.08D, 0.08D, 0.01D);
        }
    }
}
