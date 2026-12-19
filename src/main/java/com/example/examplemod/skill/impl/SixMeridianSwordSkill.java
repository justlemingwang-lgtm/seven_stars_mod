package com.example.examplemod.skill.impl;

import com.example.examplemod.Config;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SpellScrollRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SixMeridianSwordSkill implements Skill {
    @Override
    public String id() {
        return "six_meridian_sword";
    }

    @Override
    public Component displayName() {
        return Component.translatable("skill.sevenstars.six_meridian_sword");
    }

    @Override
    public Component description() {
        return Component.translatable("skill.sevenstars.six_meridian_sword.desc");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(ModItems.SIX_MERIDIAN_SWORD_SCROLL.get());
    }

    @Override
    public int qiCost() {
        return Config.sixMeridianSwordQiCost;
    }

    @Override
    public int cooldownTicks() {
        return Math.min(Config.sixMeridianSwordCooldownTicks, 13);
    }

    @Override
    public List<ItemStack> unlockCost() {
        return List.of(SpellScrollRecipes.get(id()).output().copy());
    }

    @Override
    public boolean cast(ServerPlayer player) {
        SkillEffectEntity.swords(player);
        return true;
    }
}
