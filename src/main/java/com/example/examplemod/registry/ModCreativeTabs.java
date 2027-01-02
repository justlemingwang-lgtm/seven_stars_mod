package com.example.examplemod.registry;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.light.Radiance;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ExampleMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAGIC_TAB = TABS.register("magic_tab", () -> CreativeModeTab.builder()
            .icon(() -> ModItems.SEVEN_STAR_SCROLL.get().getDefaultInstance())
            .title(Component.translatable("creativetab.sevenstars.magic_tab"))
            .displayItems((parameters, output) -> populate(output))
            .build());

    // Keep the first five rows for things players carry, independent of registration order.
    public static void populate(CreativeModeTab.Output output) {
        add(output, """
                seven_stars_codex seven_star_scroll writing_table scroll_page_1 scroll_page_2 spell_fragment light_wave_scroll seven_star_skill_scroll six_meridian_sword_scroll golden_finger_scroll
                pegasus_step_scroll ice_dipper_shot_scroll hound_claw_scroll goat_horn_scroll triangle_scroll chop_scroll azure_dragon_scroll balance_scroll lost_star_magic_token
                goat_horn_armor triangle_armor pottery_bowl level_guard fourfold_armor qi_jetpack ferry_boots wraith_heart star_rein_bell azure_dragon_eye
                star_hoof_spear frost_marrow_wand cracked_claw_dagger bloody_cleaver guard_spear sun_spear dawn_sword morning_bow vesper_shield
                magic_steel_sword magic_shield magic_steel_pickaxe magic_steel_axe magic_steel_shovel magic_steel_hoe winch_crossbow binding_chain cloud_shuttle river_gourd creative_river_gourd
                """);
        add(output, """
                mithril_sword mithril_pickaxe mithril_axe mithril_shovel mithril_hoe
                mithril_helmet mithril_chestplate mithril_leggings mithril_boots
                magic_steel_helmet magic_steel_chestplate magic_steel_leggings magic_steel_boots
                azure_scale_helmet azure_scale_chestplate azure_scale_leggings azure_scale_boots
                mage_helmet mage_chestplate mage_leggings mage_boots
                resistance_core archmage_helmet archmage_chestplate archmage_leggings archmage_boots
                solar_visor triangle_support moving_stamp pixiu magma_boat magma_chest_boat magic_rail
                magic_kiln qi_condenser fluid_tank liquid_qi_bucket growth_engine rapid_growth_engine magic_soil spell_pumpkin magic_scarecrow
                qi_crystal_candy star_mane_apple frost_crystal_cake_slice hound_jerky mana_fruit
                """);
        acceptPotionSet(output, ModPotions.ARCANE_POWER.get());
        acceptPotionSet(output, ModPotions.STRONG_ARCANE_POWER.get());
        acceptPotionSet(output, ModPotions.QI_SURGE.get());
        acceptPotionSet(output, ModPotions.STRONG_QI_SURGE.get());
        acceptPotionSet(output, ModPotions.LONG_QI_SURGE.get());
        acceptPotionSet(output, ModPotions.QI_EXHAUSTION.get());
        acceptPotionSet(output, ModPotions.LONG_QI_EXHAUSTION.get());

        // Ingredients follow the order in which their areas are explored.
        add(output, """
                qi_crystal_shard pegasus_mane star_hoof_fragment complete_star_hoof
                frost_shell_fragment frost_powder frost_marrow_crystal black_mane cracked_claw_bone hound_fang
                ancient_goat_page triangle_stone_circle_page hunter_page ancient_cloth star_rune_shard
                complete_goat_horn goat_horn_core goat_horn_spike_scroll_fragment shieldbreaker_bone dull_blade_fragment
                triangle_fragment triangle_core soul_lamp_wick
                azure_dragon_scale reinforced_scale azure_flame magic_clay magic_pottery_sherd bowl_core
                magic_steel_nugget magic_steel magic_steel_block qi_coil
                mithril_ore deepslate_mithril_ore raw_mithril raw_mithril_block mithril_nugget mithril_ingot mithril_block
                disorder_debris disorder_scrap disorder_log stripped_disorder_log disorder_planks disorder_leaves disorder_sapling
                resonance_anvil seismic_rubbing seismic_core geological_surveyor earthquake_scroll
                driftwood_log stripped_driftwood_log driftwood_planks driftwood_leaves driftwood_sapling
                water_copper level_core balance_seal winch_plan ferry_plan
                holy_nether_brick dawn_shard clear_oil solar_blank solar_nugget solar_ingot solar_block sun_lens corona_core
                azure_upgrade_smithing_template balance_armor_trim_smithing_template corona_armor_trim_smithing_template
                """);

        // Keep whole building palettes together, including their cut blocks and windows.
        add(output, """
                qi_crystal_ore deepslate_qi_crystal_ore echo_ore qi_crystal_block qi_crystal_bricks qi_crystal_lamp
                star_hoof_charm_block frost_marrow_candle claw_trophy_rack chopping_stump cleaver_rack
                star_cursed_bricks cracked_star_cursed_bricks star_rune_tiles goat_horn_altar goat_horn_pedestal
                triangle_stone_bricks cracked_triangle_stone_bricks triangle_rune_tiles qi_sapping_triangle_tile triangle_core_pillar soul_calming_lamp
                suspicious_clay sealed_hull sealed_rib sealed_lamp ship_hatch ship_seal mooring_post trial_altar duel_bell
                woven_cloud stranded_buoy mooring copper_winch diverter inlaid_weight balance_sentry
                holy_netherrack holy_nether_bricks chiseled_holy_nether_bricks holy_nether_brick_stairs holy_nether_brick_slab holy_nether_brick_wall
                dawnstone dawnstone_bricks dawnstone_pillar dawnstone_stairs dawnstone_slab dawnstone_wall holy_lamp
                budding_prism small_prism_bud medium_prism_bud large_prism_bud prism_cluster glow_bloom lantern_fruit
                holy_sapling holy_leaves holy_log stripped_holy_log holy_wood stripped_holy_wood holy_planks holy_stairs holy_slab
                holy_fence holy_fence_gate holy_door holy_trapdoor holy_button holy_pressure_plate holy_sign holy_hanging_sign
                """);
        Radiance.WINDOWS.values().forEach(window -> output.accept(window.get()));

        add(output, """
                red_scale red_fang red_reverse_scale blazing_stone dragon_clasp dragon_fetter red_cleaver charred_netherrack ash_soul_sand
                dragon_altar flame_maw hammer_trap ember_grate ember_valve field_wardrobe reverse_hopper
                old_headstone reverse_rain_fish_bucket lantern_killifish_bucket sky_whale_spawn_egg reverse_rain_fish_spawn_egg lantern_killifish_spawn_egg hanging_ape_spawn_egg
                fourfold_armor_spawn_egg flame_incarnate_spawn_egg
                ghost_spawn_egg ancient_ghost_spawn_egg burning_ghost_spawn_egg grave_robber_spawn_egg handwalker_spawn_egg hanging_mage_spawn_egg
                wandering_mage_spawn_egg spell_golem_spawn_egg star_mane_pegasus_spawn_egg frost_shell_silverfish_spawn_egg black_mane_hound_spawn_egg
                red_dragon_spawn_egg dragon_sentinel_spawn_egg plated_sentry_spawn_egg red_whelp_spawn_egg flame_magus_spawn_egg flame_novice_spawn_egg
                arcane_zombie_spawn_egg cultist_echo_spawn_egg ancient_cultist_spawn_egg altar_cultist_spawn_egg goat_hunter_butcher_spawn_egg
                hunt_warlock_spawn_egg spell_apprentice_spawn_egg demon_cultist_spawn_egg cult_illusionist_spawn_egg church_hound_spawn_egg
                rune_beetle_spawn_egg lamp_keeper_spawn_egg tormented_wraith_spawn_egg azure_dragon_spawn_egg chain_warden_spawn_egg arbiter_spawn_egg
                lost_sorcerer_spawn_egg light_guard_spawn_egg phaethon_spawn_egg
                """);
        // Structure generators, encounter controls and testing equipment go last.
        add(output, """
                abandoned_stable frozen_observatory abandoned_kennel azure_seal_chain azure_soul_container azure_butcher_spawn_rune
                creative_seven_stars_tome absorber consumer qi_helmet cooldown_chestplate
                """);
    }

    private static void add(CreativeModeTab.Output output, String paths) {
        for (String path : paths.strip().split("\\s+")) {
            var id = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, path);
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item == null || item == Items.AIR) throw new IllegalStateException("Missing creative item " + id);
            output.accept(item);
        }
    }

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }

    public static void acceptPotionSet(CreativeModeTab.Output output, Potion potion) {
        output.accept(potionStack(Items.POTION, potion));
        output.accept(potionStack(Items.SPLASH_POTION, potion));
        output.accept(potionStack(Items.LINGERING_POTION, potion));
    }

    public static ItemStack potionStack(Item item, Potion potion) {
        return PotionUtils.setPotion(new ItemStack(item), potion);
    }
}
