package com.example.examplemod;

import com.example.examplemod.block.GoatHornAltarBlockEntity;
import com.example.examplemod.entity.AltarCultistEntity;
import com.example.examplemod.registry.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class TempleCheck {
    @GameTest(template = "ancient_goat_temple")
    public static void guardianAndHorns(GameTestHelper test) {
        var level = test.getLevel();
        // GameTest puts template layer zero one block above its structure block.
        var pos = test.absolutePos(new BlockPos(21, 25, 13));
        var altar = (GoatHornAltarBlockEntity) level.getBlockEntity(pos);
        var chest = (ChestBlockEntity) level.getBlockEntity(test.absolutePos(new BlockPos(21, 18, 8)));
        var cage = (SpawnerBlockEntity) level.getBlockEntity(test.absolutePos(new BlockPos(21, 11, 12)));
        test.assertTrue(cage.saveWithoutMetadata().getCompound("SpawnData").getCompound("entity")
                .getString("id").equals("sevenstars:ancient_cultist"), "Wrong spawner mob");
        chest.unpackLootTable(null);
        test.assertTrue(chest.countItem(ModItems.STAR_RUNE_SHARD.get()) > 0, "Temple chest loot missing");

        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "HornCheck"));
        player.setPos(Vec3.atBottomCenterOf(pos.south(2)));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        Runnable use = () -> level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, hit);
        use.run();
        altar.load(altar.saveWithoutMetadata());
        use.run();
        var guards = level.getEntitiesOfClass(AltarCultistEntity.class, new AABB(pos).inflate(5));
        test.assertTrue(guards.size() == 1, "Expected one guardian after two activations");
        altar.guardianDefeated(UUID.randomUUID());
        test.assertTrue(!altar.isAltarUnlocked() && !altar.canSummonEcho(), "Unrelated death opened altar");
        guards.get(0).kill();
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).stream()
                .anyMatch(item -> item.getItem().is(ModItems.COMPLETE_GOAT_HORN.get())), "Guardian did not drop first horn");
        test.assertTrue(altar.isAltarUnlocked() && !altar.isHornClaimed(), "Guardian did not unlock altar");
        use.run();
        altar.load(altar.saveWithoutMetadata());
        use.run();
        test.assertTrue(altar.canSummonEcho() && player.getInventory().countItem(ModItems.COMPLETE_GOAT_HORN.get()) == 1
                && player.getInventory().countItem(ModItems.GOAT_HORN_CORE.get()) == 1, "Horn claim must be unique");
        test.succeed();
    }
}
