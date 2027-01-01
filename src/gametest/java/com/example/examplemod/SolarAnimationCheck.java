package com.example.examplemod.light;

import com.example.examplemod.Config;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.balance.Balance;
import com.example.examplemod.balance.Road;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.stage2.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import static com.example.examplemod.light.Radiance.*;
import static com.example.examplemod.light.LightMob.Action;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class SolarAnimationCheck {
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void defenseVerdict(GameTestHelper t){
        t.runAfterDelay(2,()->{
            var boss=t.spawn(BOSS.get(),2,1,2);
            for(boolean reserve:new boolean[]{false,true}){
                var p=new FakePlayer(t.getLevel(),new GameProfile(UUID.randomUUID(),"SunDefense")){
                    @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
                    // FakePlayer skips ServerPlayer.tick, so vanilla spawn protection never expires.
                    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount){
                        if(net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                            new net.minecraftforge.event.entity.living.LivingAttackEvent(this,source,amount)))return false;
                        float before=getHealth();
                        actuallyHurt(source,amount);
                        return getHealth()<before;
                    }
                };
                p.moveTo(t.absolutePos(new BlockPos(3,1,2)),0,0);
                QiManager.setMaxQi(p,100,true);
                CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(
                    QiDamageRules.SLOT,0,new ItemStack(Road.LEVEL.get()));
                SkillManager.grantSkillDirect(p,"chain_whip");Balance.learn(p);
                if(reserve)Balance.toggleLevel(p,-1);
                var s=Balance.state(p);s.putInt("shield",30);
                t.assertTrue(boss.hit(p,2,20,true),"boss attack rejected");
                int left=reserve?10:20;
                t.assertTrue(QiManager.getQi(p)==100&&s.getInt("shield")==left,"incorrect penetration "+s);
                if(!reserve){
                    t.assertTrue(boss.hit(p,2,0,false),"sweep rejected");
                    int spent=left-s.getInt("shield");
                    int min = Config.playerHurtQiLossMin / 2;
                    int max = Math.max(min, Config.playerHurtQiLossMax / 2);
                    t.assertTrue(spent>=min&&spent<=max,"ordinary strike did not pierce guard: "+spent);
                }
                SunHunt.seal(p);
                for(var id:new String[]{SkillIds.GOAT_HORN,SkillIds.TRIANGLE,SkillIds.FULL_BOWL})
                    t.assertTrue(SkillDisableManager.getDisabledTicks(p,id)==300,"missing seal "+id);
                t.assertTrue(SkillDisableManager.isSkillDisabled(p,"level_guard")!=reserve&&
                    s.getInt("shield")== (reserve?left:0),"wrong level mode sealed");
                t.assertTrue(!com.example.examplemod.stage3.ArmorDisableManager.isArmorDisabled(p),"disabled normal armor");
            }
            boss.discard();t.succeed();
        });
    }
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void pursuit(GameTestHelper t){
        var l=t.getLevel();
        for(int x=2;x<=12;x++)for(int z=2;z<=4;z++){
            t.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            for(int y=1;y<=11;y++)t.setBlock(new BlockPos(x,y,z),Blocks.AIR);
        }
        var boss=t.spawn(BOSS.get(),2,1,3);
        var target=t.spawn(net.minecraft.world.entity.EntityType.COW,12,1,3);
        boss.origin=boss.blockPosition().west(12);
        QiManager.setMaxQi(boss,180,true);
        t.assertTrue(boss.hunt.choose(target,true,false)==Action.RUSH,"no pursuit");
        var start=boss.position();
        boss.begin(Action.RUSH,target);
        for(int i=0;i<45;i++)boss.attack(l,target,Action.RUSH);
        t.assertTrue(boss.distanceTo(target)<3&&boss.released()&&boss.motion()==Action.RUSH,"sweep to thrust");
        t.assertTrue(boss.hunt.choose(target,true,false)==null,"pursuit lockout");
        boss.setPos(start);
        for(int y=1;y<=4;y++)t.setBlock(new BlockPos(7,y,3),Blocks.STONE);
        boss.begin(Action.RUSH,target);
        for(int i=0;i<45;i++)boss.attack(l,target,Action.RUSH);
        t.assertTrue(boss.getX()<target.getX()-4&&l.noCollision(boss),"rush crossed wall");
        boss.setPos(start);
        boss.begin(Action.PLUNGE,target);
        for(int i=0;i<34;i++)boss.attack(l,target,Action.PLUNGE);
        t.assertTrue(boss.getY()>start.y+6&&boss.released()&&boss.isNoGravity(),"missing aerial beam");
        Vec3 mark=boss.mark();
        target.setPos(start);
        for(int i=34;i<56;i++)boss.attack(l,target,Action.PLUNGE);
        t.assertTrue(boss.distanceToSqr(mark)<.05&&!boss.isNoGravity()&&boss.distanceToSqr(boss.center())>256,
            "missed fixed landing outside lamp: "+boss.position()+" vs "+mark);
        t.assertTrue(QiManager.getQi(boss)==136,"wrong plunge cost");
        t.assertTrue(l.getBlockState(t.absolutePos(new BlockPos(7,2,3))).is(Blocks.STONE),"wall destroyed");
        boss.begin(Action.PLUNGE,target);
        for(int i=0;i<20;i++)boss.attack(l,target,Action.PLUNGE);
        boss.collapse();
        t.assertTrue(!boss.isNoGravity()&&boss.motion()==Action.IDLE,"stun left boss flying");
        for(int y=1;y<=4;y++)t.setBlock(new BlockPos(7,y,3),Blocks.AIR);
        boss.discard();target.discard();t.succeed();
    }
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void sealUnderCover(GameTestHelper t){
        var l=t.getLevel();
        for(int x=2;x<=8;x++)for(int z=2;z<=5;z++)for(int y=1;y<=4;y++)
            t.setBlock(new BlockPos(x,y,z),Blocks.AIR);
        var boss=t.spawn(BOSS.get(),2,1,2);
        boss.origin=boss.blockPosition();
        var target=t.spawn(net.minecraft.world.entity.EntityType.COW,7,1,2);
        t.setBlock(new BlockPos(7,0,2),Blocks.STONE);
        for(int i=1;i<=4;i++)t.setBlock(new BlockPos(4,i,2),Blocks.STONE);
        QiManager.setMaxQi(boss,180,true);
        t.assertTrue(!boss.hunt.clear(target),"cover ignored");
        var player=new FakePlayer(l,new GameProfile(UUID.randomUUID(),"Archer"));
        player.setPos(target.position());
        boss.begin(Action.BEAM,target);boss.finish(0);
        boss.hunt.remember(player);
        for(int i=0;i<19;i++)boss.hunt.target(l,player);
        t.assertTrue(boss.hunt.choose(player,false,false)==null,"instant punishment for cover");
        boss.hunt.target(l,player);
        t.assertTrue(boss.hunt.choose(player,false,false)==Action.VERDICT,"no response to a hidden attacker");
        boss.begin(Action.VERDICT,target);
        for(int i=0;i<16;i++)boss.attack(l,target,Action.VERDICT);
        t.assertTrue(boss.hunt.insideSeal(target),"sigil stopped by caster's wall "+boss.mark()+" target "+target.position()
            +" valid "+boss.canAttack(target)+" center "+boss.center()+" clip "+SunArt.clip(boss,boss.mark().add(0,.25,0),target.getBoundingBox().getCenter()));
        var anchor=boss.mark();
        target.setPos(anchor.add(0,0,4));
        for(int i=16;i<48;i++)boss.attack(l,target,Action.VERDICT);
        t.assertTrue(!boss.hunt.insideSeal(target)&&boss.mark().equals(anchor),"sigil chased after lock");
        t.assertTrue(QiManager.getQi(boss)==108,"wrong seal cost");
        target.setPos(anchor.add(0,0,2));
        for(int i=1;i<=3;i++)t.setBlock(new BlockPos(7,i,3),Blocks.STONE);
        t.assertTrue(!boss.hunt.insideSeal(target),"local cover ignored");
        for(int i=1;i<=4;i++){t.setBlock(new BlockPos(7,i,3),Blocks.AIR);t.setBlock(new BlockPos(4,i,2),Blocks.AIR);}
        target.discard();boss.discard();t.succeed();
    }
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void chariotSightlines(GameTestHelper t){
        var lamp=new BlockPos(8,3,8);
        // spellcheck only supplies a floor. Clear previous batches' machinery around the emitter.
        for(var pos:BlockPos.betweenClosed(lamp.offset(-4,0,-4),lamp.offset(4,0,4)))
            t.setBlock(pos.immutable(),Blocks.AIR);
        t.setBlock(lamp,ALTAR.get());
        var boss=t.spawn(BOSS.get(),6,1,6);
        Vec3 c=Vec3.atBottomCenterOf(t.absolutePos(lamp)).add(0,.65,0);
        for(int i=0;i<8;i++){
            Vec3 n=LightMob.radial(i*Math.PI/4,1),end=c.add(n.scale(2.2));
            var from=LightMob.wheelSource(c,n);
            var stop=SunArt.clip(boss,from,end);
            t.assertTrue(stop.distanceTo(end)<.001,"spoke "+i+" hit "+stop+" from "+from+" expected "+end+
                    " on "+boss.level().getBlockState(BlockPos.containing(stop)));
        }
        t.setBlock(lamp.east(2),Blocks.STONE);
        var hit=SunArt.clip(boss,LightMob.wheelSource(c,SunMotion.X),c.add(3,0,0));
        t.assertTrue(Math.abs(hit.distanceTo(c)-1.5)<.01,"solid cover");
        t.setBlock(lamp,Blocks.AIR);t.setBlock(lamp.east(2),Blocks.AIR);
        boss.discard();t.succeed();
    }
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void animationRecovery(GameTestHelper t){
        var boss=t.spawn(BOSS.get(),2,1,2);
        boss.origin=boss.blockPosition();
        var target=t.spawn(net.minecraft.world.entity.EntityType.COW,2,1,5);
        QiManager.setMaxQi(boss,180,true);
        boss.begin(Action.BEAM,target);
        for(int i=0;i<20;i++)boss.attack(t.getLevel(),target,Action.BEAM);
        t.assertTrue(boss.released()&&boss.move()==Action.IDLE&&boss.motion()==Action.BEAM,"lost follow-through");
        t.assertTrue(QiManager.getQi(boss)==148,"beam charge");
        var point=boss.impact();
        boss.setPos(boss.position().add(.2,0,0));
        t.assertTrue(boss.impact().equals(point),"strike moved with caster");
        boss.begin(Action.SUN,target);
        QiManager.setQi(boss,0);
        for(int i=0;i<40;i++)boss.attack(t.getLevel(),target,Action.SUN);
        t.assertTrue(boss.motion()==Action.SUN&&QiManager.getQi(boss)==0,"sun no longer free");
        boss.begin(Action.WHEEL,target);
        boss.collapse();
        t.assertTrue(boss.motion()==Action.IDLE&&boss.stun()==120,"uncancelled wheel");
        boss.discard();target.discard();t.succeed();
    }
    @GameTest(batch="solarMotion",template="spellcheck")
    public static void poseTracks(GameTestHelper test){
        int[] faces={0};
        var tiles=java.util.EnumSet.noneOf(SunMesh.Tile.class);
        SunMesh m=new SunMesh((tile,a,b,c,d,color,alpha)->{
            tiles.add(tile);
            if(!Double.isFinite(a.lengthSqr()+b.lengthSqr()+c.lengthSqr()+d.lengthSqr()+alpha))
                throw new AssertionError("non-finite geometry");
            faces[0]++;
        });
        for(Action action:Action.values()){
            int end=SunMotion.end(action);
            if(action==Action.IDLE)continue;
            if(end==0){
                var eye=new Vec3(0,1.7,0);
                var effects=new AcolyteArts(m,SunMesh.WORLD,new Vec3(-.3,1,.5),eye.add(0,-.7,4));
                for(int tick=0;tick<=action.wind+30;tick++){
                    var pose=AcolyteMotion.sample(action,tick);
                    faces[0]=0;
                    effects.draw(action,tick,tick>=action.wind);
                    if(tick==action.wind)test.assertTrue(faces[0]>0&&pose!=AcolyteMotion.REST,action+" missing impact");
                    if(tick==action.wind+30)test.assertTrue(faces[0]==0&&pose==AcolyteMotion.REST,action+" stale recovery");
                }
                continue;
            }
            var prev=SunMotion.REST;
            for(int i=0;i<=end*2;i++){
                double t=i*.5;
                var pose=SunMotion.sample(action,t);
                test.assertTrue(pose.hand().distanceTo(prev.hand())<.87,action+" discontinuous grip at "+t);
                prev=pose;
                if(i%6!=0&&t!=action.wind)continue;
                var model=new SunKnight(SunMesh.WORLD,action,t,t,true,0,0,0,0,0,0);
                model.body(m);
                faces[0]=0;
                var eye=new Vec3(0,2.5,0);
                new SolarArts(m,model,new Vec3(2,0,3),eye,eye,eye.add(0,-2,12),new Vec3(0,0,9),(from,to)->to).draw();
                test.assertTrue(faces[0]>0&&faces[0]<3000,action+" mesh size "+faces[0]);
            }
            test.assertTrue(prev==SunMotion.REST,action+" no reset");
        }
        test.assertTrue(tiles.size()==SunMesh.Tile.values().length,"unused solar sprites "+tiles);
        test.succeed();
    }
}
