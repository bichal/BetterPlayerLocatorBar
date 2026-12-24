package net.bichal.bplb.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.systems.RenderSystem;
import net.bichal.bplb.config.Config;
import net.bichal.bplb.util.ColorUtils;
import net.bichal.bplb.util.Constants;
import net.bichal.bplb.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RenderAddons {
    private static final Map<String, TextureAnimator> upArrows = new HashMap<>();
    private static final Map<String, TextureAnimator> downArrows = new HashMap<>();

    private static void renderIcon(GuiGraphics context, float x, float y, int size, float alpha, String dotId, String borderStyle, String borderType, int color, int textureIndex, Config config) {
        ResourceLocation dotTexture = TextureManager.getPlayerDotTexture(dotId, textureIndex);
        ResourceLocation outlineTexture = TextureManager.getPlayerDotOutlineTexture(dotId, borderStyle, borderType, textureIndex);
        int borderColor = config.isInheritBorderColor() ? ColorUtils.darkerColoring(color) : 0xFF000000;
        RenderUtils.renderTintedTexture(context, outlineTexture, x, y, size, size, borderColor, alpha);
        RenderUtils.renderTintedTexture(context, dotTexture, x, y, size, size, color, alpha);
    }

    public static void renderPlayerIcon(GuiGraphics context, Config.PlayerAppearance appearance, int color, UUID playerUuid, double distance, float x, float y, int size, boolean showHead, Config config, float alpha) {
        int textureIndex = showHead ? 0 : getAdjustedTextureIndex(distance, config);
        String dotId = appearance != null && appearance.dotType != null ? appearance.dotType : config.getDotType();
        String borderStyle = appearance != null && appearance.iconBorderStyle != null ? appearance.iconBorderStyle : config.getIconBorderStyle();
        String borderType = appearance != null && appearance.iconBorderType != null ? appearance.iconBorderType : config.getIconBorderType();
        renderIcon(context, x, y, size, alpha, dotId, borderStyle, borderType, color, textureIndex, config);
        if (!showHead) return;
        // The player list also knows skins outside render distance. Never read usercache.json on a frame.
        String override = appearance == null ? null : appearance.textureHeadOverride;
        ResourceLocation skin;
        if (override == null || override.isEmpty()) {
            skin = skinFor(null, playerUuid);
        } else if (override.length() == 36) {
            skin = skinFor(null, parseUuid(override));
        } else {
            skin = skinFor(override, null);
        }
        int padding = 2;
        int texSize = Math.max(1, size - padding * 2);
        RenderUtils.renderTexture(context, skin, (int) x + padding, (int) y + padding, texSize, texSize, 8, 8, 8, 8, 64, 64, 0xFFFFFF, alpha);
    }

    public static void renderDeathMarker(GuiGraphics context, float x, float y, int size, float alpha, Config config) {
        String markerType = config.getDeathMarkerType();
        int color = config.getDeathMarkerColor();
        ResourceLocation markerTexture = TextureManager.getDeathMarkerTexture(markerType);
        ResourceLocation outlineTexture = TextureManager.getDeathMarkerOutlineTexture(markerType, config.getDeathMarkerBorderStyle(), config.getDeathMarkerBorderType());
        int borderColor = config.isDeathMarkerInheritBorderColor() ? ColorUtils.darkerColoring(color) : 0xFF000000;
        RenderUtils.renderTintedTexture(context, outlineTexture, x, y, size, size, borderColor, alpha);
        RenderUtils.renderTintedTexture(context, markerTexture, x, y, size, size, color, alpha);
    }

    public static void renderArrow(GuiGraphics context, String arrowType, boolean isUp, float x, float y, int size, float alpha) {
        if (alpha <= 0.01f) return;

        TextureAnimator animator = (isUp ? upArrows : downArrows).computeIfAbsent(arrowType, k -> new TextureAnimator(10, 4));
        ResourceLocation arrowTexture = TextureManager.getArrowTexture(arrowType);
        int frame = animator.getCurrentFrame();
        float u = isUp ? 0 : Constants.ICON_BASE_SIZE;
        float v = frame * Constants.ICON_BASE_SIZE;
        //? if <1.21.5 {
        RenderSystem.enableBlend();
        try {
            RenderUtils.renderTexture(context, arrowTexture, (int) x, (int) y, size, size, u, v, Constants.ICON_BASE_SIZE, Constants.ICON_BASE_SIZE, Constants.ICON_BASE_SIZE * 2, Constants.ICON_BASE_SIZE * 2, 0xFFFFFF, alpha);
        } finally {
            RenderSystem.disableBlend();
        }
        //?} else {
        /*RenderUtils.renderTexture(context, arrowTexture, (int) x, (int) y, size, size, u, v, Constants.ICON_BASE_SIZE, Constants.ICON_BASE_SIZE, Constants.ICON_BASE_SIZE * 2, Constants.ICON_BASE_SIZE * 2, 0xFFFFFF, alpha);
        *///?}
    }
    public static void renderNameplate(GuiGraphics context, String text, String borderStyle, int color, float centerX, float y, float alpha, float scale) {
        if (alpha <= 0.01f) return;
        Minecraft client = Minecraft.getInstance();
        int textWidth = client.font.width(text);
        float x = centerX - (textWidth * scale + 4) / 2f;
        int boxWidth = (int) (textWidth * scale) + 4;
        int boxHeight = (int) (12 * scale);
        ResourceLocation nameplateTexture = TextureManager.getNameplateTexture(borderStyle);
        int tintColor = ColorUtils.darkerColoring(color);
        RenderUtils.withMatrixPush(context, x, y, () -> {
            RenderUtils.drawNineSlicedTexture(context, nameplateTexture, 0, 0, boxWidth, boxHeight, tintColor, alpha);
            GuiCompat.translate(context, boxWidth / 2f, boxHeight / 2f, 1);
            GuiCompat.scale(context, scale, scale);
            int textColor = Constants.WHITE_COLOR | ((int) (alpha * 255) << 24);
            context.drawString(client.font, text, -textWidth / 2, -client.font.lineHeight / 2, textColor, true);
        });
    }

    /** The skin of a player the game currently knows (by name, then by UUID), Steve otherwise. */
    public static ResourceLocation skinFor(@Nullable String name, @Nullable UUID uuid) {
        Minecraft client = Minecraft.getInstance();
        try {
            var connection = client.getConnection();
            if (connection != null) {
                PlayerInfo info = name != null ? connection.getPlayerInfo(name) : null;
                if (info == null && uuid != null) info = connection.getPlayerInfo(uuid);
                if (info != null) return skinTexture(info);
            }
        } catch (Exception e) {
            Constants.LOGGER.debug("Error loading skin texture", e);
        }
        return Constants.STEVE_SKIN_TEXTURE;
    }

    /** Draws a player's face (head and hat layer) at the given size. */
    public static void renderPlayerFace(GuiGraphics context, @Nullable String name, @Nullable UUID uuid, int x, int y, int size, float alpha) {
        ResourceLocation skin = skinFor(name, uuid);
        RenderUtils.renderTexture(context, skin, x, y, size, size, 8, 8, 8, 8, 64, 64, 0xFFFFFF, alpha);
        RenderUtils.renderTexture(context, skin, x, y, size, size, 40, 8, 8, 8, 64, 64, 0xFFFFFF, alpha);
    }

    private static ResourceLocation skinTexture(PlayerInfo info) {
        //? if >=1.21.9 {
        /*return info.getSkin().body().texturePath();
        *///?} else {
        return info.getSkin().texture();
        //?}
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static int getAdjustedTextureIndex(double distance, Config config) {
        int baseIndex = TextureManager.getTextureIndexFromDistance(distance);
        int configSize = config.getIconSize();
        int offset = 4 - configSize;
        return Math.min(3, Math.max(0, baseIndex + offset));
    }

    @Nullable
    public static UUID getUuidFromCache(String nameOrUuid) {
        if (nameOrUuid == null || nameOrUuid.isEmpty()) return null;
        UUID parsed = parseUuid(nameOrUuid);
        if (parsed != null) return parsed;
        UUID directUuid = getUuid(nameOrUuid);
        if (directUuid != null) return directUuid;
        try {
            File cacheFile = Platform.gameDir().resolve("usercache.json").toFile();
            if (!cacheFile.exists()) return null;
            byte[] data = Files.readAllBytes(cacheFile.toPath());
            if (data.length == 0) return null;
            String json = new String(data);
            if (json.trim().isEmpty()) return null;
            JsonElement element = com.google.gson.JsonParser.parseString(json);
            if (!element.isJsonArray()) return null;
            JsonArray array = element.getAsJsonArray();
            for (JsonElement entry : array) {
                if (!entry.isJsonObject()) continue;
                com.google.gson.JsonObject obj = entry.getAsJsonObject();
                if (!obj.has("name") || !obj.has("uuid")) continue;
                JsonElement nameEl = obj.get("name");
                JsonElement uuidEl = obj.get("uuid");
                if (nameEl == null || uuidEl == null || !nameEl.isJsonPrimitive() || !uuidEl.isJsonPrimitive())
                    continue;
                String objName = nameEl.getAsString();
                if (objName != null && objName.equalsIgnoreCase(nameOrUuid)) {
                    try {
                        return UUID.fromString(uuidEl.getAsString());
                    } catch (Exception e) {
                        Constants.LOGGER.debug("Invalid UUID entry in usercache.json");
                    }
                }
            }
        } catch (Exception e) {
            Constants.LOGGER.debug("Failed to read usercache.json", e);
        }
        return null;
    }

    @Nullable
    public static UUID getUuid(String name) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null) {
            for (var player : client.level.players()) {
                if (player.getName().getString().equals(name)) {
                    return player.getUUID();
                }
            }
        }
        return null;
    }
}
