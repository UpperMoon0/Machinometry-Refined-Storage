package com.nstut.machinometry.rs;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

public final class StorageInstruments implements ModInitializer {
    static final String FLUID_UNIT = "droplets";
    static final String ENERGY_UNIT = "E";
    static final int BUCKET = 81000;

    @Override public void onInitialize() {
        var tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("redstone_blocks"));
        for (Dial dial : Dial.values()) {
            var name = Identifier.fromNamespaceAndPath(Dial.MOD, dial.path());
            var block = Registry.register(BuiltInRegistries.BLOCK, name, dial.create());
            var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name))
                    .useBlockDescriptionPrefix();
            var item = Registry.register(BuiltInRegistries.ITEM, name, new BlockItem(block, properties));
            if (((com.nstut.machinometry.api.ProbeBlock) block).primaryMode()) CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.accept(item));
        }
    }
}
