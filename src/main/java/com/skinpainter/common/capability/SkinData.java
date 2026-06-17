package com.skinpainter.common.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;

import java.util.Arrays;

/**
 * Holds overlay color data for a player's skin.
 * The default Minecraft skin is 64x64 pixels.
 * We store an ARGB int per pixel; 0x00000000 = transparent (no override).
 */
public class SkinData {
    public static final int SKIN_WIDTH = 64;
    public static final int SKIN_HEIGHT = 64;
    public static final int PIXEL_COUNT = SKIN_WIDTH * SKIN_HEIGHT;

    // ARGB array; 0 = no paint (show original skin pixel)
    private final int[] pixels = new int[PIXEL_COUNT];

    // Which layer is selected for painting: 0=outer (default), 1=inner
    private boolean dirty = false;

    public int[] getPixels() {
        return pixels;
    }

    public int getPixel(int x, int y) {
        if (x < 0 || x >= SKIN_WIDTH || y < 0 || y >= SKIN_HEIGHT) return 0;
        return pixels[y * SKIN_WIDTH + x];
    }

    public void setPixel(int x, int y, int argb) {
        if (x < 0 || x >= SKIN_WIDTH || y < 0 || y >= SKIN_HEIGHT) return;
        pixels[y * SKIN_WIDTH + x] = argb;
        dirty = true;
    }

    public void clear() {
        Arrays.fill(pixels, 0);
        dirty = true;
    }

    public boolean isDirty() { return dirty; }
    public void clearDirty() { dirty = false; }

    // ── NBT ──────────────────────────────────────────────────────────────────

    public CompoundTag save(CompoundTag tag) {
        tag.put("SkinPixels", new IntArrayTag(pixels));
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("SkinPixels")) {
            int[] saved = tag.getIntArray("SkinPixels");
            int len = Math.min(saved.length, PIXEL_COUNT);
            System.arraycopy(saved, 0, pixels, 0, len);
        }
    }
}
