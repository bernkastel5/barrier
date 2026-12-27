package com.example.barrier;

import android.content.Context;

import java.util.Set;

/**
 * Single decision point shared by both detection mechanisms (UsageStats polling in
 * {@link MonitorService} and the {@link BarrierAccessibilityService}).
 *
 * It keeps the small amount of cross-call state needed to avoid re-triggering the
 * barrier and to remember which app was just let through.
 */
public final class BarrierController {

    private static volatile String bypassPackage = null;
    private static volatile boolean barrierShowing = false;
    private static volatile String currentBlocked = null;

    private BarrierController() {
    }

    /** Called by BarrierActivity when its visibility changes. */
    public static void setBarrierShowing(boolean showing, String pkg) {
        barrierShowing = showing;
        currentBlocked = showing ? pkg : null;
    }

    /** Called by BarrierActivity when the user presses "Открыть". */
    public static void grantBypass(String pkg) {
        bypassPackage = pkg;
    }

    /**
     * Evaluate the current foreground app and, if needed, launch the barrier.
     *
     * @param ctx any Context (used to read prefs and start the Activity)
     * @param fg  the package currently in the foreground (may be null)
     */
    public static void considerForeground(Context ctx, String fg) {
        if (fg == null) return;
        String our = ctx.getPackageName();
        if (fg.equals(our)) return; // never guard ourselves

        Set<String> marked = Prefs.getMarked(ctx);

        // Update bypass: cleared as soon as the user leaves the allowed app.
        bypassPackage = BarrierPolicy.nextBypass(fg, bypassPackage, our);

        boolean markedMatch = marked.contains(fg);
        boolean isBypassed = fg.equals(bypassPackage);
        boolean alreadyHandling = barrierShowing || fg.equals(currentBlocked);

        if (markedMatch && !isBypassed && !alreadyHandling) {
            currentBlocked = fg;
            android.content.Intent i = new android.content.Intent(ctx, BarrierActivity.class);
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
            i.putExtra(BarrierActivity.EXTRA_PACKAGE, fg);
            // On Android 10+ a background start is only allowed with SYSTEM_ALERT_WINDOW.
            // If that is missing, fail quietly rather than crashing the detector.
            try {
                ctx.startActivity(i);
            } catch (Exception ignored) {
                currentBlocked = null;
            }
        }
    }
}
