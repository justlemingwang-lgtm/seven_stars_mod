package com.example.examplemod.client;

import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.skill.SkillEntryHelper;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SkillSeries;
import com.example.examplemod.skill.Skill;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ClientSelectedSkillData {
    private static int selectedSlot = -1;
    private static SkillRank selectedRank = SkillRank.NORMAL;

    public static int getSelectedSlot() {
        return selectedSlot;
    }

    public static void setSelectedSlot(int slot) {
        selectedSlot = slot;
    }

    public static SkillRank getSelectedRank() {
        return selectedRank;
    }

    public static SkillRank cycleRank() {
        if (selectedSlot >= 0 && SkillEntryHelper.parseSeriesEntry(
                SevenStarScrollHelper.getSkill(findClientScroll(), selectedSlot)).orElse(null) == SkillSeries.IRON_CHAIN) {
            selectedRank = selectedRank == SkillRank.ULTIMATE ? SkillRank.NORMAL : SkillRank.ULTIMATE;
            return selectedRank;
        }
        selectedRank = switch (selectedRank) {
            case NORMAL -> SkillRank.MEDIUM;
            case MEDIUM -> SkillRank.ULTIMATE;
            case ULTIMATE -> SkillRank.NORMAL;
        };
        return selectedRank;
    }

    public static Component getRankDisplayName() {
        return switch (selectedRank) {
            case NORMAL -> Component.translatable("rank.sevenstars.normal");
            case MEDIUM -> Component.translatable("rank.sevenstars.medium");
            case ULTIMATE -> Component.translatable("rank.sevenstars.ultimate");
        };
    }

    public static Component getDisplayName() {
        if (selectedSlot < 0) {
            return Component.translatable("hud.sevenstars.current_spell_none");
        }
        ItemStack scroll = findClientScroll();
        if (scroll.isEmpty()) {
            return Component.translatable("hud.sevenstars.current_spell_none");
        }
        String skillId = SevenStarScrollHelper.getSkill(scroll, selectedSlot);
        if (skillId.isBlank()) {
            return Component.translatable("hud.sevenstars.current_spell_empty");
        }
        return displayName(skillId);
    }

    public static SkillRank rankFor(SkillSeries series) {
        if (series == SkillSeries.IRON_CHAIN) return selectedRank == SkillRank.ULTIMATE ? selectedRank : SkillRank.NORMAL;
        return series == SkillSeries.AZURE_DRAGON ? selectedRank : SkillRank.NORMAL;
    }

    public static Component displayName(String entry) {
        return SkillEntryHelper.parseSeriesEntry(entry)
                .filter(series -> series == SkillSeries.AZURE_DRAGON || series == SkillSeries.IRON_CHAIN)
                .flatMap(series -> SkillRegistry.getBySeriesRank(series, rankFor(series)))
                .map(Skill::displayName).orElseGet(() -> SkillEntryHelper.displayName(entry));
    }

    public static ItemStack findClientScroll() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack main = minecraft.player.getMainHandItem();
        if (SevenStarScrollHelper.getSlotCount(main) > 0) {
            return main;
        }
        ItemStack offhand = minecraft.player.getOffhandItem();
        if (SevenStarScrollHelper.getSlotCount(offhand) > 0) {
            return offhand;
        }
        for (ItemStack stack : minecraft.player.getInventory().items) {
            if (SevenStarScrollHelper.getSlotCount(stack) > 0) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
