package com.skinpainter.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Maintains a DynamicTexture (64×64) per player UUID representing the painted overlay.
 * Transparent pixels (alpha = 0) mean "show original skin pixel".
 */
@OnlyIn(Dist.CLIENT)
public class SkinOverlayManager {

    private static final Map<UUID, ResourceLocation> OVERLAYS = new HashMap<>();
    private static final Map<UUID, DynamicTexture> TEXTURES = new HashMap<>();

    public static void updateOverlay(UUID uuid, int[] argbPixels) {
        Minecraft mc = Minecraft.getInstance();

        DynamicTexture tex = TEXTURES.get(uuid);
        if (tex == null) {
            NativeImage img = new NativeImage(NativeImage.Format.RGBA, 64, 64, true);
            tex = new DynamicTexture(img);
            ResourceLocation loc = new ResourceLocation("skinpainter", "overlay/" + uuid);
            mc.getTextureManager().register(loc, tex);
            TEXTURES.put(uuid, tex);
            OVERLAYS.put(uuid, loc);
        }

        NativeImage img = tex.getPixels();
        if (img == null) return;

        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int argb = argbPixels[y * 64 + x];
                // NativeImage uses ABGR internally; convert ARGB → ABGR
                int a = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                img.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }
        tex.upload();
    }

    public static ResourceLocation getOverlay(UUID uuid) {
        return OVERLAYS.get(uuid);
    }

    public static boolean hasOverlay(UUID uuid) {
        return OVERLAYS.containsKey(uuid);
    }

    /** Call on player logout / world unload to free GPU memory. */
    public static void removeOverlay(UUID uuid) {
        DynamicTexture tex = TEXTURES.remove(uuid);
        if (tex != null) tex.close();
        OVERLAYS.remove(uuid);
    }
}
