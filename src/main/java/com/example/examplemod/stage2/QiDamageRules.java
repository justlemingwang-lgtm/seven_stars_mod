package com.example.examplemod.stage2;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.disorder.FourfoldArmor;
import com.example.examplemod.stage3.ArmorDisableManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

public final class QiDamageRules {
    public static final String SLOT = "sevenstars_defense";

    private QiDamageRules() {}

    public static ItemStack equipped(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inv -> inv.findCurio(SLOT, 0))
                .map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    public static boolean wears(Player player, Item item) {
        return equipped(player).is(item);
    }

    public static boolean blocksRegularQiDrain(Player player) {
        if (ArmorDisableManager.isArmorDisabled(player)) return false;
        ItemStack stack = equipped(player);
        if(stack.is(com.example.examplemod.disorder.DisorderCombat.ARMOR.get()))
            return !SkillDisableManager.isSkillDisabled(player,FourfoldArmor.ID)
                    && !FourfoldArmor.active(player,FourfoldArmor.Form.BELL);
        if (stack.is(com.example.examplemod.balance.Road.LEVEL.get())) return com.example.examplemod.balance.Balance.canGuard(player);
        if (stack.is(ModItems.GOAT_HORN_ARMOR.get()))
            return !SkillDisableManager.isSkillDisabled(player, SkillIds.GOAT_HORN);
        if (stack.is(ModItems.TRIANGLE_ARMOR.get()))
            return !SkillDisableManager.isSkillDisabled(player, SkillIds.TRIANGLE);
        return stack.is(ModItems.POTTERY_BOWL.get()) && !SkillDisableManager.isSkillDisabled(player, SkillIds.FULL_BOWL);
    }
}
