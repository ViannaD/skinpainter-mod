package com.skinpainter.common.capability;

import com.skinpainter.SkinPainterMod;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class SkinDataCapability {

    public static final Capability<SkinData> SKIN_DATA = CapabilityManager.get(new CapabilityToken<>(){});
    public static final ResourceLocation ID = new ResourceLocation(SkinPainterMod.MOD_ID, "skin_data");

    // ── Event: attach to every player ────────────────────────────────────────

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            SkinDataProvider provider = new SkinDataProvider();
            event.addCapability(ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    public static SkinData get(Player player) {
        return player.getCapability(SKIN_DATA).orElseThrow(() ->
                new IllegalStateException("SkinData capability not present on " + player.getName().getString()));
    }

    // ── Provider ─────────────────────────────────────────────────────────────

    public static class SkinDataProvider implements ICapabilitySerializable<CompoundTag> {
        private final SkinData data = new SkinData();
        private final LazyOptional<SkinData> optional = LazyOptional.of(() -> data);

        @Nonnull
        @Override
        public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
            return SKIN_DATA.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save(new CompoundTag());
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }

        public void invalidate() {
            optional.invalidate();
        }
    }
}
