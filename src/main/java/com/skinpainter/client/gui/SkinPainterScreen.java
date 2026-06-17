package com.skinpainter.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.skinpainter.common.capability.SkinData;
import com.skinpainter.common.capability.SkinDataCapability;
import com.skinpainter.common.network.ModNetwork;
import com.skinpainter.common.network.SkinUpdatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.Arrays;

/**
 * Full-screen Skin Painter GUI.
 *
 * Layout (800×480 logical):
 *  ┌──────────────────────────────────────────────────────┐
 *  │  [Title]                                             │
 *  │  ┌────────────┐  ┌─────────────────────────────┐    │
 *  │  │  Skin      │  │  Color Palette (grid)        │    │
 *  │  │  Preview   │  │                              │    │
 *  │  │  (64×64    │  │  [Selected color swatch]     │    │
 *  │  │   ×4 zoom) │  │  [R/G/B sliders]             │    │
 *  │  └────────────┘  │  [Eraser]  [Clear All]       │    │
 *  │                  └─────────────────────────────┘    │
 *  │  [Save & Apply]           [Cancel]                   │
 *  └──────────────────────────────────────────────────────┘
 */
@OnlyIn(Dist.CLIENT)
public class SkinPainterScreen extends Screen {

    // ── Layout constants ─────────────────────────────────────────────────────
    private static final int ZOOM = 4;          // each skin pixel = 4 screen pixels
    private static final int PREVIEW_W = 64 * ZOOM;  // 256
    private static final int PREVIEW_H = 64 * ZOOM;  // 256

    private static final int PALETTE_COLS = 8;
    private static final int PALETTE_ROWS = 8;
    private static final int SWATCH_SIZE = 20;
    private static final int SWATCH_GAP = 2;

    // ── Pre-built 64-color palette (ARGB) ────────────────────────────────────
    private static final int[] PALETTE = buildPalette();

    // ── State ─────────────────────────────────────────────────────────────────
    private final int[] workingPixels = new int[SkinData.PIXEL_COUNT]; // local copy
    private int selectedColor = 0xFF_FF0000;  // default: red, fully opaque
    private boolean eraserMode = false;

    // Preview texture
    private DynamicTexture previewTexture;
    private ResourceLocation previewLoc;

    // Original skin texture resource (from the player's profile)
    private ResourceLocation skinLocation;

    // GUI origin
    private int guiX, guiY;
    private int previewX, previewY;
    private int paletteX, paletteY;

    // Buttons
    private Button saveButton, cancelButton, eraserButton, clearButton;

    public SkinPainterScreen() {
        super(Component.translatable("gui.skinpainter.title"));
    }

    // ── Init ──────────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        if (player == null) { onClose(); return; }

        // Load current skin data into working buffer
        SkinData sd = SkinDataCapability.get(player);
        System.arraycopy(sd.getPixels(), 0, workingPixels, 0, SkinData.PIXEL_COUNT);

        // Grab the player's current skin texture
        skinLocation = Minecraft.getInstance().getSkinManager()
                .getInsecureSkinLocation(player.getGameProfile());

        // Create a working preview texture (overlay only; skin rendered separately)
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, 64, 64, true);
        previewTexture = new DynamicTexture(img);
        previewLoc = new ResourceLocation("skinpainter", "preview_working");
        Minecraft.getInstance().getTextureManager().register(previewLoc, previewTexture);

        uploadWorkingPixels();

        // Layout
        int totalW = PREVIEW_W + 40 + PALETTE_COLS * (SWATCH_SIZE + SWATCH_GAP) + 10;
        int totalH = Math.max(PREVIEW_H, PALETTE_ROWS * (SWATCH_SIZE + SWATCH_GAP)) + 60;
        guiX = (width - totalW) / 2;
        guiY = (height - totalH) / 2;

        previewX = guiX + 10;
        previewY = guiY + 30;

        paletteX = previewX + PREVIEW_W + 30;
        paletteY = previewY;

        // Buttons
        int btnY = guiY + totalH - 25;
        saveButton = Button.builder(Component.translatable("gui.skinpainter.save"), b -> saveAndClose())
                .bounds(guiX + 10, btnY, 100, 20).build();
        cancelButton = Button.builder(Component.translatable("gui.skinpainter.cancel"), b -> onClose())
                .bounds(guiX + totalW - 110, btnY, 100, 20).build();

        int controlY = paletteY + PALETTE_ROWS * (SWATCH_SIZE + SWATCH_GAP) + 10;
        eraserButton = Button.builder(Component.literal("✏ Borracha"), b -> { eraserMode = !eraserMode; updateEraserLabel(); })
                .bounds(paletteX, controlY, 90, 20).build();
        clearButton = Button.builder(Component.literal("🗑 Limpar Tudo"), b -> clearAll())
                .bounds(paletteX + 95, controlY, 110, 20).build();

        addRenderableWidget(saveButton);
        addRenderableWidget(cancelButton);
        addRenderableWidget(eraserButton);
        addRenderableWidget(clearButton);
    }

    private void updateEraserLabel() {
        eraserButton.setMessage(eraserMode
                ? Component.literal("🔴 Borracha ON")
                : Component.literal("✏ Borracha"));
    }

    // ── Render ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        renderBackground(gfx);

        // Title
        gfx.drawCenteredString(font, title, width / 2, guiY + 8, 0xFFFFFF);

        // Skin preview background
        gfx.fill(previewX - 2, previewY - 2, previewX + PREVIEW_W + 2, previewY + PREVIEW_H + 2, 0xFF222222);

        // Draw the player's original skin (as base layer)
        if (skinLocation != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            gfx.blit(skinLocation, previewX, previewY, 0, 0, PREVIEW_W, PREVIEW_H, PREVIEW_W, PREVIEW_H);
        }

        // Draw our painted overlay on top
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gfx.blit(previewLoc, previewX, previewY, 0, 0, PREVIEW_W, PREVIEW_H, PREVIEW_W, PREVIEW_H);

        // Draw palette
        renderPalette(gfx, mouseX, mouseY);

        // Selected color swatch
        int swatchX = paletteX;
        int swatchY = paletteY + PALETTE_ROWS * (SWATCH_SIZE + SWATCH_GAP) + 35;
        gfx.fill(swatchX, swatchY, swatchX + 40, swatchY + 20, 0xFFFFFFFF);
        gfx.fill(swatchX + 1, swatchY + 1, swatchX + 39, swatchY + 19, selectedColor | 0xFF000000);
        gfx.drawString(font, "Cor selecionada", swatchX + 45, swatchY + 6, 0xCCCCCC);

        // Hex value
        int r = (selectedColor >> 16) & 0xFF;
        int g = (selectedColor >> 8) & 0xFF;
        int b = selectedColor & 0xFF;
        gfx.drawString(font, String.format("#%02X%02X%02X", r, g, b), swatchX + 45, swatchY + 16, 0x888888);

        // Hover tooltip on palette
        renderPaletteTooltip(gfx, mouseX, mouseY);

        super.render(gfx, mouseX, mouseY, partialTick);
    }

    private void renderPalette(GuiGraphics gfx, int mouseX, int mouseY) {
        gfx.drawString(font, "Tabela de Cores", paletteX, paletteY - 12, 0xFFFFFF);

        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % PALETTE_COLS;
            int row = i / PALETTE_COLS;
            int sx = paletteX + col * (SWATCH_SIZE + SWATCH_GAP);
            int sy = paletteY + row * (SWATCH_SIZE + SWATCH_GAP);

            // Border: white if selected
            int border = (PALETTE[i] == selectedColor && !eraserMode) ? 0xFFFFFFFF : 0xFF444444;
            gfx.fill(sx - 1, sy - 1, sx + SWATCH_SIZE + 1, sy + SWATCH_SIZE + 1, border);
            gfx.fill(sx, sy, sx + SWATCH_SIZE, sy + SWATCH_SIZE, PALETTE[i] | 0xFF000000);
        }
    }

    private void renderPaletteTooltip(GuiGraphics gfx, int mouseX, int mouseY) {
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % PALETTE_COLS;
            int row = i / PALETTE_COLS;
            int sx = paletteX + col * (SWATCH_SIZE + SWATCH_GAP);
            int sy = paletteY + row * (SWATCH_SIZE + SWATCH_GAP);
            if (mouseX >= sx && mouseX < sx + SWATCH_SIZE && mouseY >= sy && mouseY < sy + SWATCH_SIZE) {
                int r = (PALETTE[i] >> 16) & 0xFF;
                int g = (PALETTE[i] >> 8) & 0xFF;
                int b = PALETTE[i] & 0xFF;
                gfx.renderTooltip(font,
                        Component.literal(String.format("#%02X%02X%02X", r, g, b)),
                        mouseX, mouseY);
            }
        }
    }

    // ── Mouse input ───────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Click on palette
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % PALETTE_COLS;
            int row = i / PALETTE_COLS;
            int sx = paletteX + col * (SWATCH_SIZE + SWATCH_GAP);
            int sy = paletteY + row * (SWATCH_SIZE + SWATCH_GAP);
            if (mx >= sx && mx < sx + SWATCH_SIZE && my >= sy && my < sy + SWATCH_SIZE) {
                selectedColor = PALETTE[i];
                eraserMode = false;
                updateEraserLabel();
                return true;
            }
        }

        // Paint on preview
        if (paintAtMouse(mx, my)) return true;

        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0) paintAtMouse(mx, my);
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    private boolean paintAtMouse(double mx, double my) {
        int px = (int) ((mx - previewX) / ZOOM);
        int py = (int) ((my - previewY) / ZOOM);
        if (px < 0 || px >= 64 || py < 0 || py >= 64) return false;

        int color = eraserMode ? 0x00000000 : (selectedColor | 0xFF000000);
        workingPixels[py * 64 + px] = color;
        uploadWorkingPixels();
        return true;
    }

    // ── Texture upload ────────────────────────────────────────────────────────

    private void uploadWorkingPixels() {
        NativeImage img = previewTexture.getPixels();
        if (img == null) return;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int argb = workingPixels[y * 64 + x];
                int a = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                // NativeImage stores ABGR
                img.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }
        previewTexture.upload();
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void saveAndClose() {
        // Apply locally for immediate feedback
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            SkinDataCapability.get(player).load(pixelsToNbt());
        }
        // Send to server
        ModNetwork.CHANNEL.sendToServer(new SkinUpdatePacket(Arrays.copyOf(workingPixels, workingPixels.length)));
        onClose();
    }

    private void clearAll() {
        Arrays.fill(workingPixels, 0);
        uploadWorkingPixels();
    }

    private net.minecraft.nbt.CompoundTag pixelsToNbt() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("SkinPixels", new net.minecraft.nbt.IntArrayTag(workingPixels));
        return tag;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (previewTexture != null) {
            previewTexture.close();
            previewTexture = null;
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ── Palette builder ───────────────────────────────────────────────────────

    private static int[] buildPalette() {
        return new int[]{
            // Row 1: Reds
            0xFF0000, 0xFF3333, 0xFF6666, 0xFF9999, 0xFFCCCC, 0xCC0000, 0x990000, 0x660000,
            // Row 2: Greens
            0x00FF00, 0x33FF33, 0x66FF66, 0x99FF99, 0xCCFFCC, 0x00CC00, 0x009900, 0x006600,
            // Row 3: Blues
            0x0000FF, 0x3333FF, 0x6666FF, 0x9999FF, 0xCCCCFF, 0x0000CC, 0x000099, 0x000066,
            // Row 4: Yellows / Oranges
            0xFFFF00, 0xFFCC00, 0xFF9900, 0xFF6600, 0xFF3300, 0xCCAA00, 0xAA7700, 0x886600,
            // Row 5: Cyans / Teals
            0x00FFFF, 0x00CCCC, 0x009999, 0x006666, 0x33CCCC, 0x66FFFF, 0x99FFFF, 0xCCFFFF,
            // Row 6: Purples / Magentas
            0xFF00FF, 0xCC00CC, 0x990099, 0x660066, 0xFF66FF, 0xFF99FF, 0xCCAAFF, 0x9900FF,
            // Row 7: Browns / Skin tones
            0x8B4513, 0xA0522D, 0xD2691E, 0xF4A460, 0xDEB887, 0xFFDEAD, 0xFFDAB9, 0xFFC0A0,
            // Row 8: Grays / Black / White
            0xFFFFFF, 0xDDDDDD, 0xBBBBBB, 0x999999, 0x777777, 0x555555, 0x333333, 0x000000,
        };
    }
}
