package net.bichal.bplb.client;

import net.bichal.bplb.client.render.GuiCompat;
import net.bichal.bplb.client.render.RenderAddons;
import net.bichal.bplb.client.HudLayout.Icon;
import net.bichal.bplb.config.Config;
//? if <1.21.6 {
import net.bichal.bplb.network.PositionUpdatePayload;
//?}
import net.bichal.bplb.util.Constants;
import net.bichal.bplb.util.HeadGear;
import net.bichal.bplb.util.MathUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static java.lang.Math.round;
import static net.bichal.bplb.util.Constants.CONFIG;

public class Hud {
    public record PlayerPosition(UUID uuid, String name, double x, double y, double z) {
    }
    private static final Map<UUID, PlayerPosition> playerPositions = new HashMap<>();
    private static final List<Vec3> deathMarkers = new ArrayList<>();
    private static final int MAX_DEATH_MARKERS = 4;
    private static final HudLayout layout = new HudLayout();
    private static final List<PlayerPosition> candidates = new ArrayList<>();
    private static List<Icon> icons = List.of();
    //? if <1.21.6 {
    private static final Set<UUID> hidden = new HashSet<>();
    //?}
    private static boolean shouldApplyHudOffset = false;
    private static final float MIN_Z_DEPTH = 500f;
    /** -Dbplb.debug=true logs the tracked and drawn icon counts about every two seconds. */
    private static final boolean DEBUG = Boolean.getBoolean("bplb.debug");
    private static int debugTicks = 0;
    private static int lastDrawnIcons = 0;

    public static void tick(Minecraft client) {
        if (client.level == null || client.player == null || !CONFIG.isModEnabled()) {
            if (!icons.isEmpty()) layout.clear();
            shouldApplyHudOffset = false;
            return;
        }
        Vec3 origin = client.player.position();
        if (client.player.isAlive()) deathMarkers.removeIf(marker -> origin.distanceToSqr(marker) < 100);
        candidates.clear();
        //? if >=1.21.6 {
        /*WaypointSource.collect(client, candidates);
        *///?} else {
        boolean local = Client.isLocalMode();
        hidden.clear();
        for (Player player : client.level.players()) {
            if (player == client.player) continue;
            if (player.isSpectator() || HeadGear.hidesPlayer(player)) {
                if (!local) hidden.add(player.getUUID());
            } else if (local) {
                candidates.add(new PlayerPosition(player.getUUID(), player.getName().getString(),
                        player.getX(), player.getY(), player.getZ()));
            }
        }
        if (!local) {
            for (PlayerPosition pos : playerPositions.values()) {
                if (!pos.uuid.equals(client.player.getUUID()) && !hidden.contains(pos.uuid)) candidates.add(pos);
            }
        }
        //?}
        icons = layout.update(candidates, deathMarkers, origin, CONFIG.getMaxVisibleIcons());
        if (DEBUG && ++debugTicks % 40 == 0) {
            Constants.LOGGER.info("[{}] debug: remote={} serverPlayers={} levelPlayers={} candidates={} drawn={}",
                    Constants.MOD_NAME_SHORT, !Client.isLocalMode(), playerPositions.size(),
                    client.level.players().size(), candidates.size(), lastDrawnIcons);
        }
    }

    public static void addDeathLocation(Vec3 location) {
        for (Vec3 marker : deathMarkers) {
            if (marker.distanceToSqr(location) < 25) return;
        }
        deathMarkers.add(location);
        if (deathMarkers.size() > MAX_DEATH_MARKERS) deathMarkers.removeFirst();
    }

    public static void reset() {
        playerPositions.clear();
        candidates.clear();
        layout.clear();
        deathMarkers.clear();
        shouldApplyHudOffset = false;
        lastDrawnIcons = 0;
    }

    //? if <1.21.6 {
    public static void applyPositionUpdate(PositionUpdatePayload payload) {
        final Minecraft client = Minecraft.getInstance();
        if (payload == null) return;

        List<UUID> disconnectedList = payload.disconnectedPlayers();
        if (disconnectedList != null) {
            for (UUID disconnectedId : disconnectedList) {
                if (disconnectedId == null) continue;
                playerPositions.remove(disconnectedId);
            }
        }

        List<PositionUpdatePayload.PlayerInfo> newPlayersList = payload.newPlayers();
        if (newPlayersList != null) {
            for (PositionUpdatePayload.PlayerInfo newPlayer : newPlayersList) {
                if (newPlayer == null || newPlayer.uuid() == null) continue;
                PlayerPosition existingData = playerPositions.get(newPlayer.uuid());
                if (existingData != null) {
                    playerPositions.put(newPlayer.uuid(), new PlayerPosition(newPlayer.uuid(), newPlayer.name(), existingData.x(), existingData.y(), existingData.z()));
                } else {
                    playerPositions.put(newPlayer.uuid(), new PlayerPosition(newPlayer.uuid(), newPlayer.name(), 0, 0, 0));
                }
            }
        }

        List<PositionUpdatePayload.PositionData> positionsList = payload.positions();
        if (positionsList != null) {
            for (PositionUpdatePayload.PositionData posUpdate : positionsList) {
                if (posUpdate == null || posUpdate.uuid() == null) continue;
                PlayerPosition existingPosData = playerPositions.get(posUpdate.uuid());
                String name;
                if (existingPosData != null) {
                    name = existingPosData.name();
                } else {
                    Player localPlayer = client.level != null ? client.level.getPlayerByUUID(posUpdate.uuid()) : null;
                    name = localPlayer != null ? localPlayer.getName().getString() : "Player";
                }
                playerPositions.put(posUpdate.uuid(), new PlayerPosition(posUpdate.uuid(), name, posUpdate.x(), posUpdate.y(), posUpdate.z()));
            }
        }
    }

    //?}

    public static void render(GuiGraphics context) {
        Minecraft client = Minecraft.getInstance();
        Player viewer = client.player;
        shouldApplyHudOffset = false;
        lastDrawnIcons = 0;
        if (viewer == null || client.level == null || !CONFIG.isModEnabled() || icons.isEmpty()) return;

        int barX = (context.guiWidth() - Constants.BAR_WIDTH) / 2;
        int barY = context.guiHeight() + Constants.BAR_Y_OFFSET;
        boolean details = Keybinds.shouldShowPlayerNames();
        boolean names = details || CONFIG.isAlwaysShowPlayerNames();
        boolean heads = details || CONFIG.isAlwaysShowPlayerHeads();
        float speed = Math.min(CONFIG.getLerpSpeed(), 1f);
        float easing = MathUtils.easeInOutQuad(speed);
        float yaw = Mth.wrapDegrees(viewer.getYRot());
        float fov = CONFIG.isAdjustToFov() ? 90f / client.options.fov().get() * CONFIG.getFovMultiplier() : 1f;
        long now = System.nanoTime() / 1_000_000;
        for (int i = 0; i < icons.size(); i++) {
            Icon icon = icons.get(i);
            float pixel = icon.project(viewer.getX(), viewer.getZ(), yaw, fov, now, speed, easing);
            if (pixel < 0) continue;
            int centerX = barX + round(pixel);
            float alpha = calculateEdgeAlpha(centerX, barX) * (icon.death ? 1 : getDistanceAlpha(icon.distance));
            if (alpha <= 0.01f) continue;
            lastDrawnIcons++;
            GuiCompat.push(context);
            try {
                GuiCompat.translate(context, 0, 0, calculateBaseZ(i, icons.size()));
                renderBarIcon(client, context, icon, centerX, barY, names, heads, alpha);
            } finally {
                GuiCompat.pop(context);
            }
        }
        shouldApplyHudOffset = lastDrawnIcons > 0;
    }

    private static void renderBarIcon(Minecraft client, GuiGraphics context, Icon icon, int centerX, int centerY,
                                      boolean names, boolean heads, float alpha) {
        PlayerPosition pos = icon.pos;
        float x = centerX - Constants.ICON_BASE_SIZE / 2f;
        float y = centerY - Constants.ICON_BASE_SIZE / 2f;
        Config.PlayerAppearance appearance = icon.death ? null : CONFIG.getPlayerConfig(pos.name);
        int color = icon.death ? CONFIG.getDeathMarkerColor()
                : appearance != null && appearance.color != null ? appearance.color : icon.defaultColor;
        if (icon.death) {
            RenderAddons.renderDeathMarker(context, x, y, Constants.ICON_BASE_SIZE, alpha, CONFIG);
        } else {
            RenderAddons.renderPlayerIcon(context, appearance, color, pos.uuid, icon.distance,
                    x, y, Constants.ICON_BASE_SIZE, heads, CONFIG, alpha);
        }

        double diff;
        double threshold;
        if ("player".equalsIgnoreCase(CONFIG.getHeightDifferenceMode())) {
            diff = pos.y - (client.player.getY() + 1.0);
            threshold = 5.5;
        } else {
            diff = -getCameraAngleDifference(GuiCompat.camera(client), pos);
            threshold = getDynamicAngleThreshold(client, pos);
        }
        if (Math.abs(diff) > threshold) {
            String arrow = appearance != null && appearance.arrowType != null ? appearance.arrowType : CONFIG.getArrowType();
            renderHeightArrow(context, centerX, centerY, alpha, diff > 0, arrow);
        }

        if (names) {
            String border = icon.death ? CONFIG.getDeathMarkerBorderStyle()
                    : appearance != null && appearance.iconBorderStyle != null ? appearance.iconBorderStyle : CONFIG.getNameBorderStyle();
            float scale = CONFIG.getNameplateScale();
            GuiCompat.translate(context, 0, 0, 1);
            RenderAddons.renderNameplate(context, pos.name, border, color, centerX, y - 12 * scale - 4, alpha, scale);
        }
    }

    public static boolean shouldApplyHudOffset() {
        return shouldApplyHudOffset;
    }

    private static void renderHeightArrow(GuiGraphics context, int centerX, int centerY, float alpha, boolean isUp, String arrowId) {
        int arrowX = centerX - 5;
        int arrowY = isUp ? (centerY - Constants.ICON_BASE_SIZE - 2 - CONFIG.getVerticalPadding()) : (centerY + 2 + CONFIG.getVerticalPadding());
        RenderAddons.renderArrow(context, arrowId, isUp, arrowX, arrowY, Constants.ICON_BASE_SIZE, alpha);
    }

    private static float getDistanceAlpha(double distance) {
        if (distance >= CONFIG.getFadeEndDistance()) return CONFIG.getFadeAlphaMin();
        if (distance <= CONFIG.getFadeStartDistance()) return CONFIG.getFadeAlphaMax();
        float progress = (float) ((distance - CONFIG.getFadeStartDistance()) / (CONFIG.getFadeEndDistance() - CONFIG.getFadeStartDistance()));
        return Mth.lerp(MathUtils.easeInOutQuad(progress), CONFIG.getFadeAlphaMax(), CONFIG.getFadeAlphaMin());
    }

    private static double getDynamicAngleThreshold(Minecraft client, PlayerPosition pos) {
        if (client.player == null) return 0.0;
        double dx = pos.x - client.player.getX();
        double dz = pos.z - client.player.getZ();
        double deltaH = Math.sqrt(dx * dx + dz * dz);
        double deltaY = Math.abs(pos.y - (client.player.getY() + 1.0));
        double minAngle = 8.0;
        double maxAngle = 45.0;
        double maxEffectiveDeltaY = 30.0;
        double maxEffectiveDeltaH = 64.0;
        double yFactor = 1.0 - Math.min(deltaY, maxEffectiveDeltaY) / maxEffectiveDeltaY;
        double hFactor = 1.0 - Math.min(deltaH, maxEffectiveDeltaH) / maxEffectiveDeltaH;
        return Mth.lerp(yFactor * hFactor, minAngle, maxAngle);
    }

    private static double getCameraAngleDifference(Camera camera, PlayerPosition pos) {
        //? if >=1.21.11 {
        /*Vec3 cameraPos = camera.position();
        *///?} else {
        Vec3 cameraPos = camera.getPosition();
        //?}
        double dx = pos.x - cameraPos.x;
        double dz = pos.z - cameraPos.z;
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        double targetY = pos.y + 1.62;
        return -(Math.toDegrees(Math.atan2(targetY - cameraPos.y, horizontalDist)) + cameraXRot(camera));
    }

    private static float cameraXRot(Camera camera) {
        //? if >=1.21.11 {
        /*return camera.xRot();
        *///?} else {
        return camera.getXRot();
        //?}
    }

    private static float calculateBaseZ(int index, int totalVisibleIcons) {
        float minZ = MIN_Z_DEPTH;
        if (totalVisibleIcons <= 1) return minZ;

        float maxAvailableZ = 1000f;
        float availableRange = maxAvailableZ - minZ;
        float spacingPerIcon = availableRange / (totalVisibleIcons - 1);
        return maxAvailableZ - (index * spacingPerIcon);
    }

    private static float calculateEdgeAlpha(int iconX, int barX) {
        int edgeDistance = Math.min(iconX - barX, Constants.BAR_WIDTH - (iconX - barX));
        if (edgeDistance >= Constants.EDGE_ALPHA_FADE_MARGIN) return 1.0f;
        return Mth.clamp(edgeDistance / (float) Constants.EDGE_ALPHA_FADE_MARGIN, 0.0f, 1.0f);
    }
}
