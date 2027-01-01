package com.nstut.machinometry.rs;

import java.util.EnumMap;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = Dial.MOD, name = "Machinometry: Refined Storage", version = "0.0.3",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:machinometry@[0.1.2,);required-after:refinedstorage@[1.6.16,)")
@Mod.EventBusSubscriber(modid = Dial.MOD)
public final class StorageInstruments {
    static final String FLUID_UNIT = "mB";
    static final String ENERGY_UNIT = "FE";
    static final int BUCKET = 1000;
    private static final EnumMap<Dial, Block> DIALS = new EnumMap<>(Dial.class);

    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for (Dial meter : Dial.values()) {
            Block block = meter.create().setRegistryName(Dial.MOD, meter.path())
                    .setTranslationKey(Dial.MOD + "." + meter.path());
            if (((com.nstut.machinometry.api.ProbeBlock) block).primaryMode()) block.setCreativeTab(CreativeTabs.REDSTONE);
            event.getRegistry().register(block);
            DIALS.put(meter, block);
        }
    }

    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for (Block block : DIALS.values()) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @Mod.EventBusSubscriber(modid = Dial.MOD, value = Side.CLIENT)
    public static final class Client {
        @SubscribeEvent public static void models(ModelRegistryEvent event) {
            for (Block block : DIALS.values()) {
                ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0,
                        new ModelResourceLocation(block.getRegistryName(), "inventory"));
            }
        }
    }
}
