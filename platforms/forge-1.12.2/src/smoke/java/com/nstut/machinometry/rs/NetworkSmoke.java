package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.raoulvdberge.refinedstorage.api.util.Action;
import com.raoulvdberge.refinedstorage.tile.TileController;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Dial.MOD)
public final class NetworkSmoke {
    private static int age;
    private static BlockPos controller;
    static volatile boolean passed;

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void machine(WorldServer world, BlockPos pos, String id, int meta) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("refinedstorage", id));
        world.setBlockState(pos, block.getStateFromMeta(meta));
        block.onBlockPlacedBy(world, pos, world.getBlockState(pos), null, new ItemStack(block, 1, meta));
    }

    private static void install(WorldServer world, BlockPos pos, Dial dial) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Dial.MOD, dial.path()));
        world.setBlockState(pos, block.getDefaultState());
    }

    private static void assertReading(WorldServer world, BlockPos pos, int expected) {
        ProbeBlockEntity gauge = (ProbeBlockEntity) world.getTileEntity(pos);
        check(gauge.reading().available() && gauge.reading().value().intValueExact() == expected,
                pos + " expected " + expected + " got " + (gauge.reading().available() ? gauge.reading().value() : "unavailable"));
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || passed || !Boolean.getBoolean("machinometry_refined_storage.smoke")) return;
        WorldServer world = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        if (world == null || world.playerEntities.isEmpty()) return;
        if (controller == null) controller = world.getSpawnPoint().add(3, 4, 0);
        BlockPos items = controller.east();
        BlockPos fluids = controller.west();
        if (++age == 1) {
            machine(world, controller, "controller", 1);
            machine(world, items, "storage", 0);
            machine(world, fluids, "fluid_storage", 0);
            install(world, controller.north(), Dial.NODE_ACTIVITY);
            install(world, items.north(), Dial.ITEM_STOCK);
            install(world, fluids.north(), Dial.FLUID_STOCK);
        } else if (age == 60) {
            TileController network = (TileController) world.getTileEntity(controller);
            check(network.canRun(), "Controller offline");
            assertReading(world, controller.north(), 1);
            network.insertItem(new ItemStack(Blocks.STONE), 20, Action.SIMULATE);
            network.insertItem(new ItemStack(Blocks.STONE), 35, Action.PERFORM);
            network.insertFluid(new FluidStack(FluidRegistry.WATER, 1), 4100, Action.PERFORM);
        } else if (age == 105) {
            assertReading(world, items.north(), 35);
            assertReading(world, fluids.north(), 4100);
            world.setBlockToAir(controller);
        } else if (age == 145) {
            check(!((ProbeBlockEntity) world.getTileEntity(controller.north())).reading().available(), "Stale data");
            System.out.println("MACHINOMETRY_RS_1122_STOCK_PASS");
            passed = true;
        }
    }
}
