package com.example.barrier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Unit tests for the pure barrier decision logic. These run on a plain JVM
 * (`./gradlew testDebugUnitTest`) and need no device or Android SDK.
 */
public class BarrierPolicyTest {

    private static final String OUR = "com.example.barrier";
    private static final String TARGET = "com.example.target";
    private static final Set<String> MARKED = new HashSet<>(Collections.singletonList(TARGET));

    @Test
    public void showsBarrierForMarkedAppWhenNothingElseBlocks() {
        assertTrue(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, null, OUR, false));
    }

    @Test
    public void doesNotShowForUnmarkedApp() {
        assertFalse(BarrierPolicy.shouldShowBarrier("com.other", MARKED, null, OUR, false));
    }

    @Test
    public void doesNotShowForOurOwnPackage() {
        assertFalse(BarrierPolicy.shouldShowBarrier(OUR, MARKED, null, OUR, false));
    }

    @Test
    public void doesNotShowWhenBarrierAlreadyShowing() {
        assertFalse(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, null, OUR, true));
    }

    @Test
    public void doesNotShowWhenBypassed() {
        assertFalse(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, TARGET, OUR, false));
    }

    @Test
    public void doesNotShowForNullForeground() {
        assertFalse(BarrierPolicy.shouldShowBarrier(null, MARKED, null, OUR, false));
    }

    @Test
    public void bypassPersistsWhileInAllowedApp() {
        assertEquals(TARGET, BarrierPolicy.nextBypass(TARGET, TARGET, OUR));
    }

    @Test
    public void bypassClearedWhenLeavingAllowedApp() {
        assertNull(BarrierPolicy.nextBypass("com.launcher", TARGET, OUR));
    }

    @Test
    public void bypassUnchangedWhileOurUiForeground() {
        assertEquals(TARGET, BarrierPolicy.nextBypass(OUR, TARGET, OUR));
    }

    @Test
    public void fullFlowOpensThenReblocksAfterLeaving() {
        // Open target -> barrier must show.
        assertTrue(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, null, OUR, false));
        // User passes -> bypass granted and stays while in the app.
        String bypass = BarrierPolicy.nextBypass(TARGET, TARGET, OUR);
        assertEquals(TARGET, bypass);
        assertFalse(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, bypass, OUR, false));
        // Leave to launcher -> bypass cleared.
        assertNull(BarrierPolicy.nextBypass("com.launcher", bypass, OUR));
        // Re-open target -> barrier shows again.
        assertTrue(BarrierPolicy.shouldShowBarrier(TARGET, MARKED, null, OUR, false));
    }
}
