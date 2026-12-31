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
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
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
            for(int k=0;k<EmberNest.GUARDS[i].length;k++){
                var spawn=EmberNest.guardPosition(p,dir,k);
                var type=List.of(SENTINEL,PLATE,WHELP,MAGUS,NOVICE).get(EmberNest.GUARDS[i][k]).get();
                var body=type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(spawn));
                t.assertTrue(!l.getBlockCollisions(null,body).iterator().hasNext(),"guard intersects scenery "+i+"/"+k+" at "+spawn);
                if(i==1 && k==0){
                    // Simulate a basalt column from a world created before the generation-order fix.
                    var original=l.getBlockState(spawn);
                    var guard=type.create(l);
                    guard.setPersistenceRequired();
                    guard.moveTo(spawn,0,0);
                    l.setBlockAndUpdate(spawn,Blocks.BASALT.defaultBlockState());
                    try{
                        guard.tick();
                        t.assertTrue(!guard.blockPosition().equals(spawn) && l.getBlockState(spawn).is(Blocks.BASALT)
                                && !l.getBlockCollisions(guard,guard.getBoundingBox()).iterator().hasNext(),
                                "old resident remained buried or destroyed blocks");
                    }finally{
                        guard.discard();
                        l.setBlockAndUpdate(spawn,original);
                    }
                }
            }
        }
        t.succeed();
    }

    private static final class SparringPartner extends FakePlayer {
        int hits,fireHits;
        boolean blocked;
        SparringPartner(ServerLevel level,BlockPos point){
            super(level,new GameProfile(UUID.randomUUID(),"RoostTest"));
            moveTo(point,180,0);
            level.addNewPlayer(this);
        }
        @Override public boolean hurt(DamageSource source,float amount){
            if(blocked)return false;
            if(source.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE))fireHits++;
            if(amount>0 && (source.getEntity() instanceof RedDragon || source.getEntity() instanceof NestMob))hits++;
            return true;
        }
        void leave(ServerLevel level){
            level.removePlayerImmediately(this,Entity.RemovalReason.DISCARDED);
        }
    }

    private static BlockPos floor(GameTestHelper t,int y,int radius){
        var here=t.absolutePos(new BlockPos(4,1,4)).atY(y);
        for(var pos:BlockPos.betweenClosed(here.offset(-radius,-1,-radius),here.offset(radius,-1,radius)))
            t.getLevel().setBlock(pos,Blocks.BLACKSTONE.defaultBlockState(),2);
        // Other batches and seed-specific terrain may extend above the floor.
        for(var pos:BlockPos.betweenClosed(here.offset(-radius,0,-radius),here.offset(radius,13,radius)))
            if(!t.getLevel().isEmptyBlock(pos))t.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),2);
        return here;
    }

    @GameTest(template="spellcheck",batch="nest_motion",timeoutTicks=460)
    public static void activeGarrison(GameTestHelper t){
        var level=t.getLevel();
        var types=List.of(SENTINEL,PLATE,WHELP,MAGUS,NOVICE);
        var mobs=new NestMob[5];
        var starts=new Vec3[5];
        var players=new SparringPartner[5];
        var travel=new double[5];
        var fighting=new double[5];
        var resumed=new double[5];
        var waypoints=new java.util.ArrayList<java.util.Set<BlockPos>>();
        final int contact=160, withdraw=298, finish=430;
        for(int i=0;i<mobs.length;i++){
            var at=floor(t,132+26*i,12);
            var mob=types.get(i).get().create(level);
            mob.setPersistenceRequired();
            mob.moveTo(at,0,0);
            waypoints.add(new java.util.HashSet<>());
            mobs[i]=mob;
            starts[i]=mob.position();
            level.addFreshEntity(mob);
        }
        t.onEachTick(()->{
            long tick=t.getTick();
            for(int i=0;i<mobs.length;i++){
                var mob=mobs[i];
                if(tick<contact){
                    travel[i]=Math.max(travel[i],mob.position().distanceTo(starts[i]));
                    var path=mob.getNavigation().getPath();
                    if(path!=null && !path.isDone())waypoints.get(i).add(path.getTarget());
                }
                if(tick==contact){
                    starts[i]=mob.position();
                    // Approach from the side that keeps both actors on the platform.
                    int dz=mob.getZ()>t.absolutePos(new BlockPos(4,1,4)).getZ()+.5?-8:8;
                    players[i]=new SparringPartner(level,mob.blockPosition().offset(0,0,dz));
                }
                if(tick>contact && tick<withdraw)fighting[i]=Math.max(fighting[i],mob.position().distanceTo(starts[i]));
                if(tick==withdraw){
                    players[i].leave(level);
                    starts[i]=mob.position();
                }
                if(tick>withdraw && mob.getTarget()==null)resumed[i]=Math.max(resumed[i],mob.position().distanceTo(starts[i]));
            }
            if(tick!=finish)return;
            try {
                String issue="";
                for(int i=0;i<mobs.length;i++){
                    var label=types.get(i).getId()+" patrol="+travel[i]+" waypoints="+waypoints.get(i).size()
                            +" combat="+fighting[i]+" hits="+players[i].hits+" resumed="+resumed[i];
                    System.out.println("[NestAI] "+label);
                    if(travel[i]<=1.5 || waypoints.get(i).size()<2 || fighting[i]<=1 || players[i].hits<1 || resumed[i]<=1.5)issue+=" "+label;
                }
                t.assertTrue(issue.isEmpty(),issue);
            } finally {
                for(var mob:mobs)mob.discard();
            }
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_motion",timeoutTicks=390)
    public static void relentlessDragon(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,288,17);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);
        l.addFreshEntity(boss);
        var p=new SparringPartner(l,point.south(9));
        var actions=new java.util.ArrayList<RedDragon.Move>();
        var last=new RedDragon.Move[]{RedDragon.Move.IDLE};
        double[] metrics=new double[4];
        Vec3[] released={Vec3.ZERO};
        int[] fireBefore={0};
        t.onEachTick(()->{
            var move=boss.move();
            if(move!=last[0] && move!=RedDragon.Move.IDLE)actions.add(move);
            last[0]=move;
            if(move==RedDragon.Move.BITE)metrics[0]=Math.max(metrics[0],boss.getZ()-point.getZ()-.5);
            if(move==RedDragon.Move.BREATH){
                metrics[1]=boss.distanceTo(p);
                fireBefore[0]=p.fireHits;
            }
            if(move==RedDragon.Move.AIR_BREATH)metrics[2]=Math.max(metrics[2],boss.getY()-point.getY());
            if(t.getTick()==154){
                p.leave(l);
                released[0]=boss.position();
            }
            if(t.getTick()>154)metrics[3]=Math.max(metrics[3],boss.position().distanceTo(released[0]));
            if(t.getTick()!=340)return;
            try{
                String log="moves="+actions+" advance/gap/lift/patrol="+java.util.Arrays.toString(metrics)
                        +" melee="+p.hits+" air hits="+(p.fireHits-fireBefore[0]);
                System.out.println("[NestAI] "+log);
                t.assertTrue(actions.equals(List.of(RedDragon.Move.BITE,RedDragon.Move.RETREAT,
                        RedDragon.Move.BREATH,RedDragon.Move.AIR_BREATH)) && p.hits==1 && metrics[0]>3
                        && metrics[1]>10 && metrics[2]>6 && metrics[3]>3 && p.fireHits-fireBefore[0]==2,log);
            }finally{boss.discard();}
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_followup",timeoutTicks=190)
    public static void pursueAfterBreath(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,260,16);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);
        l.addFreshEntity(boss);
        var p=new SparringPartner(l,point.south(12));
        var actions=new java.util.ArrayList<RedDragon.Move>();
        var last=new RedDragon.Move[]{RedDragon.Move.IDLE};
        t.onEachTick(()->{
            if(boss.move()!=RedDragon.Move.IDLE && last[0]!=boss.move())actions.add(boss.move());
            last[0]=boss.move();
            if(t.getTick()!=173)return;
            try{
                double advance=boss.position().distanceTo(Vec3.atBottomCenterOf(point));
                String log="after breath="+advance+" moves="+actions+" hits="+p.hits;
                System.out.println("[NestAI] "+log);
                t.assertTrue(actions.equals(List.of(RedDragon.Move.BREATH,RedDragon.Move.AIR_BREATH,
                        RedDragon.Move.BITE,RedDragon.Move.RETREAT)) && p.hits==1,log);
            }finally{boss.discard();p.leave(l);}
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_stomp",timeoutTicks=80)
    public static void plantedStomp(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,208,12);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);
        l.addFreshEntity(boss);
        var start=boss.position();
        var close=new SparringPartner(l,point.south(3));
        var jumping=new SparringPartner(l,point.east(4).above());
        var outside=new SparringPartner(l,point.north(5));
        t.runAtTickTime(12,()->t.assertTrue(boss.move()==RedDragon.Move.STOMP && close.hits==0,"missing stomp tell"));
        t.runAtTickTime(32,()->{
            t.assertTrue(boss.move()==RedDragon.Move.STOMP && boss.position().distanceToSqr(start)<.01,
                    "stomp advanced or retreated after contact");
            t.assertTrue(close.hits==1 && jumping.hits==0 && outside.hits==0,"stomp hit count or jump clearance");
        });
        t.runAtTickTime(52,()->{
            try{
                t.assertTrue(boss.move()==RedDragon.Move.BITE && close.hits==1,"stomp repeated or forced a ranged combo");
            }finally{boss.discard();close.leave(l);jumping.leave(l);outside.leave(l);}
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_followup",timeoutTicks=100)
    public static void physicalFollowup(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,192,15);
        for(var pos:BlockPos.betweenClosed(point.offset(-10,0,-5),point.offset(10,7,-5)))
            l.setBlock(pos,Blocks.BLACKSTONE.defaultBlockState(),2);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);
        l.addFreshEntity(boss);
        var p=new SparringPartner(l,point.south(4));
        t.runAtTickTime(5,()->QiManager.setQi(boss,0));
        t.runAtTickTime(20,()->t.assertTrue(boss.move()==RedDragon.Move.RETREAT && p.hits==1,"missing claw retreat"));
        t.runAtTickTime(38,()->t.assertTrue(boss.move()==RedDragon.Move.QUILL && boss.distanceTo(p)>7
                && boss.getZ()>point.getZ()-3 && l.noCollision(boss),"blocked retreat failed to use the flank"));
        t.runAtTickTime(61,()->{
            try{t.assertTrue(p.hits==2,"expected one claw and one physical projectile, got "+p.hits);}
            finally{boss.discard();p.leave(l);}
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_followup",timeoutTicks=60)
    public static void blockedBite(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,128,12);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);l.addFreshEntity(boss);
        var p=new SparringPartner(l,point.south(9));
        p.blocked=true;
        t.runAtTickTime(23,()->{
            try{t.assertTrue(boss.move()==RedDragon.Move.BITE,"blocked bite triggered a counter");}
            finally{boss.discard();p.leave(l);}
            t.succeed();
        });
    }

    @GameTest(template="spellcheck",batch="nest_followup",timeoutTicks=170)
    public static void lockAirBreath(GameTestHelper t){
        var l=t.getLevel();
        var point=floor(t,68,16);
        var boss=DRAGON.get().create(l);
        boss.moveTo(point,0,0);l.addFreshEntity(boss);
        var p=new SparringPartner(l,point.south(12));
        int[] count={0};
        t.runAtTickTime(93,()->{
            count[0]=p.fireHits;
            t.assertTrue(boss.move()==RedDragon.Move.AIR_BREATH && boss.getY()>point.getY()+5 && boss.bind(p),"cannot lock airborne dragon");
        });
        t.runAtTickTime(138,()->{
            try{
                t.assertTrue(boss.move()==RedDragon.Move.LOCKED && Math.abs(boss.getY()-point.getY())<.2
                        && !boss.isNoGravity() && p.fireHits==count[0],"interrupted attack still active");
            }finally{boss.discard();p.leave(l);}
            t.succeed();
        });
    }
}
