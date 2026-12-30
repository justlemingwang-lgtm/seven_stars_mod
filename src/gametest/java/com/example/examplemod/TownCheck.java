package com.example.examplemod;

import com.example.examplemod.entity.TormentedWraithEntity;
import com.example.examplemod.entity.TownMob;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.worldgen.structure.TriangleStoneTownPassagePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class TownCheck {
    @GameTest(template = "spellcheck")
    public static void planksAndLoot(GameTestHelper test) {
        var level = test.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "TownCheck"));
        var grid = new TransientCraftingContainer(player.inventoryMenu, 3, 3);
        grid.setItem(1, new ItemStack(Items.BOOK));
        grid.setItem(3, new ItemStack(ModItems.QI_CRYSTAL_SHARD.get()));
        grid.setItem(4, new ItemStack(Items.CRAFTING_TABLE));
        grid.setItem(5, grid.getItem(3).copy());
        grid.setItem(6, new ItemStack(Items.CRIMSON_PLANKS));
        grid.setItem(7, new ItemStack(Items.BAMBOO_PLANKS));
        grid.setItem(8, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sevenstars","holy_planks"))));
        var recipes = level.getRecipeManager();
        test.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING,grid,level)
                .filter(r -> r.getId().toString().equals("sevenstars:writing_table")).isPresent(), "Mixed planks");
        grid.setItem(7,new ItemStack(Items.OAK_LOG));
        test.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING,grid,level).isEmpty(), "Logs are not planks");
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        var loot = level.getServer().getLootData();
        String[] caches = {"corridor_chest","residential_ruin","brewing_room","maintenance_workshop","guard_station",
                "prison","research_room","library","archive_annex","forge_chamber","map_room","collapsed_cistern",
                "meditation_cells","ossuary","ritual_classroom","wraith_barracks","lamp_shrine_dead_end",
                "observation_gallery","sealed_materials","treasure_materials","treasure_triangle","treasure_supplies",
                "treasure_rare","core_vault","sealed_archive"};
        for (String name : caches) {
            var items = loot.getLootTable(ResourceLocation.fromNamespaceAndPath("sevenstars",
                    "chests/triangle_stone_town/" + name)).getRandomItems(params);
            test.assertTrue(items.size() >= 4, "Missing rewards in " + name);
            if (name.equals("library")) test.assertTrue(items.stream().anyMatch(s -> s.is(Items.ENCHANTED_BOOK)), "Library book");
            if (name.equals("core_vault")) test.assertTrue(items.stream().anyMatch(s ->
                    s.is(ModItems.TRIANGLE_SCROLL.get()) || s.is(ModItems.TRIANGLE_CORE.get())), "Vault proof");
        }
        test.succeed();
    }

    @GameTest(template = "triangle_stone_town/town_square")
    public static void square(GameTestHelper test) {
        var level = test.getLevel();
        var area = new AABB(test.absolutePos(new BlockPos(15,2,15))).inflate(15);
        test.assertTrue(level.getEntitiesOfClass(TormentedWraithEntity.class,area).size()==3,"Initial wraiths");
        test.assertTrue(level.getEntitiesOfClass(TownMob.Beetle.class,area).size()==2,"Beetles");
        test.assertTrue(level.getEntitiesOfClass(TownMob.Keeper.class,area).size()==1,"Keeper");
        test.succeed();
    }

    @GameTest(template = "triangle_stone_town/entrance")
    public static void entrance(GameTestHelper test) {
        var level = test.getLevel();
        var base = test.absolutePos(new BlockPos(6,1,6));
        for (int drop : new int[]{5,8,53}) {
            var box = BoundingBox.fromCorners(base,base.offset(14,drop+4,14));
            var stairs = new TriangleStoneTownPassagePiece(box, TriangleStoneTownPassagePiece.Mode.ENTRANCE_SPIRAL,1);
            stairs.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                    box,new ChunkPos(base),base);
            int y = drop+1;
            boolean south = true;
            while (y>1) {
                int x = south ? 3 : 10;
                for (int k=0;k<7;k++) {
                    int z = south ? 10-k : 4+k;
                    var step = level.getBlockState(base.offset(x,y-1,z));
                    if (step.is(Blocks.DEEPSLATE_TILE_STAIRS)) {
                        test.assertTrue(step.getValue(StairBlock.FACING)==(south?Direction.SOUTH:Direction.NORTH),"Facing");
                        y--;
                    } else test.assertTrue(k!=0 && step.is(Blocks.DEEPSLATE_BRICKS),"Broken flight");
                    for (int h=1;h<=2;h++) test.assertTrue(level.isEmptyBlock(base.offset(x,y+h,z)),"Stair headroom");
                }
                int z = south ? 2 : 12;
                for (int lane=3;lane<=10;lane++) {
                    test.assertTrue(level.getBlockState(base.offset(lane,y-1,z)).is(Blocks.DEEPSLATE_TILES),"Landing");
                    for (int h=0;h<2;h++) test.assertTrue(level.isEmptyBlock(base.offset(lane,y+h,z)),"Turn clearance");
                }
                south = !south;
            }
            test.assertTrue(!south && level.isEmptyBlock(base.offset(7,1,0))
                    && level.isEmptyBlock(base.offset(7,drop+1,14)), "Doors");
        }
        test.succeed();
    }
}
