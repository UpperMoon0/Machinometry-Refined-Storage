package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.refinedmods.refinedstorage.RSItems;
import com.refinedmods.refinedstorage.item.PatternItem;
import com.refinedmods.refinedstorage.tile.CrafterTile;
import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.tile.ControllerTile;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Dial.MOD)
public final class NetworkSmoke {
    private static int age;
    private static boolean sawProgress;
    private static BlockPos controller;
    static volatile boolean passed;

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void place(ServerWorld level, BlockPos pos, String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        // Real RS storage attaches its backing disk in the placement callback.
        block.setPlacedBy(level, pos, level.getBlockState(pos), null, new ItemStack(block));
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_refined_storage.smoke") || passed) return;
        ServerWorld level = ServerLifecycleHooks.getCurrentServer().overworld();
        if (level == null || (!level.getServer().isDedicatedServer() && level.players().isEmpty())) return;
        if (controller == null) controller = level.getSharedSpawnPos().offset(3, 4, 0);
        BlockPos storage = controller.east();
        BlockPos input = controller.north();
        BlockPos output = storage.north();
        BlockPos waterInput = controller.west().north();
        BlockPos waterOutput = storage.east().north();
        if (++age == 1) {
            place(level, storage, "refinedstorage:1k_storage_block");
            place(level, storage.east(), "refinedstorage:1k_storage_block");
            place(level, controller.west(), "refinedstorage:64k_fluid_storage_block");
            place(level, controller, "refinedstorage:creative_controller");
            place(level, waterInput, Dial.MOD + ":fluid_insertion");
            place(level, waterOutput, Dial.MOD + ":fluid_extraction");
            place(level, input, Dial.MOD + ":item_insertion");
            place(level, output, Dial.MOD + ":item_extraction");
        } else if (age == 55) {
            INetwork network = ((ControllerTile) level.getBlockEntity(controller)).getNetwork();
            check(network.canRun(), "Network offline");
            ItemStack stone = new ItemStack(Items.STONE);
            check(network.insertItem(stone, 30, Action.SIMULATE).isEmpty(), "Simulation refused");
            check(network.insertItem(stone, 2100, Action.PERFORM).getCount() == 100, "Partial insertion failed");
            check(network.insertItem(stone, 10, Action.PERFORM).getCount() == 10, "Expected full disks");
            FluidStack water = new FluidStack(Fluids.WATER, 1);
            check(network.insertFluid(water, 100, Action.SIMULATE).isEmpty(), "Simulated fill failed");
            check(network.insertFluid(water, 4100, Action.PERFORM).isEmpty(), "Fill failed");
            check(network.extractFluid(water, 100, Action.SIMULATE).getAmount() == 100, "Simulated drain failed");
            check(network.extractFluid(water, 5000, Action.PERFORM).getAmount() == 4100, "Partial drain failed");
            check(network.extractItem(stone, 4, Action.SIMULATE).getCount() == 4, "Simulated extraction failed");
            check(network.extractItem(stone, 4, Action.PERFORM).getCount() == 4, "Extraction failed");
        } else if (age == 70) {
            ProbeBlockEntity in = (ProbeBlockEntity) level.getBlockEntity(input);
            ProbeBlockEntity out = (ProbeBlockEntity) level.getBlockEntity(output);
            ProbeBlockEntity fill = (ProbeBlockEntity) level.getBlockEntity(waterInput);
            ProbeBlockEntity drain = (ProbeBlockEntity) level.getBlockEntity(waterOutput);
            check(fill.reading().available() && fill.reading().value().intValueExact() == 4100, "Wrong fill rate");
            check(drain.reading().available() && drain.reading().value().intValueExact() == 4100, "Wrong drain rate");
            check(in.reading().available() && in.reading().value().intValueExact() == 2000, "Wrong insertion rate");
            check(out.reading().available() && out.reading().value().intValueExact() == 4, "Wrong extraction rate");
            level.setBlockAndUpdate(controller, Blocks.AIR.defaultBlockState());
        } else if (age == 95) {
            check(!((ProbeBlockEntity) level.getBlockEntity(input)).reading().available(), "Stale controller");
            place(level, controller, "refinedstorage:creative_controller");
            place(level, controller.south(), "refinedstorage:crafter");
            place(level, input, Dial.MOD + ":crafting_monitor");
        } else if (age == 170) {
            CrafterTile crafter = (CrafterTile) level.getBlockEntity(controller.south());
            ItemStack pattern = new ItemStack(RSItems.PATTERN.get());
            PatternItem.setToCurrentVersion(pattern);
            PatternItem.setProcessing(pattern, false);
            PatternItem.setInputSlot(pattern, 0, new ItemStack(Items.OAK_LOG));
            crafter.getNode().getPatternInventory().setStackInSlot(0, pattern);
        } else if (age == 200) {
            INetwork network = ((ControllerTile) level.getBlockEntity(controller)).getNetwork();
            check(Monitor.sample(level.getBlockEntity(controller.south()), age, Dial.CRAFTER_SLOTS)
                    .value().intValueExact() == 1, "Incorrect occupied pattern slots");
            check(network.getCraftingManager().getPatterns().size() == 1, "Pattern not indexed");
            check(network.extractItem(new ItemStack(Items.STONE), 128, Action.PERFORM).getCount() == 128,
                    "Could not free crafting space");
            check(network.insertItem(new ItemStack(Items.OAK_LOG), 16, Action.PERFORM).isEmpty(), "Logs refused");
            check(network.getCraftingManager().request(controller, new ItemStack(Items.OAK_PLANKS), 64) != null,
                    "Task rejected");
        } else if (age > 200) {
            INetwork network = ((ControllerTile) level.getBlockEntity(controller)).getNetwork();
            ProbeBlockEntity tasks = (ProbeBlockEntity) level.getBlockEntity(input);
            check(age < 1000, "Timed out waiting for crafted planks");
            if (!tasks.reading().available()) return;
            if (tasks.reading().value().intValueExact() == 1) {
                com.nstut.machinometry.api.Reading progress = Monitor.sample(level.getBlockEntity(controller.south()), level.getGameTime(), Dial.CRAFTING_PROGRESS);
                sawProgress |= progress.available() && progress.value().signum() > 0 && progress.value().intValue() < 100;
                return;
            }
            if (!network.getCraftingManager().getTasks().isEmpty()
                    || network.extractItem(new ItemStack(Items.OAK_PLANKS), 64, Action.SIMULATE).getCount() != 64) return;
            check(sawProgress, "Missing live crafting progress");
            System.out.println("MACHINOMETRY_RS_1165_TRANSFER_PASS");
            System.out.println("MACHINOMETRY_RS_1165_CRAFT_PASS");
            passed = true;
            if (level.getServer().isDedicatedServer()) level.getServer().halt(false);
        }
    }
}
