package com.example.examplemod.ember;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.relic.ChainLinks;
import com.example.examplemod.skill.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.*;
import java.util.UUID;
import static com.example.examplemod.ember.Embers.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class EmberCheck {
    @GameTest(template="spellcheck",batch="embers")
    public static void wildAltar(GameTestHelper t){
        var l=t.getLevel();
        var pos=t.absolutePos(new BlockPos(3,1,3)).atY(180);
        l.setBlockAndUpdate(pos,ALTAR.get().defaultBlockState());
        var h=(DragonAltar.Heart)l.getBlockEntity(pos);
        var p=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"Newcomer"));
        p.moveTo(pos.above().south(6),180,0);
        h.challenge(p,InteractionHand.MAIN_HAND);
        var first=h.boss;
        h.challenge(p,InteractionHand.MAIN_HAND);
        t.assertTrue(first!=null && first.equals(h.boss),"first summon required a condition or duplicated");
        var boss=(RedDragon)l.getEntity(first);
        t.assertTrue(ChainLinks.boss(boss)&&boss.move()==RedDragon.Move.RISE&&!boss.bind(p),"boss classification or intro");
        var data=boss.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        data.putString("Action","DIVE");
        boss.load(data);
        t.assertTrue(boss.bind(p) && boss.move()==RedDragon.Move.LOCKED,"lock failed to interrupt dive");
        data=boss.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        data.putString("Action","IDLE");
        boss.load(data);
        t.assertTrue(boss.spent()&&!boss.bind(p),"reloading refreshed lock");
        float hp=boss.getHealth();
        boss.hurt(l.damageSources().indirectMagic(p,p),20);
        t.assertTrue(Math.abs(hp-boss.getHealth()-6)<.1,"red magic resistance");
        boss.invulnerableTime=0;
        t.assertTrue(boss.collapse()&&!boss.collapse(),"stagger protection");
        hp=boss.getHealth();
        boss.hurt(l.damageSources().indirectMagic(p,p),20);
        t.assertTrue(Math.abs(hp-boss.getHealth()-15)<.1,"collapse did not soften resistance");
        boss.invulnerableTime=0;
        boss.hurt(l.damageSources().playerAttack(p),5000);
        t.assertTrue(h.won && h.boss==null,"death did not reset altar");
        h.challenge(p,InteractionHand.MAIN_HAND);
        t.assertTrue(h.boss==null && SkillManager.getData(p).orElseThrow().isSeriesUnlocked(SkillSeries.RED_DRAGON),"first claim");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(SCALE.get(),2));
        h.challenge(p,InteractionHand.MAIN_HAND);
        t.assertTrue(h.boss!=null&&!first.equals(h.boss)&&p.getMainHandItem().getCount()==1,"rematch fee");
        l.getEntity(h.boss).discard();boss.discard();l.removeBlock(pos,false);t.succeed();
    }
    @GameTest(template="spellcheck",batch="embers")
    public static void sweep(GameTestHelper t){
        var facing=new net.minecraft.world.phys.Vec3(0,0,1);
        var behind=facing.scale(-6);
        t.assertTrue(!RedDragon.tailContact(facing,behind,27) && RedDragon.tailContact(facing,behind,30)
                && !RedDragon.tailContact(facing,behind,34),"sweep must follow the visible tail");
        t.assertTrue(!RedDragon.tailContact(facing,behind.add(0,1,0),30)
                && !RedDragon.tailContact(facing,facing.scale(3),30),"jump and front must be safe");
        t.assertTrue(Math.abs(RedDragon.tailAngle(RedDragon.Move.TAIL,51))<.001,"tail did not return to rest");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="embers")
    public static void redSpell(GameTestHelper t){
        var l=t.getLevel();
        var p=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"Fang"));
        var at=t.absolutePos(new BlockPos(3,1,3)).atY(204);
        p.moveTo(at,0,0);
        var scroll=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
        RedArt.grant(p);
        SkillManager.writeSkill(p,SevenStarScrollHelper.Source.MAIN_HAND,0,"red_bite");
        var target=PLATE.get().create(l);
        target.moveTo(at.south(3),0,0);l.addFreshEntity(target);
        QiManager.setMaxQi(p,100,true);QiManager.setMaxQi(target,100,true);
        SkillManager.castSlot(p,0,SkillRank.NORMAL);
        t.assertTrue(QiManager.getQi(p)==86&&target.getHealth()<54&&QiManager.getQi(target)==100,"red bite or drain");
        t.assertTrue(target.getLastDamageSource().is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK),"physical damage");
        target.discard();t.succeed();
    }
    @GameTest(template="spellcheck",batch="embers")
    public static void findNest(GameTestHelper t){
        var l=t.getLevel().getServer().getLevel(Level.NETHER);
        var holder=l.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,EmberNest.SITE_ID));
        var found=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(holder),BlockPos.ZERO,32,false);
        t.assertTrue(found!=null,"no valid Nether nest");
        var pos=new ChunkPos(found.getFirst()).getMiddleBlockPosition(EmberNest.FLOOR);
        l.getChunkAt(pos);
        t.assertTrue(l.getBlockEntity(pos) instanceof DragonAltar.Heart,"missing heart");
        for(int i=0;i<4;i++){
            var p=pos.offset(EmberNest.ROOMS[i][0],0,EmberNest.ROOMS[i][1]);
            var dir=i==0?Direction.NORTH:i==1?Direction.EAST:i==2?Direction.WEST:Direction.SOUTH;
            l.getChunkAt(p);
            t.assertTrue(l.getBlockState(p.above().relative(dir,-4)).is(Blocks.SPAWNER),"missing cage "+i);
            for(int side:new int[]{1,-1}){
                var chest=p.above().relative(dir,-3).relative(dir.getClockWise(),7*side);
                t.assertTrue(l.getBlockState(chest).is(Blocks.CHEST)&&l.isEmptyBlock(chest.above()),"missing or blocked loot "+i);
                var inventory=(net.minecraft.world.Container)l.getBlockEntity(chest);
                t.assertTrue(!inventory.isEmpty(),"loot table yielded no items "+i);
            }
            t.assertTrue(l.getBlockState(p.relative(dir,7)).is(HAMMER.get()),"missing plate "+i);
        }
        t.succeed();
    }
}
