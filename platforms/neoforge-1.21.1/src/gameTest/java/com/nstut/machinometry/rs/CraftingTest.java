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
