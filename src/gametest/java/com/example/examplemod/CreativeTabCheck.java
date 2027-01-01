package com.example.examplemod;

import com.example.examplemod.registry.ModCreativeTabs;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class CreativeTabCheck {
    @GameTest(template = "spellcheck")
    public static void creativeCatalog(GameTestHelper test) {
        // Internal spell icon, retired tools and the structure-only lamp are deliberately hidden.
        var hidden = Set.of("iron_chain", "witchfire_icon", "ice_dipper_gauge", "qi_hunter_collar", "sanctuary_lamp");
        var missing = new HashSet<String>();
        for (var id : ForgeRegistries.ITEMS.getKeys()) {
            if (id.getNamespace().equals(ExampleMod.MODID) && !hidden.contains(id.getPath())) missing.add(id.getPath());
        }

        var order = new ArrayList<String>();
        var potions = new HashSet<String>();
        ModCreativeTabs.populate((stack, visibility) -> {
            var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (id.getNamespace().equals(ExampleMod.MODID)) {
                test.assertTrue(missing.remove(id.getPath()), "Duplicate or hidden item " + id);
                order.add(id.getPath());
            } else {
                var potion = ForgeRegistries.POTIONS.getKey(PotionUtils.getPotion(stack));
                test.assertTrue(potion.getNamespace().equals(ExampleMod.MODID) && potions.add(id + "/" + potion),
                        "Unexpected or duplicate potion " + stack);
            }
        });
        test.assertTrue(missing.isEmpty(), "Missing items " + missing);
        test.assertTrue(potions.size() == 21, "Expected seven potions in three forms");
        test.assertTrue(order.get(0).equals("seven_stars_codex") && order.get(1).equals("seven_star_scroll"),
                "Core items should be first");
        for (String suffix : new String[]{"_rose_window", "_spawn_egg"}) {
            var matches = order.stream().filter(id -> id.endsWith(suffix)).toList();
            test.assertTrue(order.indexOf(matches.get(0)) + matches.size() - 1 == order.indexOf(matches.get(matches.size() - 1)),
                    "Split group " + suffix);
        }
        test.succeed();
    }
}
