package com.example.examplemod.skill;

import com.example.examplemod.Config;
import com.example.examplemod.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;

public class SevenStarScrollHelper {
    public static final String SLOT = "sevenstars_scroll";

    public enum Source {
        MAIN_HAND, OFF_HAND, EQUIPPED;

        public ItemStack get(Player player) {
            return switch (this) {
                case MAIN_HAND -> player.getMainHandItem();
                case OFF_HAND -> player.getOffhandItem();
                case EQUIPPED -> CuriosApi.getCuriosInventory(player).resolve()
                        .flatMap(inv -> inv.findCurio(SLOT, 0))
                        .map(SlotResult::stack).orElse(ItemStack.EMPTY);
            };
        }
    }

    // The HUD and server must resolve the same scroll, even when several copies exist.
    public static ItemStack active(Player player) {
        ItemStack equipped = Source.EQUIPPED.get(player);
        if (getSlotCount(equipped) > 0) return equipped;
        if (getSlotCount(player.getMainHandItem()) > 0) return player.getMainHandItem();
        if (getSlotCount(player.getOffhandItem()) > 0) return player.getOffhandItem();
        for (ItemStack stack : player.getInventory().items) {
            if (getSlotCount(stack) > 0) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static final String SKILLS_TAG = "SevenStarSkills";

    public static final String EXTENDED = "SevenStarsExtraSlot";

    public static int extensions(ItemStack stack) {
        // The original boolean is stored as an NBT byte with value 0 or 1.
        return stack.hasTag() ? Math.max(0, Math.min(2, stack.getTag().getInt(EXTENDED))) : 0;
    }

    public static boolean extended(ItemStack stack) {
        return extensions(stack) > 0;
    }

    public static int getSlotCount(ItemStack stack) {
        return stack.is(ModItems.SEVEN_STAR_SCROLL.get()) ? Config.sevenStarScrollBaseSlots + extensions(stack) : 0;
    }

    public static List<String> getSkills(ItemStack stack) {
        int slots = getSlotCount(stack);
        List<String> skills = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        ListTag list = tag == null ? new ListTag() : tag.getList(SKILLS_TAG, Tag.TAG_STRING);
        for (int i = 0; i < slots; i++) {
            skills.add(i < list.size() ? list.getString(i) : "");
        }
        return skills;
    }

    public static String getSkill(ItemStack stack, int slot) {
        List<String> skills = getSkills(stack);
        return slot >= 0 && slot < skills.size() ? skills.get(slot) : "";
    }

    public static void setSkill(ItemStack stack, int slot, String skillId) {
        List<String> skills = getSkills(stack);
        if (slot < 0 || slot >= skills.size()) {
            return;
        }
        skills.set(slot, skillId == null ? "" : skillId);
        saveSkills(stack, skills);
    }

    public static boolean containsSkill(ItemStack stack, String skillId) {
        return getSkills(stack).contains(skillId);
    }

    private static void saveSkills(ItemStack stack, List<String> skills) {
        ListTag list = new ListTag();
        for (String skillId : skills) {
            list.add(StringTag.valueOf(skillId));
        }
        stack.getOrCreateTag().put(SKILLS_TAG, list);
    }
}
