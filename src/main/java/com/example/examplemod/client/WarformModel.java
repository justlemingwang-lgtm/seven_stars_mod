package com.example.examplemod.client;

import com.example.examplemod.disorder.Warform;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.disorder.Warform.Move.*;
import static java.lang.Math.*;

/** Four hollow assemblies. Each assembly uses its own centre of mass as the local pivot. */
final class WarformModel {
    private final RiftMesh m;
    private final boolean fire;
    private final int dark,metal,rim,edge,cloth,shine,core;
    private final int time;
    private double strike,cast,brace,drive,stride,crouch,brake,lunge;
    private static final int[] BOTH={-1,1};

    WarformModel(RiftMesh m,boolean fire,boolean doubleBody,int time){
        this.m=m;this.fire=fire;this.time=time;
        dark=fire?0x452337:doubleBody?0x584a82:0x29334c;
        metal=fire?0x873341:doubleBody?0x9785ce:0x5a7a91;
        rim=fire?0xe1673b:doubleBody?0x8ea7eb:0x94bab8;
        edge=fire?0xffac46:doubleBody?0xe0d8ff:0xeaba79;
        cloth=fire?0xa23632:doubleBody?0x564d97:0x823f57;
        shine=fire?0xff692f:doubleBody?0xcabaff:0x5ceadc;
        core=fire?0xffed90:doubleBody?0xf7e2ff:0xcffff5;
    }
    static double mix(double tick,double start,double end){
        double s=max(0,min(1,(tick-start)/(end-start)));
        return s*s*(3-2*s);
    }
    static double arch(double t,double a,double b,double c,double d){
        return mix(t,a,b)*(1-mix(t,c,d));
    }
    void body(Warform mob,float partial){
        if(mob.part()>=0){
            separate(mob,partial);
            return;
        }
        Warform.Move move=mob.move();
        int f=mob.frame();
        if(move==SPLIT&&f>=5&&f<46)return;
        double fall=move==BROKEN?arch(f,0,7,BROKEN.duration-12,BROKEN.duration):mix(mob.deathTime,0,16);
        if(move==CRASH)fall=arch(f+partial,0,5,CRASH.duration-13,CRASH.duration);
        double gather=move==ASSEMBLE?1-mix(f,6,39):0;
        if(move==SPLIT)gather=f<5?mix(f,0,5)*.13:(1-mix(f,46,52))*.13;
        double overload=move==OVERLOAD?arch(f,0,15,23,40):0;
        double spin=move==SPIN?arch(f,2,11,50,58):0;
        double bow=move==HELM?arch(f,0,6,8,14):0;
        double lift=move==BOOT?arch(f,0,7,31,40):0;
        brace=move==BELL?arch(f,0,9,53,64):0;
        if(move==RAM){
            double t=f+partial;
            crouch=arch(t,0,Warform.RAM_LOCK,Warform.RAM_START-2,Warform.RAM_START+3);
            drive=arch(t,Warform.RAM_START-3,Warform.RAM_START+2,Warform.RAM_END-2,Warform.RAM_END+3);
            brake=arch(t,Warform.RAM_END-2,Warform.RAM_END+1,Warform.RAM_END+3,RAM.duration);
            if(t>=Warform.RAM_LOCK&&t<Warform.RAM_START)
                m.glow(core,0,1.42,.47,.16,.31+.13*cos(t),.18,1);
        }else if(move==DASH){
            double t=f+partial;
            crouch=arch(t,0,7,8,12);
            drive=arch(t,7,12,17,23);
            brake=arch(t,16,20,21,29);
            lunge=arch(t,6,12,16,22);
        }
        cast=move==BRAND?arch(f,0,8,23,36):move==BURST?arch(f,0,12,29,44):overload;
        boolean channel=move==TEMPEST||move==BOLTS||move==CROSS;
        if(channel)cast=arch(f,0,10,move.duration-17,move.duration-2);
        if(move==SLASH)strike=-.76*arch(f,0,5,6,10)+arch(f,6,10,13,18)
                -(mob.echo()?0:.9*arch(f,13,18,19,24));
        stride=sin(mob.walkAnimation.position()*.65)*min(1,mob.walkAnimation.speed()*2.5);
        if(mob.echo())m.scale(.76);
        if(fire)m.scale(.85);
        m.pitch(19*drive+11*crouch-7*brake-8*bow+4*abs(strike));m.roll(6*lift-6*strike-7*crouch+7*brake);
        if(fire){
            if(move==CRASH){
                double charge=arch(f+partial,0,6,CRASH.duration-10,CRASH.duration);
                for(int i=0;i<14;i++){
                    double a=(i*2*Math.PI/14)+time*.13;
                    double height=1.36+.62*sin(2*a+time*.16);
                    m.glow(i%3==0?core:edge,1.27*cos(a),height,1.27*sin(a),.13,.36,.13,.82*charge);
                }
            }
            if(move==CRASH&&f<13){
                double k=(f+partial)/13.;
                for(int i=0;i<14;i++){
                    double angle=i*2.4;
                    m.glow((i&1)==0?edge:core,1.6*k*cos(angle),1.5+sin(angle)*k+1.7*k-2.8*k*k,
                            .41-k*(i%4)*.4,.105,.17,.105,1-k);
                }
            }
            m.at(0,-.26*crouch,0);
            incarnate(fall,move==ASSEMBLE?mix(f,0,30):1);
            m.pop();
            return;
        }
        if(move==OVERLOAD){
            m.push();m.turn(time*8);
            for(int s:BOTH){
                m.at(2.2*s*overload,1.55,0);m.roll(time*9);
                m.glow(0xc294ff,0,0,0,.38,.38,.38,.82);
                m.glow(core,0,0,0,.17,2.1,.17,.7);m.pop();
            }
            m.pop();
        }
        if(mob.storm())stormSurge(channel,cast);
        double breathing=sin(time*.13)*.044;
        for(int i=0;i<4;i++){
            if(i==0&&move==HELM&&f>=8&&f<30)continue;
            double y=switch(i){case 0->2.78;case 1->2.02;case 2->1.13;default->.41;};
            double drift=gather*4.2+fall*1.04+.24*overload*sin(3*i+time*1.7);
            double offset=switch(i){case 0->-.33*brace+.14*bow;case 1->-.22*brace;case 2->.06*brace;default->0;};
            offset-=(switch(i){case 0->.53;case 1->.42;case 2->.26;default->.016;})*(crouch+.63*brake);
            if(channel)offset+=cast*(.47+.093*cos(time*.51+i*2));
            y+=(i<2?breathing:breathing*.48)+offset+gather*(.42+i*.33)+overload*.13*cos(time*i*.77);
            double angle=i*PI/2+gather*1.58+.22;
            m.at(drift*sin(angle),y*(1-fall)+(.41+.09*(i%2))*fall,drift*cos(angle));
            double twist=32*crouch-21*lunge+34*brake;
            m.turn(390*gather+(i==0?0:-28*strike)+overload*17*sin(time+i)+(i==1?twist:i==2?-twist*.68:0));
            m.roll(fall*(i%2==0?62:-47));
            if(i==0){
                m.pitch(26*bow-8*lift+7*brace-15*drive+10*crouch-16*cast);
                helmet();
            }else if(i==1)chest();
            else if(i==2){
                m.turn(move==SPIN?mix(f,4,54)*2160:0);hips();
            }else feet(move==BOOT&&f>=7&&f<36,lift);
            m.pop();
        }
        if(spin>0)DisorderRenderers.spikes(m,1.17,spin*1.85,time,shine);
        if(move==BELL&&f>=9&&f<53)DisorderRenderers.bell(m,1.0,time);
    }
    private void separate(Warform mob,float partial){
        var move=mob.move();
        int i=mob.part();
        double t=mob.frame()+partial;
        double split=move==UNFOLD?mix(t,4,34):move==FUSE?1-mix(t,12,44):1;
        double drop=move==FALLEN?mix(t,0,9):move==FUSE?1-mix(t,0,11):0;
        double bounce=move==FALLEN?.13*arch(t,9,11,11.1,16):0;
        double stun=move==BROKEN?arch(t,0,7,BROKEN.duration-12,BROKEN.duration):0;
        double base=switch(i){case 0->2.78;case 1->2.02;case 2->1.13;default->.41;};
        double size=switch(i){case 0->1.52;case 1->1.06;case 2->1.30;default->1.5;};
        double y=base+(1.12+.075*sin(time*.125+i)-base)*split;
        y=y*(1-drop)+(.43+(i==0?.13:0))*drop+bounce-.42*stun;
        double tilt=0,turn=0,roll=0;
        if(move==RELAY||move==HELM){
            double wind=move==HELM?7:10;
            crouch=arch(t,0,wind-2,wind,wind+3);
            drive=arch(t,wind-2,wind+2,wind+10,wind+14);
            brake=arch(t,wind+10,wind+13,wind+14,wind+15);
            lunge=drive;
            tilt=-21*crouch+32*drive-12*brake;
            roll=(i%2==0?1:-1)*(crouch*11-drive*13);
            if(move==HELM)roll+=720*mix(t,6,28);
            y+=.23*crouch-.21*drive;
            for(int k=0;k<4;k++){
                m.glow(core,(k%2==0?.5:-.5),y+(k/2)*.32,-.67,.05,.061,1.33,drive*.66);
            }
        }else if(move==CLOSE){
            double wind=arch(t,0,10,11,15),hit=arch(t,10,15,18,29);
            switch(i){
                case 0 -> {tilt=-29*wind+48*hit;y+=.3*wind-.24*hit;}
                case 1 -> {strike=-.83*wind+hit;turn=-39*strike;roll=-12*strike;}
                case 2 -> {turn=720*mix(t,6,30);crouch=.84*arch(t,0,9,24,32);roll=16*sin(toRadians(turn));}
                case 3 -> {tilt=25*wind-56*hit;stride=hit*1.5;drive=hit;y+=.42*hit-.33*wind;}
            }
        }else if(move==SPIN){
            turn=2160*mix(t,4,53);
            crouch=arch(t,0,8,49,57);
        }else if(move==BELL)brace=arch(t,0,9,12,19);
        else if(move==BOOT)y+=.56*arch(t,1,8,29,35);
        if(move==FUSE||move==UNFOLD){
            turn=(i%2==0?360:-360)*split;
            double flash=sin(PI*split);
            m.band(y,.72+.48*flash,.04*flash,12,shine,flash*.8);
            for(int s:BOTH)DisorderRenderers.arc(m,new Vec3(0,y,0),new Vec3(s*.76,y+1.52,-.32),
                    time/2+s,.045,0xb89bff,flash);
            if(move==FUSE&&i==0&&t>39)
                DisorderRenderers.arc(m,new Vec3(0,y,0),new Vec3(0,9,0),time/2,.078,0xc9dfff,mix(t,39,49));
        }
        m.at(0,y,0);
        m.scale(1+(size-1)*split*(1-drop));
        m.turn(turn);
        m.pitch(tilt+stun*32-drop*(i==0?72:87)+bounce*36);
        m.roll(roll+stun*16);
        piece(i);
        m.pop();
        if(mob.guarded())DisorderRenderers.bell(m,i==1?.76:.63,time);
        if(mob.reflecting())DisorderRenderers.spikes(m,1.04,i==2?1.63:1.18,time,shine);
    }
    private void stormSurge(boolean channel,double charge){
        m.at(0,1.84,-.44);m.roll(time*(channel?6:2.5));
        for(int i=0;i<8;i++){
            m.glow(i%2==0?0xc489ff:0xaafaff,0,1.18+.42*charge,0,.12,.46,.135,.85);
            m.glow(0xadeaff,0,1.38+.42*charge,0,.058,.27,.071,.93);
            m.roll(45);
        }
        m.pop();
        for(int side:BOTH){
            var start=new net.minecraft.world.phys.Vec3(.29*side,2.89+.43*charge,-.18);
            var end=new net.minecraft.world.phys.Vec3(side*(.89+.39*charge),1.42+.83*charge,.28);
            DisorderRenderers.arc(m,start,end,time/3+side,.033+charge*.036,0xb38cff,.93);
        }
        if(channel){
            m.turn(time*4);m.band(3.8,1.27,.073,12,0xb992ff,.84);m.turn(-time*4);
            DisorderRenderers.arc(m,new net.minecraft.world.phys.Vec3(0,3.32,0),
                    new net.minecraft.world.phys.Vec3(0,7+charge*3,0),time/2,.086,0xa695ff,charge);
        }
    }
    void piece(int i){
        switch(i){
            case 0 -> helmet();
            case 1 -> chest();
            case 2 -> hips();
            default -> feet(false,0);
        }
    }
    private void gem(double x,double y,double z,double s){
        m.at(x,y,z);m.roll(45);
        m.block(1,edge,0,0,0,s*1.42,s*1.42,s*.38);
        m.block(2,dark,0,0,.17*s,s*1.2,s*1.2,s*.45);
        m.glow(shine,0,0,.47*s,s,s,s*.38,1);
        m.glow(core,0,0,.71*s,s*.44,s*.44,s*.24,1);m.pop();
    }
    private void helmet(){
        m.block(2,dark,0,.04,-.045,.74,.58,.63);
        m.block(1,metal,0,.23,-.035,.81,.25,.71);
        m.block(3,rim,0,.36,-.055,.56,.105,.53);
        m.block(1,edge,0,.15,.326,.8,.065,.093);
        // One recessed opening, continuous from cheek to cheek.
        m.block(0,0x000000,0,-.056,.286,.648,.334,.064);
        m.block(1,rim,0,.097,.338,.742,.046,.106);
        m.block(2,metal,0,-.22,.324,.416,.068,.081);
        m.block(1,edge,0,-.263,.33,.344,.029,.086);
        for(int s:BOTH){
            m.at(s*.291,-.13,.276);m.roll(s*-13);
            m.block(2,metal,0,0,0,.193,.293,.218);
            m.block(1,edge,0,-.16,0,.181,.056,.241);m.pop();
            m.block(2,rim,.408*s,.03,-.081,.124,.44,.37);
            m.at(.39*s,.193,-.16);m.roll(-37*s);
            m.block(1,edge,0,.13,0,.176,.33,.151);
            m.block(3,dark,0,.323,.01,.131,.156,.12);m.roll(28*s);
            m.glow(fire?edge:rim,.15*s,.476,.007,.082,.25,.105,1);
            m.pop();
        }
        gem(0,.23,.381,.138);
        m.at(0,.42,-.14);m.pitch(-21);
        m.block(1,edge,0,0,0,.1,.134,.37);
        m.block(5,cloth,0,.019,-.286,.132,.21,.475);
        m.block(3,cloth,0,-.122,-.616,.131,.174,.31);m.pop();
    }
    private void chest(){
        m.block(3,dark,0,-.04,-.068,.855,.762,.558);
        m.block(1,metal,0,.144,.024,1.024,.404,.628);
        m.block(1,edge,0,.337,-.059,.841,.086,.709);
        for(int i=0;i<3;i++){
            double y=-.08-.13*i;
            m.block(2,i%2==0?metal:rim,0,y,.099,.902-.078*i,.164,.45-.034*i);
            m.glow(shine,0,y-.067,.329-.017*i,.448-.061*i,.036,.033,.92);
        }
        for(int s:BOTH){
            m.at(.279*s,.105,.341);m.roll(s*26);
            m.block(1,rim,0,0,0,.503,.22,.133);
            m.block(11,edge,0,.122,.01,.504,.049,.144);m.pop();
            m.at(.608*s,.167-.08*brace,.05+brace*.18);m.roll(s*(13+24*cast+18*abs(strike)-29*brace));
            m.block(2,metal,0,.024,0,.475,.417,.682);
            m.block(1,edge,0,.199,.008,.505,.094,.698);
            m.block(1,rim,0,.296,-.01,.408,.134,.547);
            m.block(3,dark,.117*s,-.193,0,.401,.132,.523);
            gem(0,.026,.371,.132);
            m.pop();
            m.at(s*(.761-.116*brace),.071,0);
            m.turn(-s*52*brace+strike*51);
            m.roll(s*(6+cast*61+18*drive));
            m.pitch(-22-85*cast+s*(stride*16-47*lunge+32*crouch-38*brake)-(s==1?79*abs(strike):0));
            m.block(3,dark,0,-.211,0,.256,.39,.317);
            m.glow(shine,0,-.42,0,.216,.119,.238,1);
            m.at(0,-.469,0);m.pitch(-19-50*brace-15*abs(strike));
            m.block(2,metal,0,-.164,0,.352,.433,.44);
            m.block(1,edge,0,-.296,.005,.377,.095,.462);
            m.block(3,dark,0,-.454,0,.303,.225,.31);
            if(s==1){
                m.at(0,-.464,.012);m.pitch(20+79*abs(strike)+42*lunge-48*crouch+16*brake);blade();m.pop();
            }else if(cast>0){
                m.at(0,-.64,.063);m.roll(time*6);
                m.glow(shine,0,0,0,.27,.27,.27,1);m.glow(core,0,0,.124,.167,.167,.167,1);m.pop();
            }
            m.pop();m.pop();
        }
        gem(0,.024,.398,.29);
        m.at(0,.023,-.4);m.turn(180);gem(0,0,0,.28);m.pop();
    }
    private void blade(){
        m.block(3,dark,0,0,-.164,.128,.129,.856);
        m.block(1,edge,0,0,-.572,.17,.173,.139);
        m.block(2,rim,0,0,.242,.174,.65,.145);
        for(int i=0;i<4;i++){
            double h=.35-.059*i;
            m.block(1,metal,0,.02*i,.47+.339*i,.108,h,.329);
            m.glow(shine,0,-h/2+.02*i,.474+.339*i,.138,.053,.318,1);
            m.block(11,edge,0,h/2+.02*i,.476+.339*i,.132,.036,.315);
        }
        m.glow(core,0,.076,1.724,.089,.081,.223,1);
    }
    private void hips(){
        m.block(3,dark,0,.302,0,.753,.267,.524);
        m.block(1,edge,0,.371,0,.86,.098,.593);
        gem(0,.326,.32,.156);
        for(int s:BOTH){
            m.at(.23*s,.161,.23*s*(crouch-lunge));m.roll(s*(9+12*crouch));m.pitch(-stride*s*19+s*(36*lunge-28*crouch-22*brake));
            m.block(3,metal,0,-.086,0,.32,.497,.398);
            m.block(2,rim,.117*s,-.042,.17,.31,.476,.22);
            m.block(1,edge,.121*s,-.286,.165,.32,.072,.243);
            m.glow(shine,.043*s,-.375,0,.205,.107,.231,1);
            m.pop();
            m.at(.25*s,.196,-.277);m.pitch(13+drive*40);m.roll(8*s);
            m.block(5,cloth,0,-.487,0,.44,1.108,.086);
            m.block(11,edge,0,-1.02,0,.349,.074,.091);m.pop();
        }
        m.block(5,cloth,0,-.027,.333,.213,.456,.062);
        m.block(1,edge,0,-.276,.332,.221,.062,.071);
    }
    private void feet(boolean one,double lift){
        for(int s:BOTH){
            if(s==1&&one)continue;
            m.at((.28+.12*crouch)*s,.052+.105*s*abs(stride)+lift*(s==1?.4:0)+(s==1?.3:.065)*drive,
                    -.13*s*stride+s*(.39*crouch-.54*lunge+.36*brake));
            m.turn(10*s);m.pitch(11*s*stride+drive*s*31-crouch*s*12);
            boot();m.pop();
        }
    }
    void boot(){
        m.block(2,metal,0,.038,0,.378,.539,.415);
        m.block(1,edge,0,.247,.003,.41,.091,.44);
        m.block(3,dark,0,-.186,.096,.414,.219,.637);
        m.block(1,rim,0,-.158,.328,.409,.171,.236);
        m.block(1,edge,0,-.324,.105,.437,.077,.693);
        m.glow(shine,0,-.381,.101,.327,.037,.55,.92);
        gem(0,.093,.219,.13);
    }
    /** A mask, glowing ribs and hooked fingers, swimming in a column of fire. */
    private void incarnate(double fallen,double rise){
        double extent=rise*(1-fallen*.74);
        mantle(fallen,rise);
        m.at(0,1.57*extent+.048*sin(time*.19),0);
        m.turn(-36*strike);
        m.pitch(39*fallen);
        // A broken solar disc behind the hood. Rising cinders escape through the gaps.
        m.at(0,.95,-.52);m.roll(time*1.4);
        for(int i=0;i<16;i++){
            if(i%4!=3)m.glow(i%2==0?core:edge,0,.91,0,.29,.068,.068,.96);
            if(i%2==0)m.glow(shine,0,1.038,0,.079,.254,.083,.93);
            m.roll(22.5);
        }
        m.pop();
        m.block(6,dark,0,.19,0,.61,1.16,.42);
        m.glow(shine,0,.35,.199,.486,.662,.115,1);
        m.glow(core,0,.349,.258,.17,.545,.092,1);
        for(int s:BOTH){
            for(int i=0;i<4;i++){
                m.at((.286-i*.041)*s,.636-.176*i,.216);m.roll(23*s);
                m.block(6,0x4b2636,0,0,0,.423-i*.039,.128,.208);
                m.glow(i==0?core:edge,0,.063,.078,.37-i*.036,.042,.093,1);m.pop();
            }
            m.at(.357*s,.76,.016);m.roll(s*22);
            m.block(5,0x7d2934,0,0,0,.616,.209,.64);
            m.block(11,0xe98243,0,.127,0,.54,.061,.559);m.pop();
            // Cast with both palms. A slash sweeps a long three-tined claw.
            m.at(.547*s,.61,.033);m.turn(strike*68-s*cast*19);
            m.roll(s*(14+cast*40+abs(strike)*24));
            m.pitch(-10+s*stride*17+drive*52-cast*74-(s==1?69*abs(strike):0));
            m.block(6,dark,0,-.247,0,.283,.594,.3);
            m.glow(shine,-s*.148,-.239,.072,.065,.52,.138,1);
            flames(0,-.44,.042,.55,1.33,s+1);
            m.at(0,-.51,0);m.pitch(-27-cast*28);
            m.block(4,rim,0,-.329,0,.286,.626,.318);
            for(int i=0;i<3;i++){
                m.at(0,-.12-.15*i,0);m.roll(17*s);
                m.block(3,dark,0,0,0,.357,.117,.39);
                m.block(1,edge,0,.049,0,.375,.03,.41);m.pop();
            }
            m.glow(core,0,-.59,0,.327,.263,.343,1);
            for(int i=-1;i<=1;i++){
                m.at(i*.174,-.617,.039);m.roll(i*12);m.pitch(-19);
                m.block(6,dark,0,-.197,0,.115,.481,.197);
                m.glow(shine,0,-.261,.116,.072,.354,.087,1);
                m.at(0,-.41,.034);m.pitch(-37);
                m.glow(core,0,-.112,0,.088,.258,.091,1);m.pop();m.pop();
            }
            flames(0,-.82,-.144,.67,.97,s+2);
            m.pop();m.pop();
            m.at(.181*s,-.43,-.015);m.roll(8*s);m.pitch(stride*20*s+drive*29*s);
            m.block(4,0xa73635,0,-.269,0,.33,.615,.387);
            m.glow(edge,0,-.661,0,.237,.462,.288,1);
            flames(0,-1.032,.143,.586,1.287,2+s);m.pop();
        }
        // Charred skirt shreds with a moving ember fringe.
        m.block(5,dark,0,-.235,0,.72,.18,.575);
        for(int i=0;i<10;i++){
            m.push();m.turn(36*i);
            m.at(0,-.315,.321);m.pitch(-13-7*cos(time*.22+i));
            double len=.43+.229*((i*13)%4);
            m.block(6,i%2==0?cloth:metal,0,-len*.5,0,.218,len,.071);
            m.glow(shine,0,-len,0,.186,.096,.076,.99);
            flames(0,-len-.099,.051,.219,.48,i);
            m.pop();m.pop();
        }
        // Hollow dark face with three suspended streaks, under a swept-back hood of fire.
        m.at(0,1.045,.109);m.pitch(8-6*cast);
        m.block(5,0x752735,0,.088,-.191,.62,.647,.566);
        m.block(6,0x2e1c32,0,-.038,.083,.503,.561,.323);
        m.block(4,rim,0,.32,-.128,.52,.277,.463);
        m.glow(core,0,.115,.257,.059,.266,.062,1);
        m.glow(shine,0,-.162,.251,.059,.163,.038,1);
        for(int s:BOTH){
            m.at(s*.304,.054,.071);m.roll(s*-14);
            m.block(5,metal,0,0,0,.125,.645,.491);
            m.glow(edge,0,.079,.235,.127,.593,.068,1);
            flames(0,-.033,0,.303,.82,s+1);m.pop();
            m.at(s*.136,.011,.266);m.roll(21*s);
            m.glow(core,0,0,0,.167,.079,.055,1);
            m.glow(shine,s*.033,-.117,-.012,.054,.154,.044,1);m.pop();
            m.at(.204*s,.25,.151);m.roll(28*s);
            m.glow(shine,0,0,0,.52,.129,.217,1);
            m.glow(core,0,-.031,.109,.501,.046,.053,1);m.pop();
        }
        flames(0,.237,-.089,.74,1.02,7);m.pop();
        m.pop();
    }
    private void mantle(double fallen,double rise){
        m.push();m.turn(time*1.8);
        for(int i=0;i<10;i++){
            double n=sin(i*3.62+time*.29);
            m.at(0,.11,.48+n*.04);
            flames(0,0,0,.49,(1.1+n*.35)*(1-fallen*.4)*rise,i);
            m.pop();m.turn(36);
        }
        m.pop();
        m.at(0,1.82*(1-fallen),-.374);m.roll(sin(time*.1)*6);
        for(int i=-4;i<=4;i++){
            double height=rise*(2.64+.35*cos(time*.34+i*7)-abs(i)*.13);
            double y=-1.17+abs(i)*.193+.075*sin(time*.35+i);
            m.at(i*.189,y,-.105+.017*i*i);m.turn(-11*i);m.roll(-i*1.9);
            flames(0,0,0,.45,height,i+5);
            m.at(0,0,-.059);m.veil(7+((i+time/2+4)%4),i%2==0?edge:0xe54b27,.284,height*.84,.94);m.pop();
            m.pop();
        }
        m.pop();
        for(int i=0;i<14;i++){
            double angle=i*2.4+time*.05,y=((time+9*i)%32)*.11;
            m.glow(i%3==0?core:shine,sin(angle)*.92,y,cos(angle)*.92,.043,.088,.05,rise*(1-y/4));
        }
    }
    private void flames(double x,double y,double z,double width,double h,int seed){
        if(h<=.05)return;
        int t=(time/2+seed)%4;
        m.at(x,y,z);m.veil(7+t,shine,width,h,.95);
        m.at(.025,0,.045);m.veil(7+(t+3)%4,edge,width*.72,h*.78,1);m.pop();
        m.at(-.038,0,.065);m.veil(7+(t+2)%4,core,width*.48,h*.54,1);m.pop();
        m.turn(90);m.veil(7+(t+1)%4,shine,width*.73,h*.89,.96);m.pop();
    }
}
