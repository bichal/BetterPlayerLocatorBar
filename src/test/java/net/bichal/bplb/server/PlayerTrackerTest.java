package net.bichal.bplb.server;

import net.bichal.bplb.network.PositionUpdatePayload;
import net.bichal.bplb.server.PlayerTracker.Sample;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTrackerTest {
    private final PlayerTracker tracker = new PlayerTracker();
    private final Sample viewer = player(0, 0);
    private final Sample target = player(1, 15);

    private static Sample player(int id, double x) {
        return new Sample(new UUID(0, id), "P" + id, "overworld", x, 64, 0, false);
    }

    private PositionUpdatePayload tick(Sample receiver, Sample other) {
        tracker.begin(List.of(receiver, other));
        return tracker.update(receiver, 512 * 512, 0.01);
    }

    @Test
    void movementAccumulatesFromLastSentPosition() {
        var initial = tick(viewer, target);
        assertEquals(List.of(new PositionUpdatePayload.PlayerInfo(target.id(), target.name())), initial.newPlayers());
        assertEquals(1, initial.positions().size());
        assertNull(tick(viewer, target));
        assertNull(tick(viewer, player(1, 15.06)));
        var moved = tick(viewer, player(1, 15.12));
        assertTrue(moved.newPlayers().isEmpty());
        assertEquals(15.12, moved.positions().getFirst().x());
        assertNull(tick(viewer, player(1, 15.12)));
    }

    @Test
    void visibilityIsPerReceiverAndRestoresNames() {
        Sample distant = player(2, 600);
        Sample otherWorld = new Sample(new UUID(0, 3), "P3", "nether", 0, 64, 0, false);
        tracker.begin(List.of(viewer, target, distant, otherWorld));
        assertEquals(1, tracker.update(viewer, 512 * 512, 0).positions().size());
        assertNull(tracker.update(distant, 512 * 512, 0));
        assertNull(tracker.update(otherWorld, 512 * 512, 0));
        Sample hidden = new Sample(target.id(), target.name(), target.dimension(), 15, 64, 0, true);
        assertEquals(List.of(target.id()), tick(viewer, hidden).disconnectedPlayers());
        assertNull(tick(viewer, hidden));
        assertEquals(target.name(), tick(viewer, target).newPlayers().getFirst().name());
        assertEquals(List.of(target.id()), tick(player(0, 528), target).disconnectedPlayers());
        assertEquals(1, tick(player(0, 527), target).newPlayers().size());
        Sample portal = new Sample(target.id(), target.name(), "nether", 15, 64, 0, false);
        assertEquals(List.of(target.id()), tick(player(0, 527), portal).disconnectedPlayers());
    }

    @Test
    void closerReceiverGetsHigherPrecisionEvenForStationaryTarget() {
        tick(player(0, 79), target);
        assertEquals(63, tick(player(0, 78), target).positions().getFirst().distance());
        assertNull(tick(player(0, 48), target));
        assertEquals(32, tick(player(0, 47), target).positions().getFirst().distance());
        assertNull(tick(viewer, target));
    }

    @Test
    void reconnectResendsSnapshotAndReplacementRemovesOldId() {
        tick(viewer, target);
        tracker.resetViewer(viewer.id());
        assertEquals(1, tick(viewer, target).newPlayers().size());
        var swap = tick(viewer, player(2, 1));
        assertEquals(List.of(target.id()), swap.disconnectedPlayers());
        assertEquals("P2", swap.newPlayers().getFirst().name());
        tracker.begin(List.of(viewer));
        assertEquals(1, tracker.update(viewer, 512 * 512, 0).disconnectedPlayers().size());
        tracker.begin(List.of());
        assertEquals(1, tick(viewer, target).newPlayers().size());
    }

    @Test
    void crowdedServerOnlySendsChangedPositions() {
        int count = 100;
        var players = new ArrayList<Sample>();
        for (int i = 0; i < count; i++) players.add(player(i, i));
        tracker.begin(players);
        for (Sample p : players) assertEquals(count - 1, tracker.update(p, 512 * 512, 0.01).positions().size());
        tracker.begin(players);
        for (Sample p : players) assertNull(tracker.update(p, 512 * 512, 0.01));
        players.set(0, player(0, -0.5));
        tracker.begin(players);
        int updates = 0;
        for (Sample p : players) {
            var packet = tracker.update(p, 512 * 512, 0.01);
            if (packet != null) updates += packet.positions().size();
        }
        assertEquals(count - 1, updates);
    }
}
