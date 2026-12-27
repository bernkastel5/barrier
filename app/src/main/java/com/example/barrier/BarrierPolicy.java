package com.example.barrier;

import java.util.Set;

/**
 * Pure decision logic for the "barrier". It has no Android dependencies so it can
 * be unit-tested on a plain JVM (see BarrierPolicyTest).
 *
 * The barrier never inspects what the user types. Its only job is to decide
 * whether the form must be shown before a guarded app is used.
 */
public final class BarrierPolicy {

    private BarrierPolicy() {
    }

    /**
     * Decide whether the barrier form must be shown for the current foreground app.
     *
     * @param foreground    current foreground package, or null if unknown
     * @param marked        packages the user chose to guard
     * @param bypassPackage package currently allowed through (null = none)
     * @param ourPackage    this app's own package (must never be guarded)
     * @param barrierShowing whether the barrier UI is currently on screen
     * @return true if the barrier must be displayed
     */
    public static boolean shouldShowBarrier(String foreground,
                                            Set<String> marked,
                                            String bypassPackage,
                                            String ourPackage,
                                            boolean barrierShowing) {
        if (foreground == null) return false;
        if (foreground.equals(ourPackage)) return false;
        if (barrierShowing) return false;
        if (!marked.contains(foreground)) return false;
        if (foreground.equals(bypassPackage)) return false;
        return true;
    }

    /**
     * Compute the "bypass" state for the next tick.
     *
     * The bypass is cleared the moment the user leaves the app it was granted for,
     * so the next time they open a guarded app the form appears again. While our own
     * UI is foreground we leave the bypass untouched.
     *
     * @return the bypass package to use going forward (may be null)
     */
    public static String nextBypass(String foreground,
                                    String currentBypass,
                                    String ourPackage) {
        if (foreground == null) return null;
        if (foreground.equals(ourPackage)) return currentBypass;
        if (foreground.equals(currentBypass)) return currentBypass;
        return null;
    }
}
