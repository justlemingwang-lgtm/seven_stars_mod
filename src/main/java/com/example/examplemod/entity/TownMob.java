package com.example.examplemod.entity;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEntities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ordinary residents of the ruins. Neither shares the wraith's lamp immunity. */
public abstract class TownMob extends Monster {
    protected TownMob(EntityType<? extends TownMob> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75, 160));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 7));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public static final class Beetle extends TownMob {
        public Beetle(EntityType<? extends Beetle> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder attributes() {
            return createMonsterAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.ARMOR, 3)
                    .add(Attributes.FOLLOW_RANGE, 11).add(Attributes.MOVEMENT_SPEED, 0.29)
                    .add(Attributes.ATTACK_DAMAGE, 3);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.32F));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        }
    }

    public static final class Keeper extends TownMob implements RangedAttackMob {
        public Keeper(EntityType<? extends Keeper> type, Level level) {
            super(type, level);
        }

        public static AttributeSupplier.Builder attributes() {
            return createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ARMOR, 2)
                    .add(Attributes.FOLLOW_RANGE, 14).add(Attributes.MOVEMENT_SPEED, 0.21);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 48, 11));
        }

        @Override
        public void performRangedAttack(LivingEntity target, float power) {
            if (level().isClientSide || !hasLineOfSight(target) || distanceToSqr(target) > 121) return;
            TriangleShardProjectileEntity shard = ModEntities.TRIANGLE_SHARD_PROJECTILE.get().create(level());
            if (shard == null || !QiManager.consumeQi(this, 6)) return;
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 0.72F);
            shard.setOwner(this);
            shard.setPos(getEyePosition().add(0, -0.14, 0));
            shard.setSkillValues(3, 13, 5);
            Vec3 aim = target.getBoundingBox().getCenter().subtract(shard.position());
            shard.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.12, aim.z, 1.15F, 2);
            level().addFreshEntity(shard);
        }
    }
}
