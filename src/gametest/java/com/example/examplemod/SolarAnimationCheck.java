package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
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
        t.assertTrue(QiManager.getQi(boss)==158,"beam charge");
        var point=boss.impact();
        boss.setPos(boss.position().add(.2,0,0));
        t.assertTrue(boss.impact().equals(point),"strike moved with caster");
        boss.begin(Action.SUN,target);
        QiManager.setQi(boss,0);
        for(int i=0;i<40;i++)boss.attack(t.getLevel(),target,Action.SUN);
        t.assertTrue(boss.motion()==Action.SUN&&QiManager.getQi(boss)==0,"sun no longer free");
        boss.begin(Action.WHEEL,target);
        boss.collapse();
        t.assertTrue(boss.motion()==Action.IDLE&&boss.stun()==60,"uncancelled wheel");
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
                new SolarArts(m,model,new Vec3(2,0,3),eye,eye,eye.add(0,-2,12),(from,to)->to).draw();
                test.assertTrue(faces[0]>0&&faces[0]<3000,action+" mesh size "+faces[0]);
            }
            test.assertTrue(prev==SunMotion.REST,action+" no reset");
        }
        test.assertTrue(tiles.size()==SunMesh.Tile.values().length,"unused solar sprites "+tiles);
        test.succeed();
    }
}
