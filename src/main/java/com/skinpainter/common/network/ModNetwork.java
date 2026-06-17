package com.skinpainter.common.network;

import com.skinpainter.SkinPainterMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SkinPainterMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;

        // Client → Server: player sends their new skin pixels
        CHANNEL.registerMessage(id++,
                SkinUpdatePacket.class,
                SkinUpdatePacket::encode,
                SkinUpdatePacket::decode,
                SkinUpdatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // Server → Client: broadcast updated skin to nearby players
        CHANNEL.registerMessage(id++,
                SkinSyncPacket.class,
                SkinSyncPacket::encode,
                SkinSyncPacket::decode,
                SkinSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
