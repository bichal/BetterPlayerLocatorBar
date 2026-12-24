package net.bichal.bplb.server;

import net.bichal.bplb.network.PositionUpdatePayload;
import net.bichal.bplb.network.PositionUpdatePayload.PlayerInfo;
import net.bichal.bplb.network.PositionUpdatePayload.PositionData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server thread only. Each receiver remembers exactly what its client has been told. */
final class PlayerTracker {
    record Sample(UUID id, String name, Object dimension, double x, double y, double z, boolean hidden) {}

    private final Map<UUID, Sample> previous = new HashMap<>();
    private final Map<UUID, Map<UUID, PositionData>> sent = new HashMap<>();
    private final Map<UUID, Sample> changed = new HashMap<>();
    private final List<UUID> removed = new ArrayList<>();
    private List<Sample> players = List.of();

    void resetViewer(UUID id) {
        sent.remove(id);
    }

    /** Stationary receivers only need to revisit targets that changed since the last pass. */
    void begin(List<Sample> samples) {
        players = samples;
        changed.clear();
        removed.clear();
        for (Sample sample : samples) {
            if (!sample.equals(previous.put(sample.id, sample))) changed.put(sample.id, sample);
        }
        if (previous.size() != samples.size()) {
            for (Sample sample : samples) previous.remove(sample.id);
            removed.addAll(previous.keySet());
            for (UUID id : removed) sent.remove(id);
            previous.clear();
            for (Sample sample : samples) previous.put(sample.id, sample);
        }
    }

    PositionUpdatePayload update(Sample viewer, double radiusSq, double thresholdSq) {
        Map<UUID, PositionData> known = sent.get(viewer.id);
        boolean full = known == null || changed.containsKey(viewer.id);
        if (!full && changed.isEmpty() && removed.isEmpty()) return null;
        if (known == null) {
            known = new HashMap<>();
            sent.put(viewer.id, known);
        }

        List<PlayerInfo> names = null;
        List<PositionData> positions = null;
        List<UUID> gone = null;
        for (UUID id : removed) {
            if (known.remove(id) != null) {
                if (gone == null) gone = new ArrayList<>();
                gone.add(id);
            }
        }
        for (Sample target : full ? players : changed.values()) {
            if (target.id.equals(viewer.id)) continue;
            double distanceSq = squared(viewer.x - target.x, viewer.y - target.y, viewer.z - target.z);
            if (target.hidden || !target.dimension.equals(viewer.dimension) || distanceSq > radiusSq) {
                if (known.remove(target.id) != null) {
                    if (gone == null) gone = new ArrayList<>();
                    gone.add(target.id);
                }
                continue;
            }
            PositionData last = known.get(target.id);
            if (last == null) {
                if (names == null) names = new ArrayList<>();
                names.add(new PlayerInfo(target.id, target.name));
            } else if (squared(last.x() - target.x, last.y() - target.y, last.z() - target.z) <= thresholdSq
                    && !PositionUpdatePayload.needsMorePrecision(last.distance(), distanceSq)) {
                continue;
            }
            PositionData position = new PositionData(target.id, target.x, target.y, target.z, Math.sqrt(distanceSq));
            known.put(target.id, position);
            if (positions == null) positions = new ArrayList<>();
            positions.add(position);
        }
        if (positions == null && gone == null) return null;
        return new PositionUpdatePayload(names == null ? List.of() : names,
                positions == null ? List.of() : positions, gone == null ? List.of() : gone);
    }

    private static double squared(double x, double y, double z) {
        return x * x + y * y + z * z;
    }
}
