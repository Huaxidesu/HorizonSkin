package com.huaxidesu.horizonskin.client;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import org.junit.Test;

public class SkinRequestTrackerTest {

    @Test
    public void newRequestForSameIdentityInvalidatesOldGeneration() {
        SkinRequestTracker<UUID> tracker = new SkinRequestTracker<UUID>();
        UUID player = UUID.randomUUID();
        long first = tracker.begin(player);
        assertTrue(tracker.isCurrent(player, first));
        long second = tracker.begin(player);
        assertFalse(tracker.isCurrent(player, first));
        assertTrue(tracker.isCurrent(player, second));
    }

    @Test
    public void differentIdentitiesAreIndependent() {
        SkinRequestTracker<UUID> tracker = new SkinRequestTracker<UUID>();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        long first = tracker.begin(a);
        long second = tracker.begin(b);
        assertTrue(tracker.isCurrent(a, first));
        assertTrue(tracker.isCurrent(b, second));
    }

    @Test
    public void clearInvalidatesEverythingForNextConnection() {
        SkinRequestTracker<UUID> tracker = new SkinRequestTracker<UUID>();
        UUID player = UUID.randomUUID();
        long generation = tracker.begin(player);
        assertTrue(tracker.isTracked(player));
        tracker.clear();
        assertFalse(tracker.isTracked(player));
        assertFalse(tracker.isCurrent(player, generation));
    }
}
