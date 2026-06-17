package com.skinpainter.common.item;

import com.skinpainter.SkinPainterMod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SkinPainterMod.MOD_ID);

    public static final RegistryObject<Item> MAGIC_BRUSH = ITEMS.register("magic_brush",
            () -> new MagicBrushItem(new Item.Properties().stacksTo(1)));
}
