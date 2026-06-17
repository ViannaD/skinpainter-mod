package com.skinpainter.common.network;

import com.skinpainter.client.renderer.SkinOverlayManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server → Client: tells clients to update a specific player's skin overlay.
 */
public class SkinSyncPacket {

    private final UUID playerUuid;
    private final int[] pixels;

    public SkinSyncPacket(UUID playerUuid, int[] pixels) {
        this.playerUuid = playerUuid;
        this.pixels = pixels;
    }

    public static void encode(SkinSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid);
        buf.writeVarInt(msg.pixels.length);
        for (int px : msg.pixels) buf.writeInt(px);
    }

    public static SkinSyncPacket decode(FriendlyByteBuf buf) {
        UUID uuid = buf.readUUID();
        int len = buf.readVarInt();
        int[] pixels = new int[len];
        for (int i = 0; i < len; i++) pixels[i] = buf.readInt();
        return new SkinSyncPacket(uuid, pixels);
    }

    public static void handle(SkinSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> handleClient(msg));
        ctx.setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(SkinSyncPacket msg) {
        SkinOverlayManager.updateOverlay(msg.playerUuid, msg.pixels);
    }
}
