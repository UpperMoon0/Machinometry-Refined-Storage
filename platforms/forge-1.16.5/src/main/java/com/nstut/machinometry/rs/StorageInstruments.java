package com.nstut.machinometry.rs;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(Dial.MOD)
public final class StorageInstruments {
    static final String FLUID_UNIT = "mB";
    static final String ENERGY_UNIT = "FE";
    static final int BUCKET = 1000;
    public StorageInstruments() {
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, Dial.MOD);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, Dial.MOD);
        for (Dial dial : Dial.values()) {
            RegistryObject<Block> block = blocks.register(dial.path(), dial::create);
            items.register(dial.path(), () -> new BlockItem(block.get(), ((com.nstut.machinometry.api.ProbeBlock) block.get()).primaryMode() ? new Item.Properties().tab(ItemGroup.TAB_REDSTONE) : new Item.Properties()));
        }
        blocks.register(FMLJavaModLoadingContext.get().getModEventBus());
        items.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
