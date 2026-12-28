package com.example.examplemod.light;

import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.light.SunMotion.*;
import static com.example.examplemod.light.SunMesh.*;
import static com.example.examplemod.light.LightMob.Action;
import static java.lang.Math.*;

/** A segmented suit of armour, not a player rig. IK is evaluated after blending the key poses. */
final class SunKnight {
    final Axes base;
    final Action action;
    final double t,age,stagger,death,walk,stride,look,recoil;
    final boolean dark;
    final int metal,jewel,cloth;
    final Key pose;

    SunKnight(Axes base,Action action,double time,double age,boolean eclipse,double stagger,double death,
              double walk,double stride,double look,double recoil){
        this.base=base;this.action=action;this.t=time;this.age=age;
        dark=eclipse&&(action!=Action.PHASE||time>=58);
        metal=dark?0x584054:0xf0b855;
        jewel=dark?0xff5930:AZURE;
        cloth=dark?0x492450:CRIMSON;
        this.stagger=stagger;this.death=death;this.stride=stride;this.walk=walk;
        this.look=look;this.recoil=recoil;
        pose=sample(action,time).mix(KNEEL,max(stagger,ease(0,9,death)));
    }
    private Vec3 local(Vec3 p){return base.offset(p.x,p.y,p.z);}
    private double lift(){
        return switch(action){
            case PHASE->.91*bell(t,25,54,80);
            case SUN->.38*bell(t,19,42,64);
            case WHEEL->.42*ease(11,21,t)*(1-ease(138,148,t));
            default->0;
        };
    }
    Vec3 hand(){
        return local(pose.hand()).add(0,lift(),0);
    }
    Vec3 shaft(){return local(pose.shaft());}
    Vec3 crown(){
        // Follow the neck rather than leaving the halo at the original standing height.
        double dip=sin(toRadians(pose.lean()));
        return base.offset(0,pose.height()+1.28+lift()-.31*dip*dip,
                           pose.advance()+.89*dip-.57);
    }
    private Vec3 support(){
        if(action==Action.SLAM||action==Action.BEAM){
            double blend=action==Action.SLAM?ease(1,8,t)*(1-ease(42,49,t)):ease(2,8,t)*(1-ease(34,44,t));
            double grip=action==Action.SLAM?.4:.68;
            return pose.other().lerp(pose.hand().add(pose.shaft().scale(grip)),blend);
        }
        return pose.other();
    }
    void body(SunMesh m){
        double fade=ease(10,20,death),rise=lift()-fade*1.92;
        double breath=sin(age*.115)*.024;
        double gait=(action==Action.IDLE?1:0)*(1-stagger)*min(1,stride*2.5);
        double twist=pose.turn()+sin(walk)*gait*12;
        double pitch=pose.lean()+recoil*8+fade*28;
        Axes torso=base.turn(twist,pitch),pelvis=base.turn(twist*.42,0);
        Vec3 hip=base.offset(0,rise+pose.height()+breath-abs(sin(walk))*gait*.075,pose.advance());
        Vec3 shoulder=torso.at(hip,0,.83,0);
        Vec3 head=torso.at(hip,0,1.24,.016);
        // Skirt plates swing separately from the chest. The trailing panels follow the turn.
        for(int s:new int[]{-1,1}){
            Vec3 kneeRoot=pelvis.at(hip,.206*s,0,0);
            double step=sin(walk)*gait*s;
            double heel=max(0,cos(walk)*s)*gait*.21;
            Vec3 ankle=base.offset((.24+pose.step()*.32)*s,rise+.13+heel+.18*lift(),
                (pose.step()+.096+lift()*.26)*s+step*.47);
            Vec3 knee=joint(kneeRoot,ankle,base.offset(.21*s,0,1),.64);
            limb(m,kneeRoot,knee,.315,INK);
            limb(m,knee,ankle,.316,metal);
            m.box(pelvis,knee,.365,.26,.366,COPPER);
            m.box(pelvis,pelvis.at(knee,0,0,.19),.198,.19,.045,PALE);
            m.box(base,base.at(ankle,0,.003,.069),.334,.25,.509,INK);
            m.box(base,base.at(ankle,0,.065,.16),.357,.17,.34,metal);
            var skirt=pelvis.turn(0,-13+step*20);
            m.tapered(skirt,skirt.at(hip,s*.36,-.15,0),.18,.49,.49,.85,metal,1);
            Vec3 fold=torso.at(shoulder,s*.22,.038,-.29);
            for(int k=0;k<5;k++){
                double sway=sin(age*.16-.73*k+s*.4);
                double flare=.1+abs(twist)/260+.18*lift()+.12*gait;
                Vec3 trail=fold.add(base.offset(.052*s+.05*sway,-.34+flare*.16,-flare-.054*sway));
                m.ribbon(Tile.BROCADE,trail,fold,pelvis.x().scale(.222),shade(cloth,1-.076*k),1);
                m.strip(fold.add(pelvis.x().scale(.22*s)),trail.add(pelvis.x().scale(.22*s)),pelvis.x().scale(.023),GOLD,1);
                if(k==4)m.strip(trail,trail.add(0,-.072,0),pelvis.x().scale(.236),GOLD,1);
                fold=trail;
            }
        }
        m.box(pelvis,hip,.805,.229,.541,INK);
        m.box(pelvis,pelvis.at(hip,0,0,.277),.22,.22,.082,GOLD);
        m.tapered(torso,torso.at(hip,0,.52,0),.69,.82,.47,1.25,metal,1);
        for(int i=0;i<3;i++){
            m.box(torso,torso.at(hip,0,.227+i*.126,.024),.72+.041*i,.082,.529+i*.026,i==0?COPPER:0x9a5033);
        }
        for(int s:new int[]{-1,1}){
            var a=torso.at(hip,0,.43,.34);var b=torso.at(hip,s*.405,.8,.32);
            m.strip(a,b,torso.y().scale(.084),GOLD,1);
            m.strip(a.add(torso.z().scale(.007)),b.add(torso.z().scale(.007)),torso.y().scale(.038),PALE,1);
        }
        Vec3 heart=torso.at(hip,0,.656,.355);
        m.kite(heart,torso.x().scale(.218),torso.y().scale(.246),INK,1);
        m.kite(heart.add(torso.z().scale(.008)),torso.x().scale(.139),torso.y().scale(.179),jewel,1);
        m.box(torso,torso.at(hip,0,.948,0),.623,.185,.53,cloth);

        double nod=action==Action.SLAM?-28*bell(t,7,19,24):action==Action.WHEEL?-32*bell(t,5,19,50):
            action==Action.SUN?-18*bell(t,18,42,62):0;
        var face=base.turn(twist*.37+look,pitch*.54+nod+22*stagger+8*recoil);
        helmet(m,head,face);
        for(int s:new int[]{-1,1}){
            Vec3 arm=torso.at(shoulder,s*.505,0,0);
            Vec3 palm=s<0?hand():local(support()).add(0,lift(),0);
            if(s>0)palm=palm.add(base.offset(0,.06*gait,-sin(walk)*gait*.47));
            palm=palm.add(0,-fade*1.92,0);
            Vec3 elbow=joint(arm,palm,torso.offset(.76*s,-.86,-.56),.589);
            limb(m,arm,elbow,.275,INK);
            limb(m,elbow,palm,.306,metal);
            m.box(torso,elbow,.298,.285,.29,COPPER);
            var gauntlet=along(palm.subtract(elbow),torso.x());
            m.box(gauntlet,elbow.lerp(palm,.74),.321,.09,.33,PALE);
            m.box(base,palm,.267,.273,.288,0x543139);
            m.box(base,base.at(palm,.129*s,0,0),.04,.2,.22,GOLD);
            m.tapered(torso,arm.add(torso.x().scale(s*.045)),.477,.378,.614,.7,metal,1);
            m.box(torso,torso.at(arm,s*.052,-.105,0),.496,.088,.64,GOLD);
            for(int k=0;k<3;k++){
                var spike=along(torso.offset(.8*s,1,-.24),torso.z());
                m.cross(Tile.PLUME,torso.at(arm,s*(.155+.038*k),.162+.04*k,.17-k*.17),
                    spike,.26,.34+.105*k,k==1?GOLD:PALE,1);
            }
        }
        boolean detached=action==Action.RETURN&&t>=22&&t<58||action==Action.WHEEL&&t>=13&&t<179;
        if(!detached){
            double scale=action==Action.SUN?1-ease(7,15,t)+ease(56,69,t):1;
            m.lance(hand().add(0,-fade*1.92,0),shaft(),base.x(),scale*(1-fade),jewel,1);
        }
    }
    private void limb(SunMesh m,Vec3 a,Vec3 b,double size,int tint){
        var orientation=along(b.subtract(a),base.x());
        m.tapered(orientation,a.lerp(b,.5),size,a.distanceTo(b)+.034,size,.83,tint,1);
    }
    private void helmet(SunMesh m,Vec3 head,Axes h){
        m.box(h,head,.619,.64,.58,INK);
        m.box(h,h.at(head,0,.21,0),.696,.21,.638,metal);
        m.box(h,h.at(head,0,.285,-.02),.59,.127,.542,PALE);
        for(int s:new int[]{-1,1}){
            m.box(h,h.at(head,.287*s,-.061,.132),.135,.442,.397,metal);
            m.box(h,h.at(head,.137*s,.008,.304),.172,.059,.036,dark?EMBER:AZURE);
            m.box(h,h.at(head,.156*s,.012,.325),.067,.039,.017,HOT);
            for(int i=0;i<3;i++){
                var horn=along(h.offset(.32*s,1,-.44),h.x());
                m.cross(Tile.PLUME,h.at(head,s*(.257+.054*i),.33-i*.04,.199-i*.185),
                    horn,.26,.45-.062*i,i==0?PALE:GOLD,1);
            }
            if(dark)m.ray(h.at(head,s*.105,-.04,.302),h.at(head,s*.217,-.235,.302),.042,EMBER,1);
        }
        m.kite(h.at(head,0,.177,.342),h.x().scale(.111),h.y().scale(.175),jewel,1);
        if(!dark){
            double remove=action==Action.PHASE?ease(33,53,t):0;
            Vec3 mask=h.at(head,0,-.114,.327).lerp(local(pose.other()).add(0,lift(),0),remove);
            m.tapered(h,mask,.223,.269,.104,1.86,GOLD,1);
            m.box(h,h.at(mask,0,.145,.03),.076,.212,.089,PALE);
            for(int i=-1;i<=1;i++)m.box(h,h.at(mask,i*.074,-.024,.063),.024,.158,.026,INK);
        }
    }
}
