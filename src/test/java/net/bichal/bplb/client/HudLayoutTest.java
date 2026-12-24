package net.bichal.bplb.client;

import net.bichal.bplb.client.Hud.PlayerPosition;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    private final HudLayout layout = new HudLayout();
    private final PlayerPosition front = new PlayerPosition(new UUID(1, 0), "Front", 0, 0, 10);

    @Test
    void horizontalLimitThenDistantFirstWithIndependentDeathMarkers() {
        var above = new PlayerPosition(new UUID(2, 0), "Above", 0, 100, 1);
        var far = new PlayerPosition(new UUID(3, 0), "Far", 0, 0, 20);
        var marker = new Vec3(0, 0, 15);
        var icons = layout.update(new ArrayList<>(List.of(far, front, above)), List.of(marker), Vec3.ZERO, 2);
        assertEquals(3, icons.size());
        assertSame(above, icons.get(0).pos);
        assertTrue(icons.get(1).death);
        assertEquals("0 0 15", icons.get(1).pos.name());
        assertSame(front, icons.get(2).pos);
    }

    @Test
    void reuseUntilRemovedThenDropInterpolationState() {
        var icon = layout.update(List.of(front), List.of(), Vec3.ZERO, 1).getFirst();
        assertSame(icon, layout.update(List.of(front), List.of(), Vec3.ZERO, 1).getFirst());
        assertTrue(layout.update(List.of(), List.of(), Vec3.ZERO, 1).isEmpty());
        assertNotSame(icon, layout.update(List.of(front), List.of(), Vec3.ZERO, 1).getFirst());
        layout.clear();
        assertTrue(layout.update(List.of(), List.of(), Vec3.ZERO, 1).isEmpty());
    }

    @Test
    void cameraProjectionClipsAtFovAndResetsAfterLeavingView() {
        var icon = new HudLayout.Icon(front);
        assertEquals(91, icon.project(0, 0, 0, 1, 1000, 1, 1));
        assertEquals(-1, icon.project(0, 0, 180, 1, 1010, 1, 1));
        assertEquals(45.5f, icon.project(0, 0, 45, 1, 1020, 1, 0.1f));
        assertEquals(-1, icon.project(0, 0, -50, 2, 1030, 1, 1));
        assertEquals(182, icon.project(0, 0, -90, 1, 1040, 1, 1));
    }
}
