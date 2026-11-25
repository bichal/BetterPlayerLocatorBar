package net.bichal.bplb.client.render;

import net.bichal.bplb.util.Constants;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Texture ids of the HUD sprites. Every lookup runs per icon per frame, so a hit must not build a
 * string: the caches are keyed by the (already hashed) config strings and the paths are built once.
 * Render thread only.
 */
public class TextureManager {
    private record DotKey(String dot, int index) {}

    private record OutlineKey(String dot, String style, String type, int index) {}

    private static final Map<DotKey, ResourceLocation> DOTS = new HashMap<>();
    private static final Map<OutlineKey, ResourceLocation> OUTLINES = new HashMap<>();
    private static final Map<String, ResourceLocation> ARROWS = new HashMap<>();
    private static final Map<String, ResourceLocation> MARKERS = new HashMap<>();
    private static final Map<String, ResourceLocation> MARKER_OUTLINES = new HashMap<>();
    private static final Map<String, ResourceLocation> NAMEPLATES = new HashMap<>();

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    public static ResourceLocation getPlayerDotTexture(String dotId, int textureIndex) {
        DotKey key = new DotKey(dotId, textureIndex);
        ResourceLocation texture = DOTS.get(key);
        if (texture == null) {
            texture = id("textures/sprites/hud/player_dots/" + dotId + "_" + textureIndex + ".png");
            DOTS.put(key, texture);
        }
        return texture;
    }

    public static ResourceLocation getPlayerDotOutlineTexture(String dotId, String borderStyle, String borderType, int textureIndex) {
        OutlineKey key = new OutlineKey(dotId, borderStyle, borderType, textureIndex);
        ResourceLocation texture = OUTLINES.get(key);
        if (texture == null) {
            String path = "bowtie".equals(dotId)
                    ? "textures/sprites/hud/player_dots_outlines/bowtie_" + textureIndex + ".png"
                    : "textures/sprites/hud/player_dots_outlines/" + borderStyle + "/" + borderType + "_" + textureIndex + ".png";
            texture = id(path);
            OUTLINES.put(key, texture);
        }
        return texture;
    }

    public static ResourceLocation getArrowTexture(String arrowType) {
        ResourceLocation texture = ARROWS.get(arrowType);
        if (texture == null) {
            texture = id("textures/sprites/hud/arrows/" + arrowType + ".png");
            ARROWS.put(arrowType, texture);
        }
        return texture;
    }

    public static ResourceLocation getDeathMarkerTexture(String markerType) {
        ResourceLocation texture = MARKERS.get(markerType);
        if (texture == null) {
            texture = id("textures/sprites/hud/death_markers_dots/" + markerType + ".png");
            MARKERS.put(markerType, texture);
        }
        return texture;
    }

    /** The outline only depends on the border type; the marker and style are kept for the callers' sake. */
    public static ResourceLocation getDeathMarkerOutlineTexture(String markerType, String borderStyle, String borderType) {
        ResourceLocation texture = MARKER_OUTLINES.get(borderType);
        if (texture == null) {
            texture = id("textures/sprites/hud/death_markers_dots_outlines/" + borderType + ".png");
            MARKER_OUTLINES.put(borderType, texture);
        }
        return texture;
    }

    public static ResourceLocation getNameplateTexture(String borderStyle) {
        ResourceLocation texture = NAMEPLATES.get(borderStyle);
        if (texture == null) {
            texture = id("textures/sprites/hud/tags/" + borderStyle + "/default.png");
            NAMEPLATES.put(borderStyle, texture);
        }
        return texture;
    }

    public static int getTextureIndexFromDistance(double distance) {
        if (distance <= 64) return 0;
        if (distance <= 128) return 1;
        if (distance <= 256) return 2;
        return 3;
    }
}
