package com.example.examplemod.light;

import static com.example.examplemod.light.LightMob.Action;
import static com.example.examplemod.light.SunMotion.*;
import static java.lang.Math.*;

/** Wind-up, contact and recovery poses. All angles in degrees, sampled at whole ticks. */
final class AcolyteMotion {
    record Pose(double turn,double lean,double nod,double arm,double across,double spread,
                double free,double open,double step) {
        Pose mix(Pose b,double k){
            double a=1-k;
            return new Pose(turn*a+b.turn*k,lean*a+b.lean*k,nod*a+b.nod*k,arm*a+b.arm*k,
                across*a+b.across*k,spread*a+b.spread*k,free*a+b.free*k,open*a+b.open*k,step*a+b.step*k);
        }
    }
    record Track(Pose wind,Pose hit,int hold,int recovery){}
    static final Pose REST=new Pose(0,0,0,0,0,0,0,0,0);
    private static final Pose MAGE_READY=new Pose(0,0,5,-33,0,6,0,-18,0);
    private static final Pose GUARD_READY=new Pose(0,0,0,-48,0,6,0,-6,0);
    private static final Track STAFF=new Track(
        new Pose(-29,-8,-8,-149,29,-23,-49,-24,11),
        new Pose(34,19,11,-66,-32,3,-24,-45,-23),2,10);
    private static final Track BURST=new Track(
        new Pose(-17,-6,-8,-129,24,21,-73,-15,6),
        new Pose(13,14,7,-86,-12,4,-33,-36,-13),1,6);
    private static final Track WEIGH=new Track(
        new Pose(-13,-12,-23,-107,29,74,-107,-74,10),
        new Pose(20,18,11,-88,-16,8,-82,18,-21),2,8);
    private static final Track CHOP=new Track(
        new Pose(-27,-15,-28,-191,8,12,-153,12,13),
        new Pose(24,31,20,-43,-17,1,-54,18,-26),3,9);
    private static final Track CHAIN=new Track(
        new Pose(-46,-6,-4,-101,81,25,-75,8,13),
        new Pose(28,15,5,-90,-14,4,-54,-36,-20),1,9);
    private static final Track SWEEP=new Track(
        new Pose(-54,6,-6,-87,68,14,-46,11,23),
        new Pose(56,16,6,-78,-70,14,-24,-58,-25),5,19);
    private static final Track RAY=new Track(
        new Pose(-30,-7,-12,-143,21,9,-84,-19,15),
        new Pose(18,17,12,-89,-11,0,-68,22,-21),4,17);
    private static final Track BLESS=new Track(
        new Pose(0,-9,-28,-163,0,24,-163,-24,0),
        new Pose(0,-5,-19,-101,0,76,-101,-76,0),6,23);
    private static final Pose PRAYER=new Pose(0,10,23,-62,-32,-14,-62,14,0);
    private static final Pose PULL=new Pose(-39,-10,-8,-118,25,31,-63,-8,14);
    static Pose sample(Action action,int time){
        Track track=switch(action){
            case STAFF->STAFF; case BURST->BURST; case WEIGH->WEIGH; case CHOP->CHOP; case CHAIN->CHAIN;
            case SWEEP->SWEEP; case RAY->RAY; case BLESS->BLESS;
            default->null;
        };
        if(track==null||time<=0)return REST;
        int dt=time-action.wind;
        if(dt>=track.recovery)return REST;
        int swing=switch(action){case SWEEP->5; case CHOP,STAFF,BLESS->3; default->2;};
        Pose ready=switch(action){case BLESS,RAY,SWEEP->GUARD_READY; default->MAGE_READY;};
        if(action==Action.BLESS&&time<12)return ready.mix(PRAYER,ease(0,9,time));
        if(dt< -swing){
            if(action==Action.BLESS)return PRAYER.mix(track.wind,ease(12,20,time));
            return ready.mix(track.wind,ease(0,action.wind-swing-1,time));
        }
        if(dt<0)return track.wind.mix(track.hit,ease(-swing,0,dt));
        if(action==Action.CHAIN&&dt>1)
            return track.hit.mix(PULL,ease(1,5,dt)).mix(ready,ease(5,9,dt));
        return track.hit.mix(ready,ease(track.hold,track.recovery,dt));
    }
    static double sit(boolean mage,int left){
        return left<=0?0:min(ease(2,mage?16:10,com.example.examplemod.qi.QiCollapse.TICKS-left),ease(0,mage?17:10,left));
    }
}
