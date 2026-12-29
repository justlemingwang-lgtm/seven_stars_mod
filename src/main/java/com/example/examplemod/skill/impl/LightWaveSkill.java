package com.example.examplemod.skill.impl;

import com.example.examplemod.Config;
import com.example.examplemod.entity.LightWaveProjectileEntity;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SpellScrollRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class LightWaveSkill implements Skill {
    @Override
    public String id() {
        return "light_wave";
    }

    @Override
    public Component displayName() {
        return Component.translatable("skill.sevenstars.light_wave");
    }

    @Override
    public Component description() {
        return Component.translatable("skill.sevenstars.light_wave.desc");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(ModItems.LIGHT_WAVE_SCROLL.get());
    }

    @Override
    public int qiCost() {
        return Config.lightWaveQiCost;
    }

    @Override
    public int cooldownTicks() {
        return Config.lightWaveCooldownTicks;
    }

    @Override
    public List<ItemStack> unlockCost() {
        return List.of(SpellScrollRecipes.get(id()).output().copy());
    }

    @Override
    public boolean cast(ServerPlayer player) {
        LightWaveProjectileEntity.castBeam(player, (float) Config.lightWaveDamage, Config.lightWaveRange, Config.lightWaveDrainQi);
        return true;
    }
}
