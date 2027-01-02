package com.example.examplemod.codex;

import java.util.List;

/** Ordered reading list shared by the progress packet and the client. IDs are stable across saves. */
public final class CodexIndex {
    private CodexIndex() {}

    public enum Kind { TOPIC, CRAFT, WRITE, SKILL }
    public record Entry(Kind kind, String id) {}
    public record Chapter(int stage, String id, String icon, List<Entry> entries) {
        public String unlockKey() {
            // Legacy stage 3 contains the arena, fight and arts of the Azure Dragon alone.
            return stage == 3 ? CodexProgress.AZURE_DRAGON : id;
        }
    }

    private static Entry topic(String id) { return new Entry(Kind.TOPIC, id); }
    private static Entry craft(String id) { return new Entry(Kind.CRAFT, id); }
    private static Entry write(String id) { return new Entry(Kind.WRITE, id); }
    private static Entry skill(String id) { return new Entry(Kind.SKILL, id); }

    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter(0, "stage0.introduction", "seven_stars_codex", List.of(
                    topic("route"), topic("route_end"),
                    topic("manual"), craft("seven_stars_codex"))),
            new Chapter(0, "stage0.qi", "qi_crystal_shard", List.of(
                    topic("ore"), topic("echo_ore"), topic("arcane_zombie"), topic("collapse"),
                    craft("qi_crystal_block_from_shards"), craft("qi_crystal_shards_from_block"),
                    craft("qi_crystal_bricks"), craft("qi_crystal_lamp"))),
            new Chapter(0, "stage0.spellcasting", "seven_star_scroll", List.of(
                    topic("scrolls"), craft("writing_table"),
                    topic("copy"), topic("controls"), topic("wandering_mage"), craft("extend_scroll"), topic("mage_set"))),
            new Chapter(0, "stage0.basic_spells", "light_wave_scroll", List.of(
                    skill("light_wave"), write("light_wave"),
                    skill("seven_star"), skill("star_orbit"), skill("star_nova"), write("seven_star"),
                    skill("six_meridian_sword"), skill("sword_cross"), skill("sword_rain"), write("six_meridian_sword"),
                    skill("golden_finger"), skill("gold_ridge"), skill("gold_crown"), write("golden_finger"))),
            new Chapter(0, "stage0.supplies", "qi_crystal_candy", List.of(
                    topic("food"), topic("arcane_power"), craft("qi_crystal_candy"),
                    craft("star_mane_apple"), craft("frost_crystal_cake_slice"),
                    craft("hound_jerky_from_beef"), craft("hound_jerky_from_porkchop"))),
            new Chapter(1, "stage1.journey", "spell_fragment", List.of(
                    topic("tier1"), topic("tier2"))),
            new Chapter(1, "stage1.pegasus", "star_rein_bell", List.of(
                    topic("stable"), skill("pegasus_step"), skill("pegasus_leap"), skill("pegasus_starfall"),
                    write("pegasus_step"), topic("horse_kit"), topic("mount"),
                    craft("star_hoof_fragments_from_complete_star_hoof"), craft("star_rein_bell"),
                    craft("star_hoof_spear"), craft("star_hoof_charm_block"))),
            new Chapter(1, "stage1.ice_dipper", "ice_dipper_gauge", List.of(
                    topic("observatory"), skill("ice_dipper_shot"), skill("ice_dipper_chain"), skill("frozen_dipper_seal"),
                    write("ice_dipper_shot"), topic("ice_kit"),
                    craft("frost_powder_from_frost_marrow_crystal"), craft("ice_dipper_gauge"),
                    craft("frost_marrow_wand"), craft("frost_marrow_candle"))),
            new Chapter(1, "stage1.hound_claw", "cracked_claw_dagger", List.of(
                    topic("kennel"), skill("hound_claw"), skill("hound_combo_claw"), skill("hound_pack_rend"),
                    write("hound_claw"), topic("hound_kit"),
                    craft("cracked_claw_bone_from_hound_fang"), craft("qi_hunter_collar"),
                    craft("cracked_claw_dagger"), craft("claw_trophy_rack"))),
            new Chapter(2, "stage2.overview", "goat_horn_armor", List.of(
                    topic("curios"), topic("counter"))),
            new Chapter(2, "stage2.goat_temple", "goat_horn_altar", List.of(
                    topic("temple"), topic("altar"), topic("hunts"))),
            new Chapter(2, "stage2.goat_horn", "complete_goat_horn", List.of(
                    topic("horn_cost"), craft("goat_horn_armor"),
                    skill("goat_horn"), skill("horn_bash"), skill("horn_rampart"), write("goat_horn"),
                    craft("goat_horn_pedestal"))),
            new Chapter(2, "stage2.triangle_town", "soul_calming_lamp", List.of(
                    topic("town"), topic("wraith"), topic("heart"),
                    craft("soul_calming_lamp"), craft("triangle_support"), topic("support"))),
            new Chapter(2, "stage2.triangle", "triangle_armor", List.of(
                    topic("vault"), craft("triangle_armor"),
                    skill("seven_scattered_strikes"), skill("shard_fan"), skill("shard_storm"), write("seven_scattered_strikes"),
                    craft("cracked_triangle_stone_bricks"), craft("triangle_core_pillar"))),
            new Chapter(2, "stage2.chop", "bloody_cleaver", List.of(
                    topic("butcher"), topic("echo"),
                    skill("chop"), skill("chop_double"), skill("iron_shear"), write("chop"))),
            new Chapter(3, "stage3.azure_dragon", "azure_dragon_scale", List.of(
                    topic("sky"), craft("azure_dragon_eye"), topic("seals"))),
            new Chapter(3, "stage3.battle", "azure_soul_container", List.of(
                    topic("dragon_one"), topic("dragon_two"),
                    topic("dragon_three"))),
            new Chapter(3, "stage3.arts", "azure_dragon_scroll", List.of(
                    topic("learn_dragon"), write("azure_cleave"),
                    skill("azure_cleave"), skill("azure_tail"),
                    topic("breath"), skill("azure_eightfold"), topic("boss_chest"), topic("rematch"))),
            new Chapter(4, "stage4.kiln", "suspicious_clay", List.of(
                    topic("dig"), topic("clay"),
                    topic("kiln_loot"))),
            new Chapter(4, "stage4.furnace", "magic_kiln", List.of(
                    topic("build_kiln"), craft("magic_kiln"),
                    craft("azure_flame"), topic("fire"))),
            new Chapter(4, "stage4.farm", "growth_engine", List.of(
                    topic("farming"), topic("scarecrow"), craft("magic_soil"), craft("growth_engine"), craft("rapid_growth_engine"))),
            new Chapter(4, "stage4.bowl", "pottery_bowl", List.of(
                    craft("pottery_bowl"), skill("full_bowl"),
                    topic("gold"))),
            new Chapter(4, "stage4.warship", "ship_hatch", List.of(
                    topic("ship"), topic("trial"),
                    topic("waves"), topic("reward"))),
            new Chapter(4, "stage4.chain", "iron_chain", List.of(
                    topic("chain_use"), skill("chain_whip"),
                    skill("chain_bond"), topic("boss_link"),
                    topic("targets"))),
            new Chapter(4, "stage4.warden", "duel_bell", List.of(
                    topic("warden"), topic("winch"), topic("pyre"))),
            new Chapter(4, "stage4.forge", "reinforced_scale", List.of(
                    topic("azure_forge"), craft("reinforced_scale"), craft("copy_azure_template"),
                    craft("azure_scale_helmet"), craft("azure_scale_chestplate"), craft("azure_scale_leggings"), craft("azure_scale_boots"))),
            new Chapter(4, "stage4.steel", "magic_steel", List.of(
                    topic("steel"), topic("golem"), craft("magic_steel_block"), craft("steel_from_block"),
                    craft("magic_steel_nugget"), craft("steel_from_nuggets"), craft("spell_pumpkin"), craft("magic_rail"),
                    craft("magic_steel_helmet"), craft("magic_steel_chestplate"), craft("magic_steel_leggings"),
                    craft("magic_steel_boots"), craft("magic_steel_sword"), topic("magic_shield"), craft("magic_shield"), topic("boss_impacts"),
                    craft("magic_steel_pickaxe"),
                    craft("magic_steel_axe"), craft("magic_steel_shovel"), craft("magic_steel_hoe"))),
            new Chapter(4, "stage4.flight", "qi_jetpack", List.of(
                    topic("liquefy"), craft("qi_coil"), craft("qi_condenser"), craft("fluid_tank"),
                    topic("jetpack"), craft("qi_jetpack"))),
            new Chapter(4, "stage4.guilds", "binding_chain", List.of(
                    topic("binding"), craft("binding_chain"), topic("guilds"))),
            // Sanctuary begin
            new Chapter(5, "stage5.dragon", "red_scale", List.of(
                    topic("blazing_nest"), topic("nest_traps"), topic("red_boss"), topic("fetter"),
                    craft("dragon_clasp"), craft("dragon_fetter"), craft("red_cleaver"),
                    craft("blazing_stone"), topic("disorder"),
                    skill("red_bite"),skill("red_rush"),skill("red_crash"))),
            new Chapter(5, "stage5.sun", "corona_core", List.of(
                    topic("sun_hall"), topic("sun_trial"), skill("radiant_wave"),
                    skill("holy_sun"), skill("star_beam"), craft("clear_oil"),
                    craft("solar_blank"), craft("sun_lens"), craft("solar_visor"),
                    craft("solar_nugget"), craft("solar_from_nuggets"), craft("solar_block"), craft("solar_from_block"),
                    craft("magma_boat"), craft("magma_chest_boat"), craft("guard_spear"),
                    craft("sun_spear"), craft("dawn_sword"), craft("morning_bow"),
                    craft("vesper_shield"), craft("copy_corona_trim"))),
            new Chapter(5, "stage5.garden", "holy_sapling", List.of(
                    topic("sun_garden"), topic("sun_kiln"), topic("sun_arms"),
                    craft("dawnstone"), craft("holy_nether_bricks"), craft("holy_nether_brick"),
                    craft("holy_slab"), craft("holy_stairs"), craft("holy_door"),
                    craft("holy_trapdoor"), craft("holy_pressure_plate"), craft("holy_button"),
                    craft("holy_fence"), craft("holy_fence_gate"), craft("holy_nether_brick_slab"),
                    craft("cut_holy_nether_brick_slab"), craft("holy_nether_brick_stairs"), craft("cut_holy_nether_brick_stairs"),
                    craft("holy_nether_brick_wall"), craft("cut_holy_nether_brick_wall"), craft("dawnstone_slab"),
                    craft("cut_dawnstone_slab"), craft("dawnstone_stairs"), craft("cut_dawnstone_stairs"),
                    craft("dawnstone_wall"), craft("cut_dawnstone_wall"), craft("cut_dawnstone_bricks"),
                    craft("cut_dawnstone_pillar"), craft("cut_chiseled_holy_nether_bricks"), craft("holy_wood"),
                    craft("stripped_holy_wood"), craft("planks_from_holy_log"), craft("planks_from_stripped_holy_log"),
                    craft("planks_from_holy_wood"), craft("planks_from_stripped_holy_wood"), craft("holy_sign"),
                    craft("holy_hanging_sign"))),
            new Chapter(5, "stage5.glass", "yellow_rose_window", List.of(
                    craft("white_rose_window"), craft("orange_rose_window"), craft("magenta_rose_window"),
                    craft("light_blue_rose_window"), craft("yellow_rose_window"), craft("lime_rose_window"),
                    craft("pink_rose_window"), craft("gray_rose_window"), craft("light_gray_rose_window"),
                    craft("cyan_rose_window"), craft("purple_rose_window"), craft("blue_rose_window"),
                    craft("brown_rose_window"), craft("green_rose_window"), craft("red_rose_window"),
                    craft("black_rose_window"))),
            // Sanctuary end
            new Chapter(5, "stage5.road", "balance_seal", List.of(
                    topic("nether_route"), topic("foundry"), topic("sluice"), topic("depot"), topic("arbiter"))),
            new Chapter(5, "stage5.arts", "level_guard", List.of(
                    write("balance"), skill("balance"), craft("water_copper"), craft("copy_level_core"),
                    craft("recover_level_core"), craft("level_guard"), skill("level_guard"), skill("balance_fist"))),
            new Chapter(5, "stage5.tools", "moving_stamp", List.of(
                    craft("cloud_shuttle"), topic("shuttle"), craft("moving_stamp"), topic("moving"), topic("moving_more"),
                    craft("pixiu"), topic("pixiu"), craft("river_gourd"), topic("gourd"), craft("diverter"), topic("valve"))),
            new Chapter(5, "stage5.smith", "ferry_boots", List.of(
                    craft("winch_plan"), craft("winch_crossbow"), topic("hook"), craft("ferry_plan"),
                    craft("ferry_boots"), topic("ferry"), craft("copy_balance_trim"), topic("trim"))),
            new Chapter(6, "stage6.fire", "blazing_stone", List.of(topic("fire_route"),topic("fire_barrage"),
                    skill("witchfire"),topic("witchfire_use"))),
            new Chapter(6, "stage6.foundry", "fourfold_armor", List.of(topic("armor_trial"),topic("armor_moves"),
                    topic("armor_storm"),topic("armor_forms"))),
            new Chapter(6, "stage6.port", "resonance_anvil", List.of(topic("broken_rail"),topic("press"),topic("cargo"),
                    topic("survey_office"),craft("earthquake_scroll"),skill("earthquake"),skill("fault_uplift"),skill("earthshaker"))),
            new Chapter(6, "stage6.grove", "disorder_sapling", List.of(topic("grove"),craft("planks_from_disorder_log"),
                    craft("planks_from_stripped_disorder_log"),topic("wetland"),craft("planks_from_driftwood_log"),
                    craft("planks_from_stripped_driftwood_log"),topic("wardrobe"),topic("debris"),
                    craft("disorder_debris_smelting"),craft("disorder_debris_blasting"))),
            new Chapter(6, "stage6.mithril", "mithril_ingot", List.of(topic("mithril"),
                    craft("raw_mithril_smelting"),craft("raw_mithril_blasting"),craft("mithril_ore_smelting"),
                    craft("mithril_ore_blasting"),craft("deepslate_mithril_ore_smelting"),craft("deepslate_mithril_ore_blasting"),
                    craft("raw_mithril_block_packing"),craft("raw_mithril_block_unpacking"),craft("mithril_ingot_packing"),
                    craft("mithril_ingot_unpacking"),craft("mithril_block_packing"),craft("mithril_block_unpacking"))),
            new Chapter(6, "stage6.equipment", "mithril_chestplate", List.of(topic("mithril_gear"),
                    craft("mithril_sword"),craft("mithril_pickaxe"),craft("mithril_axe"),craft("mithril_shovel"),
                    craft("mithril_hoe"),craft("mithril_helmet"),craft("mithril_chestplate"),craft("mithril_leggings"),craft("mithril_boots"))),
            new Chapter(6, "stage6.market", "resistance_core", List.of(topic("upside_market"),craft("extend_scroll_2"),
                    topic("archmage"),craft("archmage_helmet"),craft("archmage_chestplate"),craft("archmage_leggings"),craft("archmage_boots"))),
            new Chapter(0, "stage0.tools", "qi_helmet", List.of(topic("test"))),
            new Chapter(0, "stage0.collection", "star_rune_tiles", List.of(
                    topic("decor"), topic("technical")))
    );
}
