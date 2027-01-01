package com.nstut.machinometry.rs;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class StorageInstruments implements ModInitializer {
    static final String FLUID_UNIT = "droplets";
    static final String ENERGY_UNIT = "E";
    static final int BUCKET = 81000;

    @Override public void onInitialize() {
        for (Dial dial : Dial.values()) {
            var name = ResourceLocation.fromNamespaceAndPath(Dial.MOD, dial.path());
            var block = Registry.register(BuiltInRegistries.BLOCK, name, dial.create());
            var item = Registry.register(BuiltInRegistries.ITEM, name, new BlockItem(block, new Item.Properties()));
            if (((com.nstut.machinometry.api.ProbeBlock) block).primaryMode()) ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS)
                    .register(entries -> entries.accept(item));
        }
    }
}
