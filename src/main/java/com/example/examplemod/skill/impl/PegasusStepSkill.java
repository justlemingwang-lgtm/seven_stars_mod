package com.example.examplemod.skill.impl;

import com.example.examplemod.Config;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.AdvancedSkillStateManager;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.PegasusDash;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SkillSeries;
import com.example.examplemod.skill.SpellScrollRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class PegasusStepSkill implements Skill {
    @Override
    public String id() {
        return SkillRegistry.PEGASUS_STEP;
    }

    @Override
    public Component displayName() {
        return Component.translatable("skill.sevenstars.pegasus_step");
    }

    @Override
    public Component description() {
        return Component.translatable("skill.sevenstars.pegasus_step.desc");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(ModItems.PEGASUS_STEP_SCROLL.get());
    }

    @Override
    public int tier() {
        return 1;
    }

    @Override
    public SkillSeries series() {
        return SkillSeries.PEGASUS;
    }

    @Override
    public SkillRank rank() {
        return SkillRank.NORMAL;
    }

    @Override
    public int qiCost() {
        return Config.pegasusStepQiCost;
    }

    @Override
    public int cooldownTicks() {
        return Math.min(Config.pegasusStepCooldownTicks, 13);
    }

    @Override
    public List<ItemStack> unlockCost() {
        return List.of(SpellScrollRecipes.get(id()).output().copy());
    }

    @Override
    public boolean canCast(ServerPlayer player) {
        return !player.isPassenger() && !player.isSleeping();
    }

    @Override
    public boolean cast(ServerPlayer player) {
        LivingEntity target = PegasusDash.move(player, player.getLookAngle(), Config.pegasusStepDistance, true);
        AdvancedSkillStateManager.addFallProtection(player, Config.pegasusStepFallProtectionTicks);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Config.pegasusStepSpeedBuffTicks, 0,false,false,true));

        if (target != null && SkillManager.applySkillDamage(player, target, (float) Config.pegasusStepDamage)) {
            AdvancedSkillStateManager.protectAfterDash(player);
            SkillManager.applySkillQiDrain(player, target, Config.pegasusStepDrainQi);
            QiManager.addQi(player, Config.pegasusStepHitRecoverQi);
        }
        return true;
    }
}
