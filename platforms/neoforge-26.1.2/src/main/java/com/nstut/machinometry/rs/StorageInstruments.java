package com.nstut.machinometry.rs;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Dial.MOD)
public final class StorageInstruments {
    static final String FLUID_UNIT = "mB";
    static final String ENERGY_UNIT = "FE";
    static final int BUCKET = 1000;

    public StorageInstruments(IEventBus bus) {
        var blocks = DeferredRegister.createBlocks(Dial.MOD);
        var items = DeferredRegister.createItems(Dial.MOD);
        for (Dial dial : Dial.values()) {
            var block = blocks.register(dial.path(), dial::create);
            items.registerSimpleBlockItem(block);
        }
        blocks.register(bus);
        items.register(bus);
        var tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("redstone_blocks"));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(tab)) items.getEntries().forEach(item -> {
                    if (((com.nstut.machinometry.api.ProbeBlock) ((net.minecraft.world.item.BlockItem) item.get()).getBlock()).primaryMode()) event.accept(item.get());
                });
        });
    }
}
