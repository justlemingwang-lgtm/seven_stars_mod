package com.example.examplemod.skill.impl;

import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SkillSeries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record AzureDragonSkill(SkillRank rank) implements Skill {
    @Override public SkillSeries series() { return SkillSeries.AZURE_DRAGON; }
    @Override public int tier() { return 3; }

    @Override
    public String id() {
        return switch (rank) {
            case NORMAL -> SkillRegistry.AZURE_CLEAVE;
            case MEDIUM -> "azure_tail";
            case ULTIMATE -> "azure_eightfold";
        };
    }

    @Override public Component displayName() { return Component.translatable("skill.sevenstars." + id()); }
    @Override public Component description() { return Component.translatable("skill.sevenstars." + id() + ".desc"); }

    @Override
    public ItemStack icon() {
        return new ItemStack(switch (rank) {
            case NORMAL -> ModItems.AZURE_DRAGON_SCALE.get();
            case MEDIUM -> ModItems.AZURE_DRAGON_EYE.get();
            case ULTIMATE -> ModItems.LOST_STAR_MAGIC_TOKEN.get();
        });
    }

    @Override public List<ItemStack> unlockCost() { return List.of(new ItemStack(ModItems.LOST_STAR_MAGIC_TOKEN.get())); }

    @Override
    public int qiCost() { return cost(rank); }

    public static int cost(SkillRank rank) {
        return switch (rank) {
            case NORMAL -> 22;
            case MEDIUM -> 58;
            case ULTIMATE -> 90;
        };
    }

    @Override
    public int cooldownTicks() {
        return switch (rank) {
            case NORMAL -> 16;
            case MEDIUM -> 200;
            case ULTIMATE -> 500;
        };
    }

    @Override public boolean canCast(ServerPlayer player) {
        return player.isAlive() && !player.isPassenger() && !player.isSleeping() && !player.isSpectator();
    }

    @Override public boolean cast(ServerPlayer player) {
        return AzureEchoEntity.cast(player, rank);
    }
}
