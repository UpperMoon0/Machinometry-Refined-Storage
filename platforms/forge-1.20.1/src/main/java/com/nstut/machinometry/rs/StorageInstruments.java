package com.nstut.machinometry.rs;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;

@Mod(Dial.MOD)
public final class StorageInstruments {
    static final String FLUID_UNIT = "mB";
    static final String ENERGY_UNIT = "FE";
    static final int BUCKET = 1000;
    public StorageInstruments() {
        IEventBus bus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, Dial.MOD);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, Dial.MOD);
        for (Dial dial : Dial.values()) {
            var block = blocks.register(dial.path(), dial::create);
            items.register(dial.path(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        blocks.register(bus);
        items.register(bus);
        bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS)) {
                items.getEntries().forEach(item -> {
                    if (((com.nstut.machinometry.api.ProbeBlock) ((net.minecraft.world.item.BlockItem) item.get()).getBlock()).primaryMode()) event.accept(item.get());
                });
            }
        });
    }
}
