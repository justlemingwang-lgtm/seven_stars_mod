package com.example.examplemod.light;

import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.example.examplemod.light.LightMob.Action;

/** Body coordinates are in blocks. +Z faces the locked target. Attack keys are in server ticks. */
final class SunMotion {
    static final Vec3 X=new Vec3(1,0,0), Y=new Vec3(0,1,0), Z=new Vec3(0,0,1);
    static double unit(double n){return max(0,min(1,n));}
    static double ease(double from,double to,double t){
        double x=unit((t-from)/(to-from));
        return x*x*(3-2*x);
    }
    static double bell(double t,double start,double peak,double end){
        return ease(start,peak,t)*(1-ease(peak,end,t));
    }
    static Vec3 dir(double yaw,double pitch){
        double a=toRadians(yaw),b=toRadians(pitch);
        return new Vec3(sin(a)*cos(b),sin(b),cos(a)*cos(b));
    }
    // Hips and shoulders turn separately. A hand tracks the haft in two-handed poses.
    record Key(double time,double height,double advance,double lean,double turn,
               Vec3 hand,double yaw,double pitch,Vec3 offhand,double grip,double step) {
        Key mix(Key b,double t){
            double s=1-t;
            return new Key(time*s+b.time*t,height*s+b.height*t,advance*s+b.advance*t,
                lean*s+b.lean*t,turn*s+b.turn*t,hand.lerp(b.hand,t),yaw*s+b.yaw*t,
                pitch*s+b.pitch*t,offhand.lerp(b.offhand,t),grip*s+b.grip*t,step*s+b.step*t);
        }
        Vec3 shaft(){return dir(yaw,pitch);}
        Vec3 tip(){return hand.add(shaft().scale(2.4));}
        Vec3 other(){return grip>0?offhand.lerp(hand.add(shaft().scale(.69)),grip):offhand;}
    }
    private static Key key(int t,double height,double forward,double lean,double twist,
                           double x,double y,double z,double yaw,double pitch,
                           double lx,double ly,double lz,double grip,double step){
        return new Key(t,height,forward,lean,twist,new Vec3(x,y,z),yaw,pitch,new Vec3(lx,ly,lz),grip,step);
    }
    static final Key REST=key(0,1.29,0,0,0, -.76,1.47,.29, -26,70, .57,1.25,.22,0,0);
    private static final Key[] THRUST={REST,
        key(8,1.1,-.14,12,-30, -.64,1.67,-.54, 19,9, .18,1.68,.52,.45,.19),
        key(14,1.01,-.26,16,-47, -.46,1.66,-.81, 12,-3, .08,1.6,.26,.85,.31),
        key(17,1.05,.37,24,36, -.12,1.55,1.53, 2,-9, .96,1.56,-.19,0,.62),
        key(20,1.07,.32,20,28, -.19,1.53,1.38, 4,-9, .91,1.4,-.21,0,.61),
        key(27,1.04,-.09,8,-55, -1.09,1.8,.18, -93,8, .19,2,.56,0,.26),
        key(32,1.14,.15,11,10, -.36,1.53,.99, 3,-3, .8,1.64,.17,0,.44),
        key(36,1.18,.18,7,77, .82,1.26,.79, 104,2, .62,2.02,-.16,0,.38),
        key(43,1.2,.06,5,32, -.04,1.25,.77, 44,31, .76,1.67,.23,0,.24)};
    private static final Key[] SLAM={REST,
        key(8,1.17,-.13,-10,-28, -.54,2.36,.22, 32,63, .22,2.54,.52,.42,.18),
        key(17,1.36,-.17,-18,-19, -.38,2.94,-.42, 45,79, .38,2.96,.28,.03,.2),
        key(21,1.34,-.18,-21,-13, -.3,2.95,-.6, 0,118, .22,2.8,-.12,0,.31),
        key(24,.89,.32,46,12, -.17,1.09,1.13, 0,-26, .17,.9,1.35,.47,.54),
        key(30,.83,.31,49,15, -.12,1.01,1.1, 0,-24, .24,.74,1.38,.52,.57),
        key(42,.96,.27,32,3, -.27,1.34,.98, -2,-31, .29,1.1,1.17,.4,.44),
        key(48,1.29,-.14,-11,-21, -.74,1.94,.14, -19,46, .62,1.57,.27,0,.17)};
    private static final Key[] BEAM={REST,
        key(8,1.17,-.09,-5,-31, -.65,1.86,-.3, 64,12, .37,1.9,.61,.4,.21),
        key(16,1.16,-.17,3,-46, -.47,2.07,-.58, 18,-5, .01,2.02,.44,.74,.36),
        key(20,1.11,.05,13,-9, -.36,2.02,.34, 9,-6, .06,1.95,.91,.45,.47),
        key(23,1.03,-.21,-10,-25, -.58,1.9,-.14, 14,1, .2,1.92,.66,.66,.47),
        key(34,1.17,-.05,3,-15, -.51,1.83,.28, 15,-4, .12,1.71,.78,.4,.32)};
    private static final Key[] RETURN={REST,
        key(10,1.2,-.12,-7,-53, -.61,2.42,-.71, 23,-4, .12,2.03,.85,0,.26),
        key(18,1.11,-.24,-15,-66, -.45,2.41,-1.18, 11,-6, -.17,1.9,.63,0,.4),
        key(22,1.13,.22,24,31, -.13,2.19,1.36, 2,-8, .86,1.43,-.16,0,.57),
        key(29,1.07,.28,31,47, .36,1.29,1.29, 1,0, .82,1.31,-.25,0,.54),
        key(42,1.23,.08,6,18, -.65,1.37,.38, 0,0, .6,1.56,.29,0,.23),
        key(54,1.19,.1,9,33, -.12,1.98,1.24, 3,6, .81,1.37,-.22,0,.4),
        key(58,1.17,.1,7,28, -.17,2.02,1.21, 5,8, .79,1.5,-.11,0,.4),
        key(63,1.08,-.15,-11,-42, -.83,1.94,-.55, 33,23, .26,1.73,.75,.34,.33)};
    private static final Key[] WHEEL={REST,
        key(8,.94,-.2,25,-38, -.91,1.17,-.52, -28,25, .24,1.92,.65,0,.36),
        key(13,1.38,.07,-8,14, -.28,3.14,.31, 5,83, .91,1.9,-.07,0,.2),
        key(26,1.27,0,-10,0, -.91,2.64,.07,-5,80, .91,2.64,.07,0,.11),
        key(45,1.24,0,3,0, -.19,2.16,.72, 0,80, .19,2.16,.72,0,.13),
        key(48,1.15,0,5,0, -1.42,2.16,.08, 0,80, 1.42,2.16,.08,0,.18),
        key(100,1.31,0,-8,46, -1.02,2.65,.62, 0,80, 1.07,1.96,-.6,0,.22),
        key(128,1.29,0,-11,-25, -.58,3.06,-.25, 0,80, .85,1.76,.39,0,.21),
        key(145,1.38,0,-17,0, -.21,3.18,.11, 0,85, .21,3.18,.11,0,.07),
        key(148,.78,.25,38,0, -.27,.54,1.06, 0,85, .27,.54,1.06,0,.6),
        key(169,.75,.22,34,-18, -.41,1.52,.81, -6,87, .36,.63,.85,0,.59),
        key(179,.96,.12,19,-18, -.56,1.86,.67, -4,89, .19,1.35,.7,0,.45),
        key(184,1.34,-.12,-14,-32, -.82,2.63,.09, -15,76, .58,1.78,.54,0,.21)};
    private static final Key[] RAIN={REST,
        key(12,1.12,0,16,-32, -.84,1.2,.17, -18,71, -.13,1.87,.66,0,.2),
        key(24,1.34,0,-12,-26, -.91,1.47,-.31, -15,78, .66,3.07,.48,0,.18),
        key(30,1.07,.2,31,17, -.9,1.2,.17, -24,68, .28,.99,1.06,0,.4),
        key(48,1.27,-.07,-10,18, -.79,2.74,.43, -5,80, .92,2.23,.36,0,.25),
        key(54,.98,.13,21,18, -.61,1.09,.68, -11,79, .92,1.24,.61,0,.32),
        key(63,1.03,.17,20,17, -.61,1.09,.68, -11,79, .88,1.29,.52,0,.32)};
    private static final Key[] SUN={REST,
        key(13,1.05,0,14,0, -.11,1.72,.63,0,90, .13,1.81,.65,0,0),
        key(28,1.16,0,-7,0, -.24,2.11,.73,0,90, .24,2.11,.73,0,0),
        key(40,1.36,0,-16,0, -1.27,2.64,.13,0,90, 1.27,2.64,.13,0,.07),
        key(58,1.31,0,-9,0, -1.38,2.2,.11,0,90, 1.38,2.2,.11,0,.14)};
    private static final Key[] WALL={REST,
        key(20,1.08,-.11,7,47, -.14,1.87,.79, 68,26, .51,2.23,.31,0,.28),
        key(34,1.29,-.17,-9,-50, -.95,2.46,-.45, -53,14, .11,1.99,.81,0,.41),
        key(40,1.09,.23,14,41, .28,1.76,1.04, 64,0, .89,1.86,-.19,0,.54),
        key(49,1.15,.08,8,24, -.31,1.58,.64, 24,35, .86,1.57,.04,0,.3)};
    private static final Key[] PHASE={REST,
        key(14,.82,.19,39,-15, -.76,1.08,.54, -10,90, .28,1.87,.74,0,.52),
        key(34,1.24,.04,11,-5, -.76,1.13,.48, -10,90, .12,2.63,.43,0,.16),
        key(52,1.32,0,-7,0, -.76,1.13,.48, -10,90, .27,2.67,.92,0,.08),
        key(58,1.39,0,-19,0, -1.19,2.22,.21,-12,90, 1.38,2.45,.27,0,.25),
        key(74,1.32,0,-7,0, -1.13,2.52,.13,-13,77, 1.12,2.27,.19,0,.29),
        key(80,1.01,0,16,0, -.74,1.31,.39,-16,65, .84,1.17,.61,0,.37)};
    private static final Key[] RUSH={REST,
        key(8,1,-.21,21,-48, -.92,1.26,-.52,-128,12, .21,1.84,.72,0,.33),
        key(12,.94,.27,34,-36, -.97,1.17,-.3,-112,6, .18,1.69,.94,0,.46),
        key(19,1.06,.19,29,-52, -1.08,1.42,-.17,-99,5, .31,1.79,.79,0,-.34),
        key(25,1.02,.12,20,-62, -1.23,1.61,.04,-94,2, .36,1.91,.83,0,.36),
        key(29,1.12,.26,16,16, -.32,1.64,1.18,8,-4, .85,1.68,-.24,0,.43),
        key(32,1.08,.16,15,68, .73,1.28,.82,91,3, .81,1.88,-.37,0,.29),
        key(38,1.02,-.23,12,-44, -.63,1.58,-.72,12,4, .17,1.59,.42,.78,.32),
        key(42,.98,-.29,13,-47, -.63,1.55,-.86,12,4, .12,1.58,.39,.88,.36),
        key(45,1.04,.4,26,33, -.1,1.52,1.51,1,-7, .98,1.55,-.21,0,.6),
        key(50,1.04,.31,25,34, -.12,1.45,1.28,5,-9, .94,1.46,-.12,0,.53),
        key(60,1.19,.07,13,6, -.6,1.52,.59,-19,27, .63,1.35,.21,0,.18)};
    private static final Key[] PLUNGE={REST,
        key(10,.81,-.09,36,-33, -.79,1.07,.38,-32,65, .35,.55,.63,0,.45),
        key(16,1.32,.09,-17,20, -.97,2.86,.26,-14,71, .92,1.62,-.41,0,-.24),
        key(23,1.15,.11,16,-31, -.49,1.93,.19,18,-22, .14,1.66,.82,.71,.36),
        key(31,1.06,.08,21,-39, -.58,1.91,-.12,17,-26, .16,1.63,.63,.86,.37),
        key(34,1.11,.34,29,13, -.27,1.61,1.04,5,-28, .25,1.48,1.34,.72,.51),
        key(39,1.23,-.08,-8,-18, -.71,2.12,.19,-8,9, .65,1.75,.39,0,.21),
        key(45,1.18,.22,34,-22, -.43,2.37,.92,4,-63, .17,1.81,1.07,.89,-.27),
        key(53,1.06,.23,41,8, -.24,2.31,.98,0,-78, .14,1.74,1.17,.93,.32),
        key(56,.76,.27,53,14, -.16,1.13,1.14,0,-69, .11,.68,1.34,.7,.54),
        key(64,.79,.19,47,10, -.21,1.15,1.14,0,-71, .12,.72,1.38,.8,.54),
        key(73,1.11,-.17,-7,-16, -.68,1.91,.53,-8,-13, .5,1.53,.8,0,.2)};
    private static final Key[] VERDICT={REST,
        key(9,1.09,0,16,14, -.17,1.55,.64,0,90, .17,1.93,.71,.42,.19),
        key(16,1.31,0,-16,-3, -.08,2.79,.56,0,90, .08,2.57,.6,0,.07),
        key(30,1.26,0,-9,-27, -.84,2.88,.19,-14,82, .73,2.56,.64,0,.17),
        key(44,1.22,-.07,4,-42, -1.04,2.81,.01,-36,92, .27,2.21,1.11,0,.35),
        key(48,.96,.18,29,19, -.34,1.21,.96,-4,86, .78,1.06,.87,0,.49),
        key(57,.95,.21,32,16, -.37,1.12,.95,-4,86, .79,1.02,.81,0,.49),
        key(68,1.23,.02,5,-7, -.59,1.4,.45,-14,83, .79,1.53,.58,0,.15)};
    static final Key KNEEL=key(0,.69,.15,36,-16, -.75,1.13,.54, -6,88, .36,.22,.89,0,.57);
    static int end(Action action){
        return switch(action){
            case THRUST->52; case SLAM->56; case BEAM->46; case RETURN->80;
            case WHEEL->196; case SUN->70; case WALL->188; case RAIN->82; case PHASE->92;
            case RUSH->66; case PLUNGE->84; case VERDICT->80;
            default->0;
        };
    }
    static Key sample(Action action,double time){
        Key[] keys=switch(action){
            case THRUST->THRUST; case SLAM->SLAM; case BEAM->BEAM; case RETURN->RETURN;
            case WHEEL->WHEEL; case SUN->SUN; case WALL->WALL; case RAIN->RAIN; case PHASE->PHASE;
            case RUSH->RUSH; case PLUNGE->PLUNGE; case VERDICT->VERDICT;
            default->null;
        };
        if(keys==null||time<=0||time>=end(action))return REST;
        double t=time;
        if(action==Action.WALL&&time>49&&time<130){
            t=22+(time-49)%27;
            if(t<=34)return WALL[4].mix(WALL[2],ease(22,34,t));
        }
        Key prev=keys[0];
        for(int i=1;i<keys.length;i++){
            Key next=keys[i];
            if(t<=next.time)return prev.mix(next,ease(prev.time,next.time,t));
            prev=next;
        }
        return prev.mix(REST,ease(action==Action.WALL?130:prev.time,end(action),time));
    }
    /** Two-link solve; bend pole keeps the knees forward and elbows outside the ribcage. */
    static Vec3 joint(Vec3 start,Vec3 end,Vec3 pole,double bone){
        Vec3 axis=end.subtract(start).normalize();
        Vec3 bend=pole.subtract(axis.scale(axis.dot(pole))).normalize();
        return start.lerp(end,.5).add(bend.scale(sqrt(max(0,bone*bone-start.distanceToSqr(end)*.25))));
    }
}
