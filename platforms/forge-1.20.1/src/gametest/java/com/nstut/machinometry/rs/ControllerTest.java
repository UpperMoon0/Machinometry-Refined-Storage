package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.refinedmods.refinedstorage.blockentity.ControllerBlockEntity;
import com.refinedmods.refinedstorage.api.util.Action;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Dial.MOD)
@PrefixGameTestTemplate(false)
public final class ControllerTest {
    @GameTest(template = "bench", timeoutTicks = 200)
    public static void committedTransfers(GameTestHelper helper) {
        var items = new BlockPos(1, 1, 2);
        var fluid = items.east();
        var controllerPos = items.below();
        // RS 1.12.4 keeps 1000 items per 1k block. The second block exercises
        // the mutable remainder passed to each successive storage.
        for (var pos : List.of(items, items.west(), fluid)) {
            var id = pos.equals(fluid) ? "64k_fluid_storage_block" : "1k_storage_block";
            var block = BuiltInRegistries.BLOCK.get(new ResourceLocation("refinedstorage", id));
            helper.setBlock(pos, block);
            block.setPlacedBy(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), null, new ItemStack(block));
        }
        var block = BuiltInRegistries.BLOCK.get(new ResourceLocation("refinedstorage", "creative_controller"));
        helper.setBlock(controllerPos, block);
        block.setPlacedBy(helper.getLevel(), helper.absolutePos(controllerPos), helper.getBlockState(controllerPos), null, new ItemStack(block));
        var controller = (ControllerBlockEntity) helper.getBlockEntity(controllerPos);
        var ends = List.of(items.north(), items.above(), fluid.north(), fluid.above());
        var dials = List.of(Dial.ITEM_INSERTION, Dial.ITEM_EXTRACTION, Dial.FLUID_INSERTION, Dial.FLUID_EXTRACTION);
        for (int i = 0; i < ends.size(); i++) {
            var gauge = BuiltInRegistries.BLOCK.get(new ResourceLocation(Dial.MOD, dials.get(i).path()));
            helper.setBlock(ends.get(i), gauge.defaultBlockState().setValue(com.nstut.machinometry.api.ProbeBlock.FACING,
                    (i & 1) == 0 ? Direction.NORTH : Direction.UP));
        }
        var probes = ends.stream().map(pos -> (ProbeBlockEntity) helper.getBlockEntity(pos)).toList();
        var log = new ItemStack(Items.OAK_LOG);
        var water = new FluidStack(Fluids.WATER, 1);
        helper.startSequence().thenWaitUntil(() -> {
            for (var probe : probes) helper.assertTrue(probe.reading().available()
                    && probe.reading().value().signum() == 0, "Waiting for zero after warmup");
        }).thenExecute(() -> {
            var network = controller.getNetwork();
            helper.assertTrue(network.insertItem(log, 30, Action.SIMULATE).isEmpty(), "Simulated items");
            helper.assertTrue(network.insertItem(log, 2100, Action.PERFORM).getCount() == 100, "Partial insertion");
            helper.assertTrue(network.insertItem(log, 20, Action.PERFORM).getCount() == 20, "Rejected items");
            helper.assertTrue(network.extractItem(log, 30, Action.SIMULATE).getCount() == 30, "Simulated withdrawal");
            helper.assertTrue(network.extractItem(log, 32, Action.PERFORM).getCount() == 32, "Withdrawn items");
            helper.assertTrue(network.insertFluid(water, 500, Action.SIMULATE).isEmpty(), "Simulated water");
            helper.assertTrue(network.insertFluid(water, 4100, Action.PERFORM).isEmpty(), "Stored water");
            helper.assertTrue(network.extractFluid(water, 5000, Action.PERFORM).getAmount() == 4100, "Partial withdrawal");
        }).thenWaitUntil(() -> {
            int[] expected = {2000, 32, 4100, 4100};
            for (int i = 0; i < probes.size(); i++) {
                var reading = probes.get(i).reading();
                helper.assertTrue(reading.available() && reading.value().intValueExact() == expected[i],
                        dials.get(i) + " reported " + reading);
            }
        }).thenWaitUntil(() -> {
            for (var probe : probes) helper.assertTrue(probe.reading().available()
                    && probe.reading().value().signum() == 0, "Expired transfer retained");
        }).thenSucceed();
    }

    @GameTest(template = "bench", timeoutTicks = 100)
    public static void reserveAndDisconnect(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos machine = gauge.south();
        helper.setBlock(machine, BuiltInRegistries.BLOCK.get(new ResourceLocation("refinedstorage:controller")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(new ResourceLocation(Dial.MOD, "energy_reserve")));
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        var controller = (ControllerBlockEntity) helper.getBlockEntity(machine);
        helper.runAfterDelay(5, () -> {
            var storage = controller.getNetwork().getEnergyStorage();
            helper.assertTrue(storage.receiveEnergy(5000, false) > 0, "Controller rejected power");
        });
        helper.runAfterDelay(25, () -> {
            var storage = controller.getNetwork().getEnergyStorage();
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() > 0, "Missing reserve");
            helper.assertTrue(probe.reading().capacity().intValueExact() == storage.getMaxEnergyStored(), "Capacity");
            helper.setBlock(machine, Blocks.AIR);
        });
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(!probe.reading().available(), "Stale reading after controller removal");
            helper.succeed();
        });
    }
}
