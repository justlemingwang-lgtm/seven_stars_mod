package com.example.examplemod.client;

import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.skill.SkillEntryHelper;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SkillSeries;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.EarlyArt;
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

    public static boolean luminous(String entry) {
        return SkillRegistry.LIGHT_WAVE.equals(entry) && ClientSkillData.isUnlocked("radiant_wave");
    }
    public static String resolved(String entry) {
        var art = EarlyArt.find(entry, selectedRank);
        if (art != null) return art.id();
        return luminous(entry) ? com.example.examplemod.light.SunArt.at(selectedRank).id() : entry;
    }
    public static SkillSeries currentSeries() {
        if (selectedSlot >= 0 && luminous(SevenStarScrollHelper.getSkill(findClientScroll(), selectedSlot)))
            return SkillSeries.RADIANCE;
        if (selectedSlot >= 0 && EarlyArt.find(SevenStarScrollHelper.getSkill(findClientScroll(), selectedSlot), SkillRank.MEDIUM) != null)
            return SkillSeries.UTILITY;
        return selectedSlot < 0 ? SkillSeries.BASIC : SkillEntryHelper.parseSeriesEntry(
                SevenStarScrollHelper.getSkill(findClientScroll(), selectedSlot)).orElse(SkillSeries.BASIC);
    }

    public static boolean rankTakesPriority(SkillSeries series, SkillRank rank, boolean combo) {
        return series == SkillSeries.UTILITY || series == SkillSeries.HOUND_CLAW
                || series == SkillSeries.EARTHQUAKE
                || series == SkillSeries.PEGASUS || series == SkillSeries.ICE_DIPPER || series == SkillSeries.RADIANCE || series == SkillSeries.AZURE_DRAGON || series == SkillSeries.RED_DRAGON || series == SkillSeries.IRON_CHAIN
                || series == SkillSeries.BALANCE && (combo || rank == SkillRank.ULTIMATE);
    }

    public static SkillRank cycleRank() {
        SkillSeries series = currentSeries();
        if (series == SkillSeries.IRON_CHAIN || series == SkillSeries.BALANCE) {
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
        if (series == SkillSeries.IRON_CHAIN || series == SkillSeries.BALANCE) return selectedRank == SkillRank.ULTIMATE ? selectedRank : SkillRank.NORMAL;
        return selectedRank;
    }

    public static Component displayName(String entry) {
        var art = EarlyArt.find(entry, selectedRank);
        if (art != null) return art.displayName();
        if (luminous(entry)) return com.example.examplemod.light.SunArt.at(selectedRank).displayName();
        return SkillEntryHelper.parseSeriesEntry(entry)
                .flatMap(series -> SkillRegistry.getBySeriesRank(series, rankFor(series)))
                .map(Skill::displayName).orElseGet(() -> SkillEntryHelper.displayName(entry));
    }

    static java.util.Optional<Skill> skill(String entry) {
        return SkillEntryHelper.parseSeriesEntry(entry)
                .flatMap(series -> SkillRegistry.getBySeriesRank(series, rankFor(series)))
                .or(() -> SkillRegistry.get(resolved(entry)));
    }

    public static ItemStack findClientScroll() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return ItemStack.EMPTY;
        }
        return SevenStarScrollHelper.active(minecraft.player);
    }
}
