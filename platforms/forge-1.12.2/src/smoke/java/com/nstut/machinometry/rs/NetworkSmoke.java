package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.raoulvdberge.refinedstorage.RSItems;
import com.raoulvdberge.refinedstorage.item.ItemPattern;
import com.raoulvdberge.refinedstorage.tile.TileCrafter;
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
    private static boolean sawProgress;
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
            for (int i = 2; i <= 3; i++) {
                machine(world, controller.east(i), "storage", 0);
                machine(world, controller.west(i), "fluid_storage", 0);
                install(world, controller.east(i).north(), i == 2 ? Dial.ITEM_INSERTION : Dial.ITEM_EXTRACTION);
                install(world, controller.west(i).north(), i == 2 ? Dial.FLUID_INSERTION : Dial.FLUID_EXTRACTION);
            }
            install(world, controller.north(), Dial.NODE_ACTIVITY);
            install(world, items.north(), Dial.ITEM_STOCK);
            install(world, fluids.north(), Dial.FLUID_STOCK);
        } else if (age == 60) {
            TileController network = (TileController) world.getTileEntity(controller);
            check(network.canRun(), "Controller offline");
            assertReading(world, controller.north(), 1);
            network.insertItem(new ItemStack(Blocks.STONE), 20, Action.SIMULATE);
            network.insertItem(new ItemStack(Blocks.STONE, 0), 11, Action.PERFORM);
            network.insertItem(new ItemStack(Blocks.STONE), 35, Action.PERFORM);
            network.insertFluid(new FluidStack(FluidRegistry.WATER, 1), 4100, Action.PERFORM);
            network.extractItem(new ItemStack(Blocks.STONE), 10, Action.SIMULATE);
            network.extractItem(new ItemStack(Blocks.STONE), 8, Action.PERFORM);
            network.extractFluid(new FluidStack(FluidRegistry.WATER, 1), 6000, Action.PERFORM);
        } else if (age == 61) {
            TileController network = (TileController) world.getTileEntity(controller);
            Dial[] lanes = {Dial.ITEM_INSERTION, Dial.ITEM_EXTRACTION, Dial.FLUID_INSERTION, Dial.FLUID_EXTRACTION};
            int[] expected = {35, 8, 4100, 4100};
            for (int i = 0; i < lanes.length; i++) {
                com.nstut.machinometry.api.Reading actual = Monitor.sample(network, world.getTotalWorldTime(), lanes[i]);
                check(actual.available() && actual.value().intValueExact() == expected[i], "Incorrect " + lanes[i] + " " + actual.value());
            }
        } else if (age == 105) {
            for (int i = 2; i <= 3; i++) {
                assertReading(world, controller.east(i).north(), 0);
                assertReading(world, controller.west(i).north(), 0);
            }
            assertReading(world, items.north(), 27);
            assertReading(world, fluids.north(), 0);
            world.setBlockToAir(controller);
        } else if (age == 145) {
            check(!((ProbeBlockEntity) world.getTileEntity(controller.north())).reading().available(), "Stale data");
            machine(world, controller, "controller", 1);
            machine(world, controller.south(), "crafter", 0);
            install(world, controller.north(), Dial.CRAFTING_MONITOR);
        } else if (age == 170) {
            TileCrafter crafter = (TileCrafter) world.getTileEntity(controller.south());
            ItemStack pattern = new ItemStack(RSItems.PATTERN);
            ItemPattern.setVersion(pattern);
            ItemPattern.setOredict(pattern, false);
            ItemPattern.setProcessing(pattern, false);
            ItemPattern.setInputSlot(pattern, 0, new ItemStack(Blocks.LOG));
            crafter.getNode().getPatternInventory().setStackInSlot(0, pattern);
        } else if (age == 200) {
            TileController network = (TileController) world.getTileEntity(controller);
            check(Monitor.sample(world.getTileEntity(controller.south()), age, Dial.CRAFTER_SLOTS)
                    .value().intValueExact() == 1, "Incorrect occupied pattern slots");
            check(network.getCraftingManager().getPatterns().size() == 1, "Pattern not indexed");
            check(network.insertItem(new ItemStack(Blocks.LOG), 16, Action.PERFORM) == null, "Logs refused");
            check(network.getCraftingManager().request(controller, new ItemStack(Blocks.PLANKS), 64) != null,
                    "Task rejected");
        } else if (age > 200) {
            TileController network = (TileController) world.getTileEntity(controller);
            ProbeBlockEntity tasks = (ProbeBlockEntity) world.getTileEntity(controller.north());
            check(age < 1000, "Timed out waiting for crafted planks");
            if (!tasks.reading().available()) return;
            if (tasks.reading().value().intValueExact() == 1) {
                com.nstut.machinometry.api.Reading progress = Monitor.sample(world.getTileEntity(controller.south()), world.getTotalWorldTime(), Dial.CRAFTING_PROGRESS);
                sawProgress |= progress.available() && progress.value().signum() > 0 && progress.value().intValue() < 100;
                return;
            }
            if (!network.getCraftingManager().getTasks().isEmpty()) return;
            ItemStack planks = network.extractItem(new ItemStack(Blocks.PLANKS), 64, Action.SIMULATE);
            if (planks == null || planks.getCount() != 64) return;
            check(sawProgress, "Missing live crafting progress");
            System.out.println("MACHINOMETRY_RS_1122_TRANSFER_PASS");
            System.out.println("MACHINOMETRY_RS_1122_STOCK_PASS");
            System.out.println("MACHINOMETRY_RS_1122_CRAFT_PASS");
            passed = true;
        }
    }
}
