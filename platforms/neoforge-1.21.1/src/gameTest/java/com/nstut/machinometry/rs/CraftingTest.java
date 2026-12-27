package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.autocrafting.CraftingPatternState;
import com.refinedmods.refinedstorage.common.autocrafting.autocrafter.AutocrafterBlockEntity;
import com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity;
import com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternType;
import com.refinedmods.refinedstorage.common.content.Blocks;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.refinedmods.refinedstorage.common.storage.ItemStorageVariant;
import com.refinedmods.refinedstorage.common.storage.FluidStorageVariant;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import net.minecraft.world.level.material.Fluids;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.List;

@GameTestHolder(Dial.MOD)
@PrefixGameTestTemplate(false)
public final class CraftingTest {
    @GameTest(template = "empty", timeoutTicks = 180)
    public static void committedTransfers(GameTestHelper helper) {
        var blocks = Blocks.INSTANCE;
        var items = new BlockPos(1, 1, 2);
        var fluid = items.east();
        helper.setBlock(items.below(), blocks.getCreativeController().getDefault());
        helper.setBlock(items, blocks.getItemStorageBlock(ItemStorageVariant.ONE_K));
        helper.setBlock(fluid, blocks.getFluidStorageBlock(FluidStorageVariant.SIXTY_FOUR_B));
        var storageBlock = (StorageBlockBlockEntity) helper.getBlockEntity(items);
        var ends = List.of(items.north(), items.above(), fluid.north(), fluid.above());
        var dials = List.of(Dial.ITEM_INSERTION, Dial.ITEM_EXTRACTION, Dial.FLUID_INSERTION, Dial.FLUID_EXTRACTION);
        for (int i = 0; i < ends.size(); i++) {
            var gauge = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(Dial.MOD, dials.get(i).path()));
            helper.setBlock(ends.get(i), gauge.defaultBlockState().setValue(com.nstut.machinometry.api.ProbeBlock.FACING,
                    (i & 1) == 0 ? Direction.NORTH : Direction.UP));
        }
        var probes = ends.stream().map(pos -> (ProbeBlockEntity) helper.getBlockEntity(pos)).toList();
        var log = new ItemResource(Items.OAK_LOG);
        var water = new FluidResource(Fluids.WATER);
        helper.startSequence().thenWaitUntil(() -> {
            for (var probe : probes) helper.assertTrue(probe.reading().available()
                    && probe.reading().value().signum() == 0, "Waiting for zero after warmup");
        }).thenExecute(() -> {
            var network = storageBlock.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var storage = network.getComponent(StorageNetworkComponent.class);
            helper.assertTrue(storage.insert(log, 30, Action.SIMULATE, Actor.EMPTY) == 30, "Simulated items");
            helper.assertTrue(storage.insert(log, 1100, Action.EXECUTE, Actor.EMPTY) == 1024, "Partially accepted items");
            helper.assertTrue(storage.insert(log, 20, Action.EXECUTE, Actor.EMPTY) == 0, "Rejected items");
            helper.assertTrue(storage.extract(log, 30, Action.SIMULATE, Actor.EMPTY) == 30, "Simulated withdrawal");
            helper.assertTrue(storage.extract(log, 32, Action.EXECUTE, Actor.EMPTY) == 32, "Withdrawn items");
            helper.assertTrue(storage.insert(water, 500, Action.SIMULATE, Actor.EMPTY) == 500, "Simulated water");
            helper.assertTrue(storage.insert(water, 4100, Action.EXECUTE, Actor.EMPTY) == 4100, "Stored water");
            helper.assertTrue(storage.extract(water, 5000, Action.EXECUTE, Actor.EMPTY) == 4100, "Partial withdrawal");
        }).thenWaitUntil(() -> {
            int[] expected = {1024, 32, 4100, 4100};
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

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void craftAndObserve(GameTestHelper helper) {
        var blocks = Blocks.INSTANCE;
        BlockPos machine = new BlockPos(2, 2, 2);
        BlockPos gauge = machine.north();
        helper.setBlock(machine.west().below(), blocks.getCreativeController().getDefault());
        helper.setBlock(machine.west(), blocks.getItemStorageBlock(ItemStorageVariant.ONE_K));
        helper.setBlock(machine, blocks.getAutocrafter().getDefault().rotated(Direction.DOWN));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(Dial.MOD, "crafting_monitor")));
        var crafter = (AutocrafterBlockEntity) helper.getBlockEntity(machine);
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        var pattern = PatternGridBlockEntity.createPatternStack(PatternType.CRAFTING);
        var matrix = CraftingInput.ofPositioned(1, 1, List.of(Items.OAK_LOG.getDefaultInstance()));
        pattern.set(DataComponents.INSTANCE.getCraftingPatternState(), new CraftingPatternState(false, matrix));
        // Test fixture only. RS keeps this menu inventory package-private.
        try {
            var method = AutocrafterBlockEntity.class.getDeclaredMethod("getPatternContainer");
            method.setAccessible(true);
            ((net.minecraft.world.Container) method.invoke(crafter)).setItem(0, pattern);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Unable to seed the pattern inventory", failure);
        }
        var output = new ItemResource(Items.OAK_PLANKS);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(probe.reading().available(), "Waiting for the network");
            var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var crafting = network.getComponent(AutocraftingNetworkComponent.class);
            helper.assertTrue(!crafting.getPatternsByOutput(output).isEmpty(), "Pattern not indexed");
        }).thenExecute(() -> {
            var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var storage = network.getComponent(StorageNetworkComponent.class);
            long inserted = storage.insert(new ItemResource(Items.OAK_LOG), 16, Action.EXECUTE, Actor.EMPTY);
            helper.assertTrue(inserted == 16, "Storage rejected logs");
            network.getComponent(AutocraftingNetworkComponent.class).startTask(output, 64, Actor.EMPTY, false, CancellationToken.NONE);
        }).thenWaitUntil(() -> helper.assertTrue(probe.reading().value().intValueExact() == 1, "No active task"))
          .thenWaitUntil(() -> {
              var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
              helper.assertTrue(network.getComponent(StorageNetworkComponent.class).get(output) == 64, "Output incomplete");
              helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0, "Stale task");
          }).thenSucceed();
    }
}
