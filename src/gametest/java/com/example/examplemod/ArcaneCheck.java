package com.example.examplemod;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.skill.impl.PegasusStepSkill;
import com.example.examplemod.workshop.Fieldwork;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.*;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class ArcaneCheck {
    @GameTest(template="spellcheck", batch="arcane")
    public static void mining(GameTestHelper t) {
        var level=t.getLevel();
        var at=t.absolutePos(new BlockPos(3,1,2)).atY(181);
        var p=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"Quarry"));
        p.moveTo(at,0,0);
        var scroll=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
        SkillManager.grantSkillDirect(p,"chop");
        SevenStarScrollHelper.setSkill(scroll,0,"chop");
        QiManager.setMaxQi(p,100,true);
        var cow=EntityType.COW.create(level);
        cow.moveTo(at.south(2),0,0);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        level.addFreshEntity(cow);
        QiManager.setMaxQi(cow,100,true);
        SkillManager.castSlot(p,0,SkillRank.ULTIMATE);
        t.assertTrue(QiManager.getQi(p)==100 && !Fieldwork.mining(p) &&
                !SkillManager.getData(p).orElseThrow().isOnCooldown("iron_shear",level.getGameTime()),"air charged");
        var wall=at.south(3).above();
        for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++)
            level.setBlockAndUpdate(wall.offset(x,y,0),Blocks.STONE.defaultBlockState());
        SkillManager.castSlot(p,0,SkillRank.ULTIMATE);
        t.assertTrue(Fieldwork.mining(p) && EarlyArt.MINE.cooldownTicks()==2,"mining cooldown");
        t.runAfterDelay(5,()->{
            Fieldwork.advance(p);
            for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++)
                t.assertTrue(level.isEmptyBlock(wall.offset(x,y,0)),"3x3 not cleared");
            t.assertTrue(QiManager.getQi(p)==92 && cow.getHealth()==cow.getMaxHealth()
                    && QiManager.getQi(cow)==100,"combat or Qi side effect");
            cow.discard();
            t.succeed();
        });
    }

    // Forge fake players unconditionally reject damage. Inspect the actual guard event instead.
    private static boolean guarded(net.minecraft.server.level.ServerPlayer p) {
        return net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                new net.minecraftforge.event.entity.living.LivingAttackEvent(p,p.damageSources().generic(),4));
    }

    @GameTest(template="spellcheck", batch="arcane")
    public static void impact(GameTestHelper t) {
        var level=t.getLevel();
        var at=t.absolutePos(new BlockPos(3,1,2)).atY(193);
        var p=FakePlayerFactory.get(level,new GameProfile(UUID.randomUUID(),"Rider"));
        p.moveTo(at,0,0);
        var cow=EntityType.COW.create(level);
        cow.moveTo(at.south(),0,0);
        level.addFreshEntity(cow);
        var dash=new PegasusStepSkill();
        dash.cast(p);
        t.assertTrue(cow.getHealth()<cow.getMaxHealth(),"dash missed");
        t.assertTrue(guarded(p),"dash protection missing");
        cow.discard();
        t.runAfterDelay(8,()->{
            t.assertTrue(!guarded(p),"dash protection stayed active");
            p.invulnerableTime=0;
            p.moveTo(at,0,0);
            level.setBlockAndUpdate(at.south(),Blocks.STONE.defaultBlockState());
            dash.cast(p);
            t.assertTrue(!guarded(p),"wall granted guard");
            t.succeed();
        });
    }

    @GameTest(template="spellcheck", batch="arcane")
    public static void zombie(GameTestHelper t) {
        var l=t.getLevel();
        var mob=ModEntities.ARCANE_ZOMBIE.get().create(l);
        var victim=EntityType.COW.create(l);
        victim.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
        var start=t.absolutePos(new BlockPos(2,2,2));
        mob.moveTo(start,0,0);
        victim.moveTo(start.south(),0,0);
        float before=victim.getHealth();
        t.assertTrue(mob.doHurtTarget(victim),"magic attack");
        var source=victim.getLastDamageSource();
        t.assertTrue(source!=null && source.is(DamageTypes.INDIRECT_MAGIC) && source.getEntity()==mob,"not attributed magic");
        t.assertTrue(before-victim.getHealth()==mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE),"armor reduced hit");
        t.assertTrue(SpawnPlacements.getPlacementType(mob.getType())==SpawnPlacements.Type.ON_GROUND,"spawn placement");
        t.assertTrue(net.minecraftforge.common.ForgeSpawnEggItem.fromEntityType(mob.getType())==ModItems.ARCANE_ZOMBIE_SPAWN_EGG.get()
                && ((SpawnEggItem)ModItems.ARCANE_ZOMBIE_SPAWN_EGG.get()).getType(null)==mob.getType(),"spawn egg");
        t.succeed();
    }
}
