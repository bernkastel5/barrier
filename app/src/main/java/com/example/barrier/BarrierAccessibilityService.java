package com.example.barrier;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Optional, faster detection path. When an app's window opens, we hand the package
 * to BarrierController, which decides whether to show the barrier.
 *
 * Enable it in Settings → Accessibility for more immediate interception than the
 * UsageStats polling in MonitorService.
 */
public class BarrierAccessibilityService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        BarrierController.considerForeground(this, pkg.toString());
    }

    @Override
    public void onInterrupt() {
        // No-op: we simply stop receiving events.
    }
}
