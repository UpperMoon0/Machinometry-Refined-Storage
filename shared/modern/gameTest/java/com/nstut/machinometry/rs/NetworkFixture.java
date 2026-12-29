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
import com.refinedmods.refinedstorage.common.storage.StorageTypes;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.storage.FluidStorageVariant;
import com.refinedmods.refinedstorage.common.storage.diskdrive.AbstractDiskDriveBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import net.minecraft.world.level.material.Fluids;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.List;
import java.util.Optional;
import com.refinedmods.refinedstorage.common.autocrafting.ProcessingPatternState;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.storagemonitor.StorageMonitorBlockEntity;
import com.refinedmods.refinedstorage.common.networking.WirelessTransmitterBlockEntity;

final class NetworkFixture {
    private static Block gauge(Dial dial) {
        // Minecraft 26 replaced ResourceLocation with Identifier.
        String id = Dial.MOD + ":" + dial.path();
        return BuiltInRegistries.BLOCK.stream()
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).toString().equals(id))
                .findFirst().orElseThrow();
    }

    // Run -PoffsetTests against an offset-capable foundation. The older pinned
    // versions still exercise the adjacent two-drive layout.
    private static List<ProbeBlockEntity> mixedDrivePanel(GameTestHelper helper, BlockPos drive) {
        var bank = new java.util.ArrayList<ProbeBlockEntity>();
        var meters = List.of(Dial.ITEM_DISK_EXHAUSTION, Dial.ITEM_DISK_DEPLETION,
                Dial.FLUID_DISK_EXHAUSTION, Dial.FLUID_DISK_DEPLETION, Dial.ITEM_DISK_CAPACITY,
                Dial.FLUID_DISK_CAPACITY, Dial.DISK_OCCUPANCY, Dial.SATURATION_ALARM);
        try {
            var bind = ProbeBlockEntity.class.getMethod("bind", BlockPos.class, Direction.class);
            for (int i = 0; i < meters.size(); i++) {
                var point = new BlockPos(4 + i % 4, 1 + i / 4, 3);
                helper.setBlock(point, gauge(meters.get(i)));
                var panel = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(point));
                helper.assertTrue((boolean) bind.invoke(panel, helper.absolutePos(drive), Direction.WEST),
                        "Cannot bind " + meters.get(i));
                bank.add(panel);
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Expected offset-capable Machinometry", ex);
        }
        return bank;
    }

    static void committedTransfers(GameTestHelper helper) {
        var blocks = Blocks.INSTANCE;
        var items = new BlockPos(1, 1, 2);
        var fluid = items.east();
        helper.setBlock(items.below(), blocks.getCreativeController().getDefault());
        helper.setBlock(items, blocks.getDiskDrive());
        helper.setBlock(fluid, blocks.getDiskDrive());
        var storageBlock = (AbstractDiskDriveBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(items));
        var fluidDrive = (AbstractDiskDriveBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(fluid));
        var disks = com.refinedmods.refinedstorage.common.content.Items.INSTANCE;
        // A plain disk stack has no backing storage until its first inventory tick
        // on a player. Register the same native stores in this playerless server.
        var repository = RefinedStorageApi.INSTANCE.getStorageRepository(helper.getLevel());
        var itemId = java.util.UUID.randomUUID();
        var fluidId = java.util.UUID.randomUUID();
        repository.set(itemId, StorageTypes.ITEM.create(ItemStorageVariant.ONE_K.getCapacity(), repository::markAsChanged));
        repository.set(fluidId, StorageTypes.FLUID.create(FluidStorageVariant.SIXTY_FOUR_B.getCapacity(), repository::markAsChanged));
        var itemDisk = disks.getItemStorageDisk(ItemStorageVariant.ONE_K).getDefaultInstance();
        var fluidDisk = disks.getFluidStorageDisk(FluidStorageVariant.SIXTY_FOUR_B).getDefaultInstance();
        itemDisk.set(DataComponents.INSTANCE.getStorageReference(), itemId);
        fluidDisk.set(DataComponents.INSTANCE.getStorageReference(), fluidId);
        var ends = List.of(items.north(), items.above(), fluid.north(), fluid.above());
        var dials = List.of(Dial.ITEM_INSERTION, Dial.ITEM_EXTRACTION, Dial.FLUID_INSERTION, Dial.FLUID_EXTRACTION);
        for (int i = 0; i < ends.size(); i++) {
            var gauge = gauge(dials.get(i));
            helper.setBlock(ends.get(i), gauge.defaultBlockState().setValue(com.nstut.machinometry.api.ProbeBlock.FACING,
                    (i & 1) == 0 ? Direction.NORTH : Direction.UP));
        }
        var probes = ends.stream().map(pos -> (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos))).toList();
        var log = new ItemResource(Items.OAK_LOG);
        var water = new FluidResource(Fluids.WATER);
        var bank = Boolean.getBoolean("machinometry.testOffsets")
                ? mixedDrivePanel(helper, items) : List.<ProbeBlockEntity>of();
        var sequence = helper.startSequence().thenWaitUntil(() -> {
            // RS ignores inventory change notifications during placement until the
            // node has joined a network. Insert through the live drives as a player would.
            var itemNode = storageBlock.getContainerProvider().getContainers().iterator().next().getNode();
            var fluidNode = fluidDrive.getContainerProvider().getContainers().iterator().next().getNode();
            helper.assertTrue(itemNode.getNetwork() != null
                    && itemNode.getNetwork() == fluidNode.getNetwork(), "Waiting for connected drives");
        }).thenExecute(() -> {
            storageBlock.getDiskInventory().setItem(0, itemDisk);
            if (bank.isEmpty()) fluidDrive.getDiskInventory().setItem(0, fluidDisk);
            else storageBlock.getDiskInventory().setItem(1, fluidDisk);
        }).thenWaitUntil(() -> {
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
        }).thenExecute(() -> {
            var network = storageBlock.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var storage = network.getComponent(StorageNetworkComponent.class);
            helper.assertTrue(storage.extract(log, 992, Action.EXECUTE, Actor.EMPTY) == 992, "Could not empty drive");
            if (!bank.isEmpty()) {
                for (var pos : ends) helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
                return;
            }
            var forecasts = List.of(Dial.ITEM_DISK_EXHAUSTION, Dial.ITEM_DISK_DEPLETION,
                    Dial.FLUID_DISK_EXHAUSTION, Dial.FLUID_DISK_DEPLETION);
            for (int i = 0; i < ends.size(); i++) {
                helper.setBlock(ends.get(i), gauge(forecasts.get(i)).defaultBlockState()
                        .setValue(com.nstut.machinometry.api.ProbeBlock.FACING, (i & 1) == 0 ? Direction.NORTH : Direction.UP));
            }
        });
        for (boolean withdrawing : new boolean[]{false, true}) {
            for (int step = 0; step < 24; step++) {
                sequence.thenExecuteAfter(10, () -> {
                    var network = storageBlock.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
                    var storage = network.getComponent(StorageNetworkComponent.class);
                    if (withdrawing) {
                        helper.assertTrue(storage.extract(log, 5, Action.EXECUTE, Actor.EMPTY) == 5, "Item drain");
                        helper.assertTrue(storage.extract(water, 5, Action.EXECUTE, Actor.EMPTY) == 5, "Fluid drain");
                    } else {
                        helper.assertTrue(storage.insert(log, 10, Action.EXECUTE, Actor.EMPTY) == 10, "Item fill");
                        helper.assertTrue(storage.insert(water, 10, Action.EXECUTE, Actor.EMPTY) == 10, "Fluid fill");
                    }
                });
            }
            // Let every panel sample the final committed batch, regardless of tick phase.
            sequence.thenExecuteAfter(10, () -> {
                if (!bank.isEmpty()) {
                    helper.assertTrue(helper.getLevel().isEmptyBlock(helper.absolutePos(items.north())),
                            "Drive front blocked");
                    long stored = withdrawing ? 120 : 240;
                    long[] values = {stored, stored, 2, 0};
                    long[] limits = {1024, 64L * StorageInstruments.BUCKET,
                            storageBlock.getDiskInventory().getContainerSize(), 2};
                    for (int i = 0; i < values.length; i++) {
                        var reading = bank.get(4 + i).reading();
                        helper.assertTrue(reading.available() && reading.value().longValueExact() == values[i]
                                && reading.capacity().longValueExact() == limits[i], "Mixed drive " + i + " " + reading);
                    }
                }
                for (int i = 0; i < ends.size(); i++) {
                    var probe = bank.isEmpty() ? (ProbeBlockEntity) helper.getLevel().getBlockEntity(
                            helper.absolutePos(ends.get(i))) : bank.get(i);
                    var reading = probe.reading();
                    boolean matching = withdrawing == ((i & 1) != 0);
                    helper.assertTrue(reading.available() == matching, "Wrong forecast direction " + i + ": " + reading);
                    if (!matching) continue;
                    long capacity = i < 2 ? 1024 : 64L * StorageInstruments.BUCKET;
                    long lower = withdrawing ? 12 : (capacity - 240 + 19) / 20;
                    long seconds = reading.value().longValueExact();
                    helper.assertTrue(seconds >= lower && seconds <= lower + 1, "Wrong estimate " + seconds);
                }
            });
        }
        sequence.thenExecuteAfter(40, () -> {
            for (int i = 0; i < ends.size(); i++) {
                var probe = bank.isEmpty() ? (ProbeBlockEntity) helper.getLevel().getBlockEntity(
                        helper.absolutePos(ends.get(i))) : bank.get(i);
                helper.assertTrue(!probe.reading().available(), "Stale estimate on idle disks");
            }
            helper.setBlock(ends.get(0), gauge(Dial.ITEM_INSERTION));
        }).thenExecuteAfter(40, () -> {
            var probe = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(ends.get(0)));
            helper.assertTrue(probe.reading().available(), "No reading on public network");
            helper.setBlock(items.south(), blocks.getSecurityManager().getDefault());
        }).thenExecuteAfter(10, () -> {
            var tick = helper.getLevel().getGameTime();
            for (var panel : bank) helper.assertTrue(!panel.reading().available(), "Protected panel leaked");
            for (var dial : Dial.values())
                helper.assertTrue(!Monitor.sample(storageBlock, tick, dial).available(),
                        "Protected drive exposed " + dial);
            var probe = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(ends.get(0)));
            helper.assertTrue(!probe.reading().available(), "Protected drive retained a public reading");
            helper.setBlock(items.south(), net.minecraft.world.level.block.Blocks.AIR);
        }).thenExecuteAfter(5, () -> {
            var tick = helper.getLevel().getGameTime();
            helper.assertTrue(Monitor.sample(storageBlock, tick, Dial.DEVICE_COUNTER).available(),
                    "Drive not public after security removal");
            helper.assertTrue(!Monitor.sample(storageBlock, tick, Dial.ITEM_INSERTION).available(),
                    "Protected interval leaked into the public meter");
            var air = net.minecraft.world.level.block.Blocks.AIR;
            for (var part : List.of(fluid, items, items.below())) helper.setBlock(part, air);
        }).thenExecuteAfter(15, () -> {
            for (var panel : bank) helper.assertTrue(!panel.reading().available(), "Removed drive still visible");
            helper.assertTrue(!Monitor.sample(storageBlock, helper.getLevel().getGameTime(), Dial.ITEM_STOCK)
                    .available(), "Stale block entity remained readable");
            helper.setBlock(items.below(), blocks.getCreativeController().getDefault());
            helper.setBlock(items, blocks.getDiskDrive());
        }).thenExecuteAfter(12, () -> {
            var probe = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(ends.get(0)));
            helper.assertTrue(!probe.reading().available(), "New drive inherited a warm transfer history");
        }).thenExecuteAfter(30, () -> {
            var probe = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(ends.get(0)));
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0,
                    "Replacement drive failed to start its own transfer window");
        }).thenSucceed();
    }

    static void splitAndRejoin(GameTestHelper helper) {
        var blocks = Blocks.INSTANCE;
        var air = net.minecraft.world.level.block.Blocks.AIR;
        var upstream = new BlockPos(1, 2, 2);
        var bridge = upstream.east();
        var downstream = bridge.east();
        helper.setBlock(upstream.below(), blocks.getCreativeController().getDefault());
        helper.setBlock(upstream, blocks.getDiskDrive());
        helper.setBlock(upstream.above(), blocks.getItemStorageBlock(ItemStorageVariant.ONE_K));
        helper.setBlock(bridge, blocks.getCable().getDefault());
        helper.setBlock(downstream, blocks.getDiskDrive());
        helper.setBlock(downstream.north(), gauge(Dial.ITEM_STOCK));
        var level = helper.getLevel();
        var source = (AbstractDiskDriveBlockEntity) level.getBlockEntity(helper.absolutePos(upstream));
        var target = (AbstractDiskDriveBlockEntity) level.getBlockEntity(helper.absolutePos(downstream));
        var panel = (ProbeBlockEntity) level.getBlockEntity(helper.absolutePos(downstream.north()));
        var a = source.getContainerProvider().getContainers().iterator().next().getNode();
        var b = target.getContainerProvider().getContainers().iterator().next().getNode();
        var log = new ItemResource(Items.OAK_LOG);
        helper.startSequence().thenExecuteAfter(40, () -> {
            helper.assertTrue(a.getNetwork() != null && a.getNetwork() == b.getNetwork(), "No initial bridge");
            var store = a.getNetwork().getComponent(StorageNetworkComponent.class);
            helper.assertTrue(store.insert(log, 37, Action.EXECUTE, Actor.EMPTY) == 37, "Initial stock rejected");
        }).thenExecuteAfter(20, () -> {
            helper.assertTrue(panel.reading().available() && panel.reading().value().intValueExact() == 37,
                    "Incorrect initial stock " + panel.reading());
            helper.setBlock(bridge, air);
        }).thenExecuteAfter(20, () -> {
            helper.assertTrue(a.getNetwork() != null && a.getNetwork() != b.getNetwork(), "Bridge remained connected");
            helper.assertTrue(!panel.reading().available() || panel.reading().value().signum() == 0,
                    "Disconnected drive retained upstream stock");
            var store = a.getNetwork().getComponent(StorageNetworkComponent.class);
            helper.assertTrue(store.insert(log, 14, Action.EXECUTE, Actor.EMPTY) == 14, "Split inventory failed");
            helper.setBlock(upstream.south(), blocks.getSecurityManager().getDefault());
        }).thenExecuteAfter(10, () -> {
            helper.setBlock(bridge, blocks.getCable().getDefault());
        }).thenExecuteAfter(20, () -> {
            helper.assertTrue(a.getNetwork() != null && a.getNetwork() == b.getNetwork(), "Bridge did not rejoin");
            helper.assertTrue(!panel.reading().available(), "Protected rejoin exposed stock");
            for (var dial : Dial.values())
                helper.assertTrue(!Monitor.sample(target, level.getGameTime(), dial).available(),
                        "Protected rejoin exposed " + dial);
            helper.setBlock(upstream.south(), air);
        }).thenExecuteAfter(20, () -> {
            helper.assertTrue(panel.reading().available() && panel.reading().value().intValueExact() == 51,
                    "Rejoined network did not refresh stock " + panel.reading());
        }).thenSucceed();
    }

    static void craftAndObserve(GameTestHelper helper) {
        var blocks = Blocks.INSTANCE;
        BlockPos machine = new BlockPos(2, 2, 2);
        BlockPos gauge = machine.north();
        helper.setBlock(machine.west().below(), blocks.getCreativeController().getDefault());
        helper.setBlock(machine.west(), blocks.getItemStorageBlock(ItemStorageVariant.ONE_K));
        helper.setBlock(machine, blocks.getAutocrafter().getDefault().rotated(Direction.DOWN));
        helper.setBlock(gauge, gauge(Dial.CRAFTING_MONITOR));
        var crafter = (AutocrafterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(machine));
        var probe = (ProbeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(gauge));
        var pattern = PatternGridBlockEntity.createPatternStack(PatternType.CRAFTING);
        var matrix = CraftingInput.ofPositioned(1, 1, List.of(Items.OAK_LOG.getDefaultInstance()));
        pattern.set(DataComponents.INSTANCE.getCraftingPatternState(), new CraftingPatternState(false, matrix));
        var container = (com.refinedmods.refinedstorage.common.api.autocrafting.Autocrafter)
                crafter.getContainerProvider().getContainers().iterator().next();
        container.getPatternContainer().setItem(0, pattern);
        var output = new ItemResource(Items.OAK_PLANKS);
        var iron = new ItemResource(Items.IRON_INGOT);
        var ore = new ItemResource(Items.IRON_ORE);
        var display = machine.west().south();
        helper.setBlock(display, blocks.getStorageMonitor());
        var monitor = (StorageMonitorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(display));
        var antenna = machine.west().above();
        helper.setBlock(antenna, blocks.getWirelessTransmitter().getDefault().rotated(Direction.DOWN));
        var transmitter = (WirelessTransmitterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(antenna));
        var bridge = machine.west().below().south();
        var barrel = bridge.south();
        helper.setBlock(barrel, net.minecraft.world.level.block.Blocks.BARREL);
        var inventory = (net.minecraft.world.Container) helper.getLevel().getBlockEntity(helper.absolutePos(barrel));
        inventory.setItem(0, new net.minecraft.world.item.ItemStack(Items.DIAMOND, 7));
        helper.setBlock(bridge, blocks.getExternalStorage().getDefault().rotated(Direction.SOUTH));
        var external = helper.getLevel().getBlockEntity(helper.absolutePos(bridge));
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(probe.reading().available(), "Waiting for the network");
            var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var tick = helper.getLevel().getGameTime();
            var range = Monitor.sample(transmitter, tick, Dial.WIRELESS_RANGE);
            helper.assertTrue(range.available() && range.value().intValueExact() == transmitter.getMenuData().range(),
                    "Wireless range missing");
            var stock = Monitor.sample(external, tick, Dial.EXTERNAL_ITEM_STORAGE);
            helper.assertTrue(stock.available() && stock.value().intValueExact() == 7, "External barrel count missing");
            helper.assertTrue(!Monitor.sample(monitor, tick, Dial.SELECTED_ITEM_STOCK).available(), "Unset filter read as zero");
            var slots = Monitor.sample(crafter, helper.getLevel().getGameTime(), Dial.CRAFTER_SLOTS);
            helper.assertTrue(slots.available() && slots.value().intValueExact() == 1
                    && slots.capacity().intValueExact() == container.getPatternContainer().getContainerSize(),
                    "Incorrect occupied pattern slots");
            for (var dial : List.of(Dial.SELECTED_ITEM_STOCK, Dial.WIRELESS_RANGE, Dial.EXTERNAL_ITEM_STORAGE))
                helper.assertTrue(!Monitor.sample(crafter, helper.getLevel().getGameTime(), dial).available(),
                        "Wrong target accepted by " + dial);
            var crafting = network.getComponent(AutocraftingNetworkComponent.class);
            helper.assertTrue(!crafting.getPatternsByOutput(output).isEmpty(), "Pattern not indexed");
        }).thenExecute(() -> {
            var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
            var storage = network.getComponent(StorageNetworkComponent.class);
            // Only the menu has write access to this native filter. Avoid a synthetic client in the test server.
            try {
                var field = StorageMonitorBlockEntity.class.getDeclaredField("filter");
                field.setAccessible(true);
                ((FilterWithFuzzyMode) field.get(monitor)).getFilterContainer().set(0, new ResourceAmount(output, 1));
            } catch (ReflectiveOperationException failure) {
                throw new AssertionError("Could not configure storage monitor", failure);
            }
            var before = Monitor.sample(monitor, helper.getLevel().getGameTime(), Dial.SELECTED_ITEM_STOCK);
            helper.assertTrue(before.available() && before.value().signum() == 0, "Missing configured zero");
            long inserted = storage.insert(new ItemResource(Items.OAK_LOG), 16, Action.EXECUTE, Actor.EMPTY);
            helper.assertTrue(inserted == 16, "Storage rejected logs");
            network.getComponent(AutocraftingNetworkComponent.class).startTask(output, 64, Actor.EMPTY, false, CancellationToken.NONE);
        }).thenWaitUntil(() -> {
            helper.assertTrue(probe.reading().value().intValueExact() == 1, "No active task");
            var tick = helper.getLevel().getGameTime();
            var queued = Monitor.sample(crafter, tick, Dial.CRAFTING_BACKLOG);
            var errors = Monitor.sample(crafter, tick, Dial.CRAFTING_ERRORS);
            helper.assertTrue(queued.available() && queued.value().intValueExact() == 64, "Wrong job quantity");
            helper.assertTrue(errors.available() && errors.value().signum() == 0, "Unexpected machine error");
        })
          .thenWaitUntil(() -> {
              var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
              helper.assertTrue(network.getComponent(StorageNetworkComponent.class).get(output) == 64, "Output incomplete");
              var after = Monitor.sample(monitor, helper.getLevel().getGameTime(), Dial.SELECTED_ITEM_STOCK);
              helper.assertTrue(after.available() && after.value().intValueExact() == 64, "Wrong selected stock");
              helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0, "Stale task");
          }).thenExecute(() -> {
              // The processing face points down into air. RS reports an absent machine for this job.
              var processing = PatternGridBlockEntity.createPatternStack(PatternType.PROCESSING);
              var input = new ProcessingPatternState.ProcessingIngredient(new ResourceAmount(ore, 1), List.of());
              processing.set(DataComponents.INSTANCE.getProcessingPatternState(), new ProcessingPatternState(
                      List.of(Optional.of(input)), List.of(Optional.of(new ResourceAmount(iron, 1)))));
              container.getPatternContainer().setItem(1, processing);
          }).thenWaitUntil(() -> {
              var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
              var crafting = network.getComponent(AutocraftingNetworkComponent.class);
              helper.assertTrue(!crafting.getPatternsByOutput(iron).isEmpty(), "Processing pattern missing");
          }).thenExecute(() -> {
              var network = crafter.getContainerProvider().getContainers().iterator().next().getNode().getNetwork();
              network.getComponent(StorageNetworkComponent.class).insert(ore, 1, Action.EXECUTE, Actor.EMPTY);
              network.getComponent(AutocraftingNetworkComponent.class)
                      .startTask(iron, 1, Actor.EMPTY, false, CancellationToken.NONE);
          }).thenWaitUntil(() -> {
              var errors = Monitor.sample(crafter, helper.getLevel().getGameTime(), Dial.CRAFTING_ERRORS);
              helper.assertTrue(errors.available() && errors.value().intValueExact() == 1, "Missing machine not reported");
          }).thenSucceed();
    }
}
