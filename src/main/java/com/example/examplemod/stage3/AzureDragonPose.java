package com.example.examplemod.stage3;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.example.examplemod.stage3.Stage3Constants.*;

/** Shared by multipart hitboxes and rendering. Coordinates are tenths of a block, +Y down, -Z forward. */
public final class AzureDragonPose {
    public static final double MOUTH_HEIGHT = 2.4;
    public static final double MOUTH_REACH = 4.5;
    public static final double TAIL_MIN_DOT = -0.2;
    public static final double TAIL_ARC = Math.acos(TAIL_MIN_DOT);

    public static final class Bone {
        public float x, y, z, pitch, yaw, roll;
        public float length = 1;

        private void set(double x, double y, double z, double pitch, double yaw, double roll) {
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
            this.pitch = (float) pitch;
            this.yaw = (float) yaw;
            this.roll = (float) roll;
        }
    }

    // Spinal bones use absolute transforms in root space. Limb rotations are added to their bind pose.
    public final Map<String, Bone> spine = new LinkedHashMap<>();
    public final Map<String, Bone> joints = new LinkedHashMap<>();
    public final Bone head = new Bone();
    private final Bone[] trunk = new Bone[16];
    private final Bone[] neck = new Bone[4];
    private final Bone[] points = new Bone[21];
    private final Bone jaw = joint("jaw");
    private final Bone beard = joint("beard");
    private final Side left = new Side("left", 1);
    private final Side right = new Side("right", -1);

    public AzureDragonPose() {
        String[] body = {"chest", "ribs", "body", "waist", "hips"};
        for (int i = 0; i < trunk.length; i++) {
            spine.put(i < 5 ? body[i] : "tail_" + (i-4), trunk[i] = new Bone());
        }
        for (int i = 0; i < neck.length; i++) {
            spine.put(i == 0 ? "neck" : "neck_" + (i+1), neck[i] = new Bone());
        }
        spine.put("head", head);
        for (int i = 0; i < points.length; i++) points[i] = new Bone();
    }

    private Bone joint(String name) {
        Bone result = new Bone();
        joints.put(name, result);
        return result;
    }

    private final class Side {
        final int sign;
        final Bone front, shin, wrist, sword, back, hock, wing, whisker, curl;

        Side(String name, int sign) {
            this.sign = sign;
            front = joint("front_" + name + "_leg");
            shin = joint("front_" + name + "_shin");
            wrist = joint("front_" + name + "_paw");
            sword = joint(name + "_sword");
            back = joint("back_" + name + "_leg");
            hock = joint("back_" + name + "_shin");
            wing = joint(name + "_wing");
            whisker = joint(name + "_whisker");
            curl = joint(name + "_curl_2");
        }

        void update(double cycle, double stride, double lift, double tuck, double spread, double fall, double draw, double beat) {
            double step = stride * sign;
            front.set(0, 0, 0, step - lift + tuck + fall, 0, -sign*(0.18*lift + 0.5*fall));
            shin.set(0, 0, 0, 0.45*lift - 0.38*tuck - 0.3*fall, 0, 0);
            back.set(0, 0, 0, -step + 0.45*tuck + 0.3*lift - fall, 0, -sign*0.55*fall);
            hock.set(0, 0, 0, 0.25*tuck + 0.3*fall, 0, 0);
            // Alternate a high outside guard, a diagonal cut and a follow-through across the chest.
            double local = beat - (sign == 1 ? 0 : 1);
            double swing = 0;
            double follow = 0;
            double across = 0;
            if (local >= -0.65 && local <= BULL_SLASH_COUNT-2+1.3) {
                double time = local - 2*Math.floor((local+0.65)/2);
                swing = smooth((time+0.65)/0.65) * (1-smooth(time/0.85));
                follow = smooth(time/0.46) * (1-smooth((time-0.46)/0.84));
                across = smooth((time+0.35)/0.35) * (1-smooth((time-0.38)/0.92));
            }
            front.pitch += draw*(-0.73 - 0.69*swing - 0.32*follow - step);
            front.roll -= sign*draw*(0.62-0.53*swing-0.78*follow);
            shin.pitch += draw*(0.62 + 0.34*swing);
            wrist.set(0,0,0,draw*(0.04+0.26*swing),0,sign*draw*0.22);
            sword.set(0,0,0,draw*(-0.62+1.41*swing+0.74*follow),
                    sign*draw*(-1.16 + 1.37*across + 1.08*follow), sign*draw*0.28);
            sword.length = (float)draw;
            wing.set(0, 0, 0, 0.08*Math.sin(cycle) + 0.36*spread,
                    sign*(0.39*spread - 0.34*tuck - 0.44*fall), -sign*0.35*spread);
            whisker.set(0, 0, 0, 0.13*Math.sin(cycle + 0.4*sign) + 0.3*lift, -sign*0.27*tuck, 0);
            curl.set(0, 0, 0, 0.22*Math.sin(cycle - 1.1), sign*0.14*Math.cos(cycle), 0);
        }
    }

    public static double smooth(double t) {
        t = Math.min(1, Math.max(0, t));
        return t*t*(3 - 2*t);
    }

    private static double window(double t, int windup, int active, int recovery) {
        return smooth(t/windup) * (1 - smooth((t-windup-active)/recovery));
    }

    /** Initial target gets 0.7 s to react, then a flat-ground sprint from rest.
     * Ground drag costs about 1.2 ticks of travel while accelerating to full speed. */
    public static int tailHitTick(double initialDistance, boolean divine) {
        double radius = divine ? DIVINE_TAIL_RANGE : TURNING_TAIL_RANGE;
        double escape = Math.max(0, radius - initialDistance);
        return TAIL_REACTION_TICKS + (int)Math.ceil(escape/SPRINT_BLOCKS_PER_TICK + 1.25);
    }

    public static int sweepHalfTicks(boolean divine) {
        return divine ? 4 : 3;
    }

    public static double sweep(double tick, int impact, boolean divine) {
        int half = sweepHalfTicks(divine);
        int recovery = divine ? DIVINE_TAIL_RECOVERY : TURNING_TAIL_RECOVERY;
        // The dragon turns while coiling. Hold at the edge until release.
        double ready = smooth(tick/Math.min(impact-half-2, TAIL_TURN_TICKS+5));
        return TAIL_ARC * (-ready + 2*smooth((tick-impact+half)/(2.0*half))
                - smooth((tick-impact-half)/(recovery-half)));
    }

    /** Cover the arc travelled between samples, so fast sweeps cannot skip a player. */
    public static boolean sweptThisTick(double angle, int tick, int impact, boolean divine) {
        int half = sweepHalfTicks(divine);
        if (Math.abs(tick-impact) > half) return false;
        double from = sweep(Math.max(impact-half,tick-0.5), impact, divine);
        double to = sweep(Math.min(impact+half,tick+0.5), impact, divine);
        return angle >= from && angle <= to;
    }

    public void update(AzureDragonAttackType type, double tick, int phase, double age, double strideAmount,
                       double aimPitch, boolean grounded, int tailHitTick) {
        double cycle = age * Math.PI / 20;
        double lift = 0, tuck = 0, spread = 0, draw = 0, beat = -10, fall = 0, rise = 0, roll = 0;
        double breath = 0, swing = 0, coil = 0, lunge = 0, gape = 0.075 + 0.045*Math.sin(cycle);
        double pitch = 0.09 + 0.045*Math.cos(cycle);
        double yaw = 0.09*Math.sin(cycle*0.5);
        switch (type) {
            case PHYSICAL_BREATH, AZURE_BREATH -> {
                boolean azure = type == AzureDragonAttackType.AZURE_BREATH;
                int windup = azure ? AZURE_BREATH_WINDUP : PHYSICAL_BREATH_WINDUP;
                int active = azure ? AZURE_BREATH_ACTIVE : PHYSICAL_BREATH_ACTIVE;
                breath = window(tick, windup, active, azure ? AZURE_BREATH_RECOVERY : PHYSICAL_BREATH_RECOVERY);
                double inhale = Math.sin(Math.PI * Math.min(1, tick/windup));
                double pulse = Math.sin((tick-windup)*Math.PI/5);
                pitch += (aimPitch-pitch)*breath - 0.36*inhale;
                yaw *= 1-breath;
                gape += breath*((azure ? 0.68 : 0.54) + 0.055*pulse);
                rise = 7*inhale;
                spread = breath*(azure ? 1 : 0.55);
                lift = 0.32*breath;
            }
            case TURNING_TAIL, DIVINE_TAIL -> {
                boolean divine = type == AzureDragonAttackType.DIVINE_TAIL;
                int half = sweepHalfTicks(divine);
                int recovery = divine ? DIVINE_TAIL_RECOVERY : TURNING_TAIL_RECOVERY;
                int ready = Math.min(TAIL_TURN_TICKS+5,tailHitTick-half-2);
                coil = window(tick, ready, tailHitTick+half-ready, recovery-half);
                swing = sweep(tick, tailHitTick, divine);
                rise = coil*(divine ? 9 : 5);
                yaw -= swing*0.42;
                roll = -0.18*swing;
                tuck = coil*0.65;
                gape += coil*0.36;
            }
            case BITE -> {
                double ready = smooth(tick/(BITE_WINDUP-2));
                double snap = window(tick-BITE_WINDUP+2, 2, 0, BITE_RECOVERY);
                gape += 0.86*ready*(1-smooth((tick-BITE_WINDUP+2)/2));
                lunge = 12*snap - 5*ready*(1-smooth((tick-BITE_WINDUP+2)/2));
                rise = -9*snap;
                pitch += 0.12*snap - 0.35*gape;
            }
            case STOMP -> {
                double ready = smooth(tick/(STOMP_WINDUP-4));
                double slam = window(tick-STOMP_WINDUP+4, 4, 0, STOMP_RECOVERY);
                lift = ready*(1-smooth((tick-STOMP_WINDUP+4)/4));
                rise = 14*lift - 5*slam;
                pitch += 0.28*(slam-lift);
                gape += 0.52*slam;
                spread = lift;
            }
            case CHARGE -> {
                tuck = window(tick, CHARGE_WINDUP, CHARGE_ACTIVE, CHARGE_RECOVERY);
                rise = -8*tuck;
                lunge = 6*tuck;
                pitch -= 0.18*tuck;
                gape += 0.22*tuck;
            }
            case AERIAL_SLAM -> {
                double dive = smooth((tick-AERIAL_SLAM_WINDUP+4)/5);
                double air = window(tick, AERIAL_SLAM_WINDUP-12, 12+AERIAL_SLAM_ACTIVE, AERIAL_SLAM_RECOVERY);
                lift = air*(1-dive);
                tuck = grounded && dive > 0 ? 0 : dive*air;
                rise = 13*lift - 8*dive*air;
                spread = air - tuck;
                pitch += 0.42*tuck - 0.28*lift;
            }
            case BULL_AZURE_SLASH -> {
                draw = window(tick-4, 23, BULL_SLASH_WINDUP+BULL_SLASH_CHASE-27, BULL_SLASH_RECOVERY);
                beat = (tick-BULL_SLASH_WINDUP)/BULL_SLASH_INTERVAL;
                double slash = beat >= -0.5 && beat <= BULL_SLASH_COUNT-0.5 ? Math.cos(beat*Math.PI) : 0;
                roll = -0.13*slash;
                yaw -= 0.15*slash;
                rise = 13*draw + 4*Math.sin(Math.min(1, tick/BULL_SLASH_WINDUP)*Math.PI);
                gape += 0.35*draw;
                spread = 0.26*draw;
            }
            case PHASE_TRANSITION -> {
                if (phase == 1) {
                    double roar = Math.pow(Math.sin(Math.PI*tick/PHASE_TRANSITION_TICKS), 2);
                    spread = lift = roar;
                    rise = 17*roar;
                    pitch -= 0.82*roar;
                    gape += 0.82*roar;
                } else {
                    double crouch = window(tick, AzureDragonAscension.TAKEOFF, 0, 6);
                    double air = window(tick-AzureDragonAscension.TAKEOFF, 18, 107, 28);
                    double roar = smooth((tick-49)/19) * (1-smooth((tick-92)/40));
                    double impact = AzureDragonAscension.tremor(tick);
                    rise = -7*crouch + 9*air + 15*roar;
                    tuck = air*(1-roar);
                    lift = air*(0.38+0.55*roar);
                    spread = air*(0.74+0.4*roar);
                    pitch += 0.25*crouch - 0.88*roar;
                    gape += 0.88*roar;
                    roll = air*0.16*Math.sin(cycle) + 0.09*impact*Math.sin(tick*1.4);
                }
            }
            case DEFEATED -> {
                fall = smooth(tick/(DEFEAT_SEQUENCE_TICKS*0.62));
                rise = -13*fall;
                roll = fall*0.44;
                yaw += 0.6*fall;
                gape *= 1-fall;
            }
            default -> {}
        }

        double wave = (1-fall)*(1-0.72*tuck);
        double heave = Math.sin(cycle)*1.25*wave;
        double hx = 3*yaw + 2*Math.sin(cycle*0.5)*wave;
        double hy = -26 + heave - rise;
        double hz = -52 - lunge;
        // Rotate around the mouth during release. This keeps the old cone origin even for steep shots.
        hx *= 1-breath;
        hy += (-10*MOUTH_HEIGHT - 20*Math.sin(pitch) - hy)*breath;
        hz += (-10*MOUTH_REACH + 20*Math.cos(pitch) - hz)*breath;
        head.set(hx,hy,hz,pitch,yaw,roll*0.5);
        jaw.set(0,0,0,gape,0,0);
        beard.set(0,0,0,0.12*Math.cos(cycle)-0.5*gape,0,0);
        double step = wave*(0.11*Math.sin(cycle) + 0.54*strideAmount*Math.sin(2*cycle));
        left.update(cycle,step,lift,tuck,spread,fall,draw,beat);
        right.update(cycle,step,lift,tuck,spread,fall,draw,beat);

        // Sample a continuous centreline. Midpoints and tangents keep the overlapping scales joined.
        for (int i = 0; i <= trunk.length; i++) {
            double z = (i-2.5)*8;
            // Bring the tail plume in to match the shorter first-phase sweep.
            if (type == AzureDragonAttackType.TURNING_TAIL) z -= Math.max(0,z-16)*0.23*coil;
            double tail = smooth((i-4.5)/11);
            double angle = swing*smooth(z/36) + fall*tail*1.15;
            double x = (2 + 14*tail)*Math.sin(cycle*0.5-z*0.058)*wave*(1-coil);
            double y = -21 + heave*(1-tail) + 10*fall - rise*smooth(-z/34)
                    + tail*(7 + 6*Math.sin(cycle-z*0.07)*wave*(1-coil) - 6*fall);
            double shift = breath*12*smooth((24-z)/44);
            points[i].set(x + z*Math.sin(angle),y,z*Math.cos(angle)+shift,0,0,0);
        }
        for (int i = 0; i < trunk.length; i++) segment(trunk[i],points[i],points[i+1],roll);
        Bone start = points[0];
        for (int i = 1; i <= neck.length; i++) {
            double f = i/4.0, bend = Math.sin(Math.PI*f);
            points[16+i].set(start.x*(1-f)+hx*f + 3*bend*Math.sin(cycle)*wave,
                    start.y*(1-f)+hy*f - bend*(5+7*breath)*(1-fall),
                    start.z*(1-f)+hz*f + bend*(3+breath),0,0,0);
            segment(neck[i-1],points[16+i],i==1 ? start : points[15+i],roll*(1-f));
        }
    }

    private static void segment(Bone bone, Bone a, Bone b, double roll) {
        double dx = b.x-a.x, dy = b.y-a.y, dz = b.z-a.z;
        bone.length = (float) Math.max(1, Math.sqrt(dx*dx+dy*dy+dz*dz)/8);
        bone.set((a.x+b.x)/2,(a.y+b.y)/2,(a.z+b.z)/2,
                -Math.atan2(dy, Math.hypot(dx,dz)), Math.atan2(dx,dz), roll);
    }
}
