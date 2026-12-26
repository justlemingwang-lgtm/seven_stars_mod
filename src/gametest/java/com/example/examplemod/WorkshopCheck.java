package com.example.examplemod;

import com.example.examplemod.workshop.*;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.relic.MagicKiln;
import com.example.examplemod.stage3.ArmorDisableManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class WorkshopCheck {
    private static ServerPlayer player(GameTestHelper t) {
        var p = FakePlayerFactory.get(t.getLevel(), new GameProfile(UUID.randomUUID(), "Workshop"));
        p.moveTo(t.absolutePos(new BlockPos(3, 1, 2)), 0, 0);
        QiManager.setMaxQi(p, 100, true);
        return p;
    }
    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("sevenstars", path));
    }

    @GameTest(template = "spellcheck")
    public static void smith(GameTestHelper t) {
        var p = player(t);
        int armor = 0;
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            String name = type.getName();
            var base = new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.withDefaultNamespace("netherite_" + name)));
            base.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, 3);
            var input = new SimpleContainer(new ItemStack(Workshop.TEMPLATE.get()), base, new ItemStack(Workshop.SCALE.get()));
            var recipe = t.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, t.getLevel()).orElseThrow();
            var output = recipe.assemble(input, t.getLevel().registryAccess());
            t.assertTrue(output.is(item("azure_scale_" + name)) && output.isEnchanted() && output.getMaxDamage() > base.getMaxDamage(),
                    "Smithing failed " + name);
            armor += ((ArmorItem)output.getItem()).getDefense();
            p.setItemSlot(type.getSlot(), new ItemStack(item("magic_steel_" + name)));
        }
        t.assertTrue(armor == 24, "Azure armor stat");
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p) == 120 && QiManager.getQi(p) == 100, "Full set should increase capacity only");
        ArmorDisableManager.disableArmor(p, 60);
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p) == 100, "Disabled steel");
        ArmorDisableManager.clear(p);
        QiManager.syncGolden(p);
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p) == 100, "Partial set bonus");
        t.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void liquids(GameTestHelper t) {
        var p = player(t);
        var top = new BlockPos(3, 2, 5);
        t.setBlock(top, Workshop.CONDENSER.get());
        t.setBlock(top.below(), Workshop.TANK.get());
        var unit = (Reservoir)t.getLevel().getBlockEntity(t.absolutePos(top));
        var tank = (Reservoir)t.getLevel().getBlockEntity(t.absolutePos(top.below()));
        t.assertTrue(Reservoir.aimed(p) == unit, "Cannot target condenser");
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        SkillManager.grantSkillDirect(p, "light_wave");
        SevenStarScrollHelper.setSkill(scroll, 0, "light_wave");
        SkillManager.castSkill(p, scroll, "light_wave");
        t.assertTrue(QiManager.getQi(p) == 100 - Config.lightWaveQiCost && unit.tank.getFluidAmount() == Config.lightWaveQiCost * 5, "Condenser must charge the actual spell cost");
        var fluid = LiquidQi.SOURCE.get();
        t.assertTrue(unit.tank.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0, "Condenser accepted water");
        unit.tank.fill(new FluidStack(fluid, 1000 - unit.tank.getFluidAmount()), FluidAction.EXECUTE);
        var cap = tank.getCapability(ForgeCapabilities.FLUID_HANDLER).resolve().orElseThrow();
        t.assertTrue(cap.getTankCapacity(0) == 10000, "Ten bucket capacity");
        t.assertTrue(cap.fill(new FluidStack(Fluids.WATER, 12000), FluidAction.EXECUTE) == 10000, "Water overfill");
        var tag = tank.saveWithoutMetadata();
        tank.tank.drain(10000, FluidAction.EXECUTE);
        tank.load(tag);
        t.assertTrue(tank.tank.getFluidAmount() == 10000 && cap.fill(new FluidStack(fluid, 1), FluidAction.EXECUTE) == 0,
                "Fluid changed on save");
        tank.tank.drain(10000, FluidAction.EXECUTE);
        t.runAfterDelay(45, () -> {
            t.assertTrue(unit.tank.isEmpty() && tank.tank.getFluidAmount() == 1000, "Downward pump");
            var level = t.getLevel();
            var pos = t.absolutePos(top.below());
            var drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, tank, p,
                    new ItemStack(Items.IRON_PICKAXE));
            t.assertTrue(drops.size() == 1 && drops.get(0).is(Workshop.TANK.get().asItem()), "Tank drop missing");
            var placed = pos.east();
            level.setBlockAndUpdate(placed, Workshop.TANK.get().defaultBlockState());
            BlockItem.updateCustomBlockEntityTag(level, p, placed, drops.get(0));
            var restored = (Reservoir)level.getBlockEntity(placed);
            t.assertTrue(restored.tank.getFluidAmount() == 1000 && restored.tank.getFluid().getFluid() == fluid,
                    "Tank lost fluid during pickup and placement");
            var bucket = FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET), tank.tank, 1000, null, true);
            t.assertTrue(bucket.isSuccess() && bucket.getResult().is(LiquidQi.BUCKET.get()), "Bucket fill");
            t.assertTrue(FluidUtil.tryEmptyContainer(bucket.getResult(), tank.tank, 1000, null, true).isSuccess(), "Bucket empty");
            var pack = new ItemStack(Workshop.PACK.get());
            var handler = pack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElseThrow();
            t.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0, "Wrong jet fuel");
            FluidUtil.tryFluidTransfer(handler, tank.tank, 1000, true);
            var inv = CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
            inv.setEquippedCurio("back", 0, pack);
            t.assertTrue(Jetpack.fuel(Jetpack.worn(p)) == 1000 && Jetpack.thrust(p) && Jetpack.fuel(pack) == 995
                    && QiManager.getQi(p) == 99 - Config.lightWaveQiCost && p.getDeltaMovement().y > 0, "Dual fuel thrust");
            QiManager.setQi(p, 0);
            t.assertTrue(!Jetpack.thrust(p) && Jetpack.fuel(pack) == 995, "No Qi");
            QiManager.setQi(p, 20);
            handler.drain(1000, FluidAction.EXECUTE);
            t.assertTrue(!Jetpack.thrust(p) && QiManager.getQi(p) == 20, "No liquid");
            t.succeed();
        });
    }

    @GameTest(template = "spellcheck")
    public static void guilds(GameTestHelper t) {
        for (var state : ModBlocks.MAGIC_KILN.get().getStateDefinition().getPossibleStates())
            t.assertTrue(Guilds.MAGE.get().heldJobSite().test(PoiTypes.forState(state).orElseThrow()), "Kiln job missing");
        t.assertTrue(Guilds.DEALER.get().acquirableJobSite().test(PoiTypes.forState(ModBlocks.WRITING_TABLE.get().defaultBlockState()).orElseThrow()), "Writing job missing");
        for (var job : new VillagerProfession[]{Guilds.MAGE.get(), Guilds.DEALER.get()}) {
            for (int i = 1; i <= 5; i++) {
                var v = EntityType.VILLAGER.create(t.getLevel());
                v.setVillagerData(v.getVillagerData().setProfession(job).setLevel(i));
                t.assertTrue(v.getOffers().size() >= 2, "Missing trades " + job + " level " + i);
                for (var offer : v.getOffers()) t.assertTrue(!offer.getResult().is(ModItems.BOWL_CORE.get())
                        && !offer.getResult().is(ModItems.POTTERY_BOWL.get()) && !offer.getResult().is(ModItems.IRON_CHAIN.get()),
                        "Sold progression item");
            }
        }
        Villager mage = t.spawn(EntityType.VILLAGER, new Vec3(4, 1, 4));
        mage.setVillagerData(mage.getVillagerData().setProfession(Guilds.MAGE.get()));
        mage.setNoAi(true);
        var enemy = t.spawn(EntityType.ZOMBIE, new Vec3(4, 1, 7));
        enemy.setNoAi(true);
        QiManager.setMaxQi(mage, 100, true);
        Guilds.cast(mage, enemy);
        t.assertTrue(enemy.getHealth() < 20 && QiManager.getQi(mage) == 88, "Ice defense");
        t.runAfterDelay(16, () -> {
            t.assertTrue(mage.getMaxHealth() == 40, "Mage HP");
            mage.setVillagerData(mage.getVillagerData().setProfession(VillagerProfession.NONE));
        });
        t.runAfterDelay(31, () -> {
            t.assertTrue(mage.getMaxHealth() == 20, "Profession HP leaked");
            t.succeed();
        });
    }

    @GameTest(template = "spellcheck")
    public static void guard(GameTestHelper t) {
        Villager mage = t.spawn(EntityType.VILLAGER, new Vec3(4, 2, 4));
        mage.setVillagerData(mage.getVillagerData().setProfession(Guilds.MAGE.get()));
        mage.setVillagerXp(20);
        QiManager.setMaxQi(mage, 100, true);
        var enemy = t.spawn(EntityType.HUSK, new Vec3(4, 2, 8));
        enemy.setNoAi(true);
        mage.tickCount = 39;
        t.runAfterDelay(6, () -> {
            t.assertTrue(enemy.getHealth() < enemy.getMaxHealth(), "Mage did not automatically target the husk");
            t.succeed();
        });
    }

    @GameTest(template = "spellcheck")
    public static void binding(GameTestHelper t) {
        // Let the fixture chunk finish loading entities from earlier GameTest runs.
        t.runAfterDelay(5, () -> checkBinding(t));
    }

    private static void checkBinding(GameTestHelper t) {
        var p = player(t);
        var level = t.getLevel();
        level.addNewPlayer(p);
        p.moveTo(t.absolutePos(new BlockPos(8, 3, 2)), 0, 0);
        // LivingEntity.pick uses head yaw. Moving a fake player only sets body yaw.
        p.setYHeadRot(0);
        var chain = new ItemStack(Workshop.CHAIN.get());
        var drop = new ItemEntity(level, p.getX(), p.getEyeY() - .08, p.getZ() + 6,
                new ItemStack(Items.EMERALD));
        drop.setDeltaMovement(Vec3.ZERO);
        drop.setNoGravity(true);
        // A failed run may have left an identical stationary target in this fixture.
        level.getEntitiesOfClass(ItemEntity.class, drop.getBoundingBox(),
                e -> e.isNoGravity() && e.getItem().is(Items.EMERALD)).forEach(Entity::discard);
        t.assertTrue(level.addFreshEntity(drop), "Drop spawn failed");
        var selected = BindingChain.aimed(p);
        t.assertTrue(selected == drop, "Item targeting picked " + selected + " from " + p.getEyePosition() + " to " + drop.position());
        t.setBlock(8,4,5,Blocks.STONE);
        t.assertTrue(BindingChain.aimed(p) != drop, "Selected a drop through a wall");
        t.setBlock(8,4,5,Blocks.AIR);
        BindingChain.activate(p, chain, drop);
        t.assertTrue(!p.getCooldowns().isOnCooldown(chain.getItem()), "Requires Iron Chain");
        SkillManager.grantSkillDirect(p, "chain_whip");
        BindingChain.activate(p, chain, drop);
        t.assertTrue(p.getCooldowns().isOnCooldown(chain.getItem()), "Unlocked chain failed");
        var a = t.spawn(EntityType.MINECART, new Vec3(5.5, 2, 2.5));
        var b = t.spawn(EntityType.BOAT, new Vec3(5.5, 2, 7.5));
        t.assertTrue(BindingChain.connect(a,b), "Coupling failed " + a.position() + " " + b.position());
        t.assertTrue(!BindingChain.connect(b,a), "Vehicle loop");
        t.runAfterDelay(7, () -> {
            try {
                t.assertTrue(!drop.isAlive() || drop.distanceTo(p) < 2, "Failed to reel in drop");
                t.assertTrue(b.getZ() < t.absoluteVec(new Vec3(5.5, 2, 7.5)).z, "Trailer did not move");
                t.succeed();
            } finally {
                drop.discard();
                level.removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
            }
        });
    }

    @GameTest(template = "spellcheck")
    public static void extinguish(GameTestHelper t) {
        var level = t.getLevel();
        for (int z : new int[]{4,5,7}) {
            t.setBlock(4, 1, z, z == 5 ? Blocks.SOUL_SOIL : Blocks.STONE);
            t.setBlock(4, 2, z, z == 5 ? Blocks.SOUL_FIRE : Blocks.FIRE);
        }
        t.setBlock(4, 2, 6, Blocks.STONE);
        var spike = ModEntities.ICE_DIPPER_PROJECTILE.get().create(level);
        spike.setPos(t.absoluteVec(new Vec3(4.5, 2.4, 3)));
        spike.setSkillValues(5, 14, 8, 40);
        spike.setDeltaMovement(0,0,5);
        spike.tick();
        for (int z : new int[]{4,5}) t.assertTrue(t.getBlockState(new BlockPos(4, 2, z)).isAir(), "Fire missed");
        t.assertTrue(t.getBlockState(new BlockPos(4, 2, 7)).is(Blocks.FIRE), "Extinguished through wall");
        t.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 160)
    public static void steel(GameTestHelper t) {
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) {
            t.setBlock(x,1,z,Blocks.BRICKS);
            if (x == 4 && z == 4) continue;
            t.setBlock(x,2,z,z == 4 ? ModBlocks.QI_CRYSTAL_BRICKS.get() : Blocks.BRICKS);
            t.setBlock(x,3,z,Blocks.BRICKS);
        }
        t.setBlock(4,2,3,ModBlocks.MAGIC_KILN.get());
        var furnace = (MagicKiln.Furnace)t.getLevel().getBlockEntity(t.absolutePos(new BlockPos(4,2,3)));
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        t.assertTrue(!furnace.canPlaceItem(0, new ItemStack(ModItems.MAGIC_CLAY.get())), "Mixed inputs");
        furnace.setItem(1, new ItemStack(ModItems.AZURE_FLAME.get()));
        t.runAfterDelay(110, () -> {
            t.assertTrue(furnace.getItem(2).is(Workshop.STEEL.get()) && furnace.saveWithoutMetadata().getInt("FuelUnits") == 15, "Steel fuel ratio");
            t.succeed();
        });
    }
}
