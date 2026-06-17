package com.skinpainter.common.network;

import com.skinpainter.SkinPainterMod;
import com.skinpainter.common.capability.SkinDataCapability;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent by the client when the player confirms/saves their painted skin.
 * Payload: the full int[4096] ARGB pixel array.
 */
public class SkinUpdatePacket {

    private final int[] pixels;

    public SkinUpdatePacket(int[] pixels) {
        this.pixels = pixels;
    }

    // ── Codec ─────────────────────────────────────────────────────────────────

    public static void encode(SkinUpdatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.pixels.length);
        for (int px : msg.pixels) buf.writeInt(px);
    }

    public static SkinUpdatePacket decode(FriendlyByteBuf buf) {
        int len = buf.readVarInt();
        int[] pixels = new int[len];
        for (int i = 0; i < len; i++) pixels[i] = buf.readInt();
        return new SkinUpdatePacket(pixels);
    }

    // ── Handler ───────────────────────────────────────────────────────────────

    public static void handle(SkinUpdatePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            SkinDataCapability.get(player).load(
                    pixelsToNbt(msg.pixels)
            );
            SkinPainterMod.LOGGER.debug("Received skin update from {}", player.getName().getString());

            // Broadcast to nearby players so they see the updated overlay
            ModNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new SkinSyncPacket(player.getUUID(), msg.pixels)
            );
        });
        ctx.setPacketHandled(true);
    }

    private static net.minecraft.nbt.CompoundTag pixelsToNbt(int[] pixels) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("SkinPixels", new net.minecraft.nbt.IntArrayTag(pixels));
        return tag;
    }
}
