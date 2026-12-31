package com.example.examplemod;

import com.example.examplemod.entity.*;
import com.example.examplemod.hunt.Hunt;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.EarlyArt;
import com.example.examplemod.workshop.Cultivation;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.*;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class FieldArtsCheck {
    @GameTest(template="spellcheck", batch="fieldArts")
    public static void scarecrow(GameTestHelper t) {
        var level=t.getLevel();
        var base=t.absolutePos(new BlockPos(3,1,3)).atY(180);
        var p=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"Fields"));
        p.moveTo(base.south(3),0,0);
        level.setBlockAndUpdate(base.below(),Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(base,Hunt.STEEL.get().defaultBlockState());
        level.setBlockAndUpdate(base.above(),Blocks.HAY_BLOCK.defaultBlockState());
        var top=base.above(2);
        level.setBlockAndUpdate(top,Hunt.HEAD.get().defaultBlockState());
        Hunt.HEAD.get().setPlacedBy(level,top,level.getBlockState(top),p,new ItemStack(Hunt.HEAD.get()));
        var state=level.getBlockState(base);
        var hat=level.getBlockState(base.above());
        t.assertTrue(state.is(Cultivation.SCARECROW.get()) && hat.is(state.getBlock()) && level.isEmptyBlock(top),"assembly");
        t.assertTrue(Block.getDrops(state,level,base,null).size()==1 && Block.getDrops(hat,level,base.above(),null).isEmpty(),"duplicate drops");
        var at=base.east(2);
        for (var pos:new BlockPos[]{at,at.east()}) {
            level.setBlockAndUpdate(pos.below(),Blocks.FARMLAND.defaultBlockState());
            level.setBlockAndUpdate(pos,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,pos.equals(at)?7:4));
        }
        level.setBlockAndUpdate(base.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        state.tick(level,base,level.random);
        t.assertTrue(level.getBlockState(at).getValue(CropBlock.AGE)==7,"powered harvest");
        level.removeBlock(base.west(),false);
        state.tick(level,base,level.random);
        t.assertTrue(level.getBlockState(at).getValue(CropBlock.AGE)==0 && level.getBlockState(at.east()).getValue(CropBlock.AGE)==4,"replant");
        t.assertTrue(((Container)level.getBlockEntity(base.below())).countItem(Items.WHEAT)==1,"storage");
        level.removeBlock(base.above(),false);
        t.assertTrue(level.isEmptyBlock(base),"orphaned post");
        t.succeed();
    }

    @GameTest(template="spellcheck", batch="fieldArts")
    public static void echo(GameTestHelper t) {
        var level=t.getLevel();
        t.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .containsKey(ResourceLocation.fromNamespaceAndPath("sevenstars","ore_echo")),"missing ore feature");
        var at=t.absolutePos(new BlockPos(3,1,3)).atY(195);
        var p=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"Miner"));
        p.moveTo(at.north(3).below(),0,0);
        var ore=Cultivation.ECHO_ORE.get().defaultBlockState();
        var lit=BlockStateProperties.LIT;
        var next=at.above().east();
        for(var pos:new BlockPos[]{at,next,at.west(2)}) level.setBlockAndUpdate(pos,ore);
        LightWaveProjectileEntity.castBeam(p,4,5,3);
        t.assertTrue(level.getBlockState(at).getValue(lit) && !level.getBlockState(next).getValue(lit),"beam and delayed pulse");
        level.getBlockState(at).tick(level,at,level.random);
        t.assertTrue(level.getBlockState(next).getValue(lit) && !level.getBlockState(at.west(2)).getValue(lit),"vein connectivity");
        var tool=new ItemStack(Items.IRON_PICKAXE);
        t.assertTrue(Block.getDrops(ore,level,at,null,p,tool).get(0).is(ModItems.QI_CRYSTAL_SHARD.get()),"ore yield");
        tool.enchant(Enchantments.SILK_TOUCH,1);
        var drop=Block.getDrops(level.getBlockState(at),level,at,null,p,tool);
        t.assertTrue(drop.size()==1 && drop.get(0).is(ore.getBlock().asItem()),"silk touch");
        level.getBlockState(at).tick(level,at,level.random);
        t.assertTrue(level.getBlockState(at)==ore,"failed to fade");
        t.succeed();
    }

    @GameTest(template="spellcheck", batch="fieldArts")
    public static void eclipse(GameTestHelper t) {
        for(var skill:EarlyArt.values()) SkillEffectEntity.Art.valueOf(skill.name());
        var level=t.getLevel();
        var at=t.absolutePos(new BlockPos(3,1,3)).atY(210);
        var p=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"Moon"));
        p.moveTo(at,0,0);
        var cow=EntityType.COW.create(level);
        cow.moveTo(at.south(2),0,0);
        level.addFreshEntity(cow);
        EarlyArt.ECLIPSE.cast(p);
        t.assertTrue(!p.hasEffect(MobEffects.DARKNESS) && cow.hasEffect(ModEffects.TREMBLING.get()) &&
                cow.hasEffect(MobEffects.DARKNESS) && cow.getEffect(MobEffects.DARKNESS).getDuration()==60,"darkness targeting");
        var effects=level.getEntitiesOfClass(SkillEffectEntity.class,p.getBoundingBox().inflate(6));
        t.assertTrue(effects.stream().anyMatch(e->e.art()==SkillEffectEntity.Art.MOON)
                && effects.stream().anyMatch(e->e.art()==SkillEffectEntity.Art.ECLIPSE),"moon and first slash");
        cow.discard();
        t.succeed();
    }
}
