import com.example.examplemod.stage3.AzureDragonAttackType;
import com.example.examplemod.stage3.AzureDragonAscension;
import com.example.examplemod.stage3.AzureDragonPose;

import java.util.Map;
import static com.example.examplemod.stage3.Stage3Constants.*;
import static com.example.examplemod.stage3.AzureDragonAttackType.*;

/** Offline animation sampler for the Blockbench source. No Minecraft runtime needed. */
public class SampleAzureDragon {
    private static final AzureDragonPose pose = new AzureDragonPose();

    public static void main(String[] args) {
        checkCombatTiming();
        clip("idle", NONE, 0, 80, 1);
        clip("movement", NONE, 0, 80, 1);
        clip("physical_breath", PHYSICAL_BREATH, 0, PHYSICAL_BREATH_WINDUP+PHYSICAL_BREATH_ACTIVE+PHYSICAL_BREATH_RECOVERY, 1);
        clip("azure_breath", AZURE_BREATH, 0, AZURE_BREATH_WINDUP+AZURE_BREATH_ACTIVE+AZURE_BREATH_RECOVERY, 2);
        clip("stomp", STOMP, 0, STOMP_WINDUP+STOMP_RECOVERY, 1);
        clip("turning_tail", TURNING_TAIL, 0, AzureDragonPose.tailHitTick(4,false)+TURNING_TAIL_RECOVERY, 1);
        clip("divine_tail", DIVINE_TAIL, 0, AzureDragonPose.tailHitTick(4,true)+DIVINE_TAIL_RECOVERY, 2);
        clip("phase_two_transition", PHASE_TRANSITION, 0, PHASE_TRANSITION_TICKS, 1);
        clip("phase_three_transition", PHASE_TRANSITION, 0, AzureDragonAscension.DURATION, 2);
        clip("bull_slash_windup", BULL_AZURE_SLASH, 0, BULL_SLASH_WINDUP, 2);
        clip("bull_slash_chase", BULL_AZURE_SLASH, BULL_SLASH_WINDUP, BULL_SLASH_CHASE+BULL_SLASH_RECOVERY, 2);
        clip("bull_slash_left", BULL_AZURE_SLASH, BULL_SLASH_WINDUP-2, BULL_SLASH_INTERVAL, 2);
        clip("bull_slash_right", BULL_AZURE_SLASH, BULL_SLASH_WINDUP+BULL_SLASH_INTERVAL-2, BULL_SLASH_INTERVAL, 2);
        clip("aerial_slam", AERIAL_SLAM, 0, AERIAL_SLAM_WINDUP+AERIAL_SLAM_ACTIVE+AERIAL_SLAM_RECOVERY, 1);
        clip("charge", CHARGE, 0, CHARGE_WINDUP+CHARGE_ACTIVE+CHARGE_RECOVERY, 1);
        clip("bite", BITE, 0, BITE_WINDUP+BITE_RECOVERY, 1);
        clip("defeated", DEFEATED, 0, DEFEAT_SEQUENCE_TICKS, 3);
    }

    private static void checkCombatTiming() {
        if (BULL_SLASH_WINDUP != 40 || TAIL_REACTION_TICKS != 14) throw new AssertionError("Windup");
        for (boolean divine : new boolean[]{false, true}) {
            double radius = divine ? DIVINE_TAIL_RANGE : TURNING_TAIL_RANGE;
            for (int i = 1; i <= radius*10; i++) {
                double distance = i/10.0;
                int impact = AzureDragonPose.tailHitTick(distance, divine);
                double speed = 0;
                for (int tick = 0; tick < impact; tick++) {
                    if (AzureDragonPose.sweptThisTick(0, tick, impact, divine)) {
                        throw new AssertionError("Early centre hit");
                    }
                    if (tick >= TAIL_REACTION_TICKS) {
                        // Vanilla sprint on ordinary blocks, starting from rest.
                        speed = speed*0.91*0.6 + 0.13*0.98;
                        distance += speed;
                    }
                }
                if (!AzureDragonPose.sweptThisTick(0, impact, impact, divine)
                        || distance <= radius || distance > radius+0.35) {
                    throw new AssertionError("Sprint timing at " + i/10.0 + " blocks: " + distance);
                }
            }
            int impact = AzureDragonPose.tailHitTick(4, divine);
            for (int degrees = -180; degrees <= 180; degrees++) {
                double angle = Math.toRadians(degrees);
                boolean swept = false;
                for (int t = impact-5; t <= impact+5; t++) {
                    swept |= AzureDragonPose.sweptThisTick(angle, t, impact, divine);
                }
                if (swept != (Math.abs(angle) <= AzureDragonPose.TAIL_ARC)) throw new AssertionError(degrees);
            }
        }
    }

    private static void clip(String name, AzureDragonAttackType attack, int start, int duration, int phase) {
        for (int i = 0; i <= duration; i++) {
            int t = i+start;
            boolean breath = attack == AZURE_BREATH || attack == PHYSICAL_BREATH;
            pose.update(attack, t, phase, t, name.equals("movement") ? 1 : 0, breath ? 0.15 : 0, false,
                    AzureDragonPose.tailHitTick(4, attack == DIVINE_TAIL));
            for (String hand : new String[]{"left_sword", "right_sword"}) {
                float scale = pose.joints.get(hand).length;
                if (attack != BULL_AZURE_SLASH && scale != 0) throw new AssertionError("Visible " + hand);
                if (attack == BULL_AZURE_SLASH && t >= BULL_SLASH_WINDUP
                        && t < BULL_SLASH_WINDUP+BULL_SLASH_CHASE && scale != 1) throw new AssertionError(hand);
            }
            int windup = attack == AZURE_BREATH ? AZURE_BREATH_WINDUP : PHYSICAL_BREATH_WINDUP;
            int active = attack == AZURE_BREATH ? AZURE_BREATH_ACTIVE : PHYSICAL_BREATH_ACTIVE;
            if (breath && t >= windup && t < windup+active) {
                if (Math.abs(pose.head.z - 20*Math.cos(pose.head.pitch) + 10*AzureDragonPose.MOUTH_REACH) > 1e-4
                        || Math.abs(pose.head.y + 20*Math.sin(pose.head.pitch) + 10*AzureDragonPose.MOUTH_HEIGHT) > 1e-4)
                    throw new AssertionError("Breath origin drift at " + t);
            }
            emit(name, i, pose.spine);
            emit(name, i, pose.joints);
        }
    }

    private static void emit(String name, int tick, Map<String, AzureDragonPose.Bone> bones) {
        bones.forEach((key,b) -> {
            if (!Float.isFinite(b.x+b.y+b.z+b.pitch+b.yaw+b.roll+b.length)) throw new AssertionError(key);
            System.out.println(name+" "+tick+" "+key+" "+b.x+" "+b.y+" "+b.z+" "+b.pitch+" "+b.yaw+" "+b.roll+" "+b.length);
        });
    }
}
