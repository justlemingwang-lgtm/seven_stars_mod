package com.example.examplemod.stage3;

import static com.example.examplemod.stage3.AzureDragonPose.smooth;

/** Phase two to three, in server ticks. Late observers sample the same timeline as the boss. */
public final class AzureDragonAscension {
    public static final int DURATION = 160;
    public static final int TAKEOFF = 7;
    public static final int CIRCLE_START = 18;
    public static final int APEX = 28;
    public static final int BEAM_START = 68;
    public static final int IMPACT = 76;
    public static final int IGNITION = 100;
    public static final int DESCENT = 132;
    public static final double HEIGHT = 8;

    private AzureDragonAscension() {}

    public static double altitude(double tick, double start, double ground) {
        if (tick <= TAKEOFF) return start;
        double apex = Math.max(start + 1.5, ground + HEIGHT);
        if (tick < APEX) {
            double remaining = (APEX-tick)/(APEX-TAKEOFF);
            return apex - (apex-start)*remaining*remaining;
        }
        return apex + (ground-apex)*smooth((tick-DESCENT)/(DURATION-DESCENT));
    }

    public static float circle(double tick) {
        return (float)(smooth((tick-CIRCLE_START)/(BEAM_START-CIRCLE_START))
                * (1-smooth((tick-DESCENT)/25)));
    }

    public static float beam(double tick) {
        return (float)(smooth((tick-BEAM_START)/(IMPACT-BEAM_START)) * (1-smooth((tick-118)/22)));
    }

    public static float darkness(double tick) {
        return (float)(smooth((tick-IMPACT)/(IGNITION-IMPACT)) * (1-smooth((tick-IGNITION)/52)));
    }

    public static float lava(double tick) {
        return (float)smooth((tick-IGNITION)/(DURATION-IGNITION));
    }

    public static float tremor(double tick) {
        return (float)(smooth((tick-IMPACT+1)/2) * (1-smooth((tick-IMPACT)/32)));
    }
}
