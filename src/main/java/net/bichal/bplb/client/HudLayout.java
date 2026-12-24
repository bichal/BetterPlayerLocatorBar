package net.bichal.bplb.client;

import net.bichal.bplb.client.Hud.PlayerPosition;
import net.bichal.bplb.util.ColorUtils;
import net.bichal.bplb.util.MathUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.bichal.bplb.util.Constants.BAR_WIDTH;

/** Tick snapshots for ordering and distance, frame-local camera projection for smooth turns. */
final class HudLayout {
    private final Map<Object, Icon> active = new HashMap<>();
    private final List<Icon> ordered = new ArrayList<>();
    private static final Comparator<Icon> FAR_FIRST = Comparator.comparingDouble((Icon i) -> i.distance).reversed();
    private int generation;

    List<Icon> update(List<PlayerPosition> players, List<Vec3> markers, Vec3 origin, int limit) {
        ordered.clear();
        generation++;
        // Preserve the horizontal nearest-player cap, independent of elevation and death markers.
        if (players.size() > limit) {
            players.sort(Comparator.comparingDouble(pos -> {
                double x = pos.x() - origin.x;
                double z = pos.z() - origin.z;
                return x * x + z * z;
            }));
        }
        for (int i = 0, count = Math.min(players.size(), limit); i < count; i++) {
            PlayerPosition pos = players.get(i);
            Icon icon = active.computeIfAbsent(pos.uuid(), key -> new Icon(pos));
            icon.pos = pos;
            add(icon, origin);
        }
        for (Vec3 marker : markers) {
            Icon icon = active.computeIfAbsent(marker, key -> new Icon(new PlayerPosition(null,
                    (int) marker.x + " " + (int) marker.y + " " + (int) marker.z, marker.x, marker.y, marker.z)));
            add(icon, origin);
        }
        if (active.size() != ordered.size()) active.values().removeIf(icon -> icon.generation != generation);
        ordered.sort(FAR_FIRST);
        return ordered;
    }

    void clear() {
        active.clear();
        ordered.clear();
    }

    static final class Icon {
        PlayerPosition pos;
        final boolean death;
        final int defaultColor;
        double distance;
        private int generation;
        private double x, z;
        private long lastFrame;
        private float pixel = Float.NaN;

        Icon(PlayerPosition pos) {
            this.pos = pos;
            death = pos.uuid() == null;
            defaultColor = death ? 0 : ColorUtils.generateColorFromUUID(pos.uuid());
            x = pos.x();
            z = pos.z();
        }

        float project(double viewerX, double viewerZ, float yaw, float fovFactor, long now, float speed, float easing) {
            long elapsed = now - lastFrame;
            lastFrame = now;
            if (x != pos.x() || z != pos.z()) {
                float t = elapsed >= 1000 || elapsed < 0 ? 1f
                        : MathUtils.easeInOutQuad(Math.min(elapsed / 100f * speed, 1f));
                x += (pos.x() - x) * t;
                z += (pos.z() - z) * t;
            }
            double angle = Mth.wrapDegrees(Math.toDegrees(Math.atan2(z - viewerZ, x - viewerX)) - 90 - yaw) * fovFactor;
            if (Math.abs(angle) > 90) {
                pixel = Float.NaN;
                return -1;
            }
            float target = (float) (angle + 90) / 180f * BAR_WIDTH;
            if (Float.isNaN(pixel) || Math.abs(target - pixel) > BAR_WIDTH * 0.75f) pixel = target;
            else pixel += (target - pixel) * easing;
            return pixel;
        }
    }

    private void add(Icon icon, Vec3 origin) {
        icon.distance = Math.sqrt(origin.distanceToSqr(icon.pos.x(), icon.pos.y(), icon.pos.z()));
        icon.generation = generation;
        ordered.add(icon);
    }
}
