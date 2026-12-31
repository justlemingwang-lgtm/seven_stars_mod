package com.example.examplemod.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.*;

/** The normal zombie AI, daylight and equipment rules, with one magical melee hit. */
public final class ArcaneZombie extends Zombie {
    public ArcaneZombie(EntityType<? extends Zombie> type, Level world) {
        super(type, world);
    }

    public static boolean canSpawn(EntityType<ArcaneZombie> type, ServerLevelAccessor world,
                                   MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, world, reason, pos, random)) return false;
        // Leave biomes without ordinary zombies (e.g. mushroom fields) undisturbed.
        return reason != MobSpawnType.NATURAL || world.getBiome(pos).value().getMobSettings()
                .getMobs(MobCategory.MONSTER).unwrap().stream().anyMatch(spawn -> spawn.type == EntityType.ZOMBIE);
    }

    @Override public boolean doHurtTarget(Entity target) {
        if (!(level() instanceof ServerLevel)) return false;
        float damage = (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (target instanceof LivingEntity living)
            damage += EnchantmentHelper.getDamageBonus(getMainHandItem(), living.getMobType());
        if (!target.hurt(damageSources().indirectMagic(this, this), damage)) return false;
        doEnchantDamageEffects(this, target);
        setLastHurtMob(target);
        int fire = EnchantmentHelper.getFireAspect(this);
        if (fire > 0) target.setSecondsOnFire(4 * fire);
        SkillEffectEntity.beam(this, SkillEffectEntity.Art.HEX, getEyePosition(), target.getBoundingBox().getCenter());
        return true;
    }
}
