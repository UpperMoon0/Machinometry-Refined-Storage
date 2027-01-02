package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlock;

import com.nstut.machinometry.api.NetworkSamples;
import com.refinedmods.refinedstorage.api.network.security.SecurityDecisionProvider;
import com.nstut.machinometry.api.Reading;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayOutputNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.api.autocrafting.Autocrafter;
import com.refinedmods.refinedstorage.common.api.storage.root.FuzzyRootStorage;
import com.refinedmods.refinedstorage.common.networking.WirelessTransmitterBlockEntity;
import com.refinedmods.refinedstorage.common.storagemonitor.StorageMonitorBlockEntity;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExposedExternalStorage;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import java.math.BigInteger;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.storage.storagedisk.ItemStorageDiskItem;
import com.refinedmods.refinedstorage.common.storage.storagedisk.FluidStorageDiskItem;
import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.storage.StorageState;
import com.refinedmods.refinedstorage.common.storage.diskdrive.AbstractDiskDriveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

final class Monitor {
    // A public dial has no player identity. Fail closed, even for an inactive security device.
    private static final NetworkSamples<Network, Boolean> PUBLIC =
            new NetworkSamples<>(1, Monitor::checkAccess);

    private static boolean checkAccess(Network network) {
        if (network.getComponent(GraphNetworkComponent.class).getContainers().stream()
                    .noneMatch(container -> blocksPublicRead(container.getNode()))) return true;
        // A short security change must also end the public transfer interval.
        if (network.getComponent(StorageNetworkComponent.class) instanceof FlowSource source)
            source.machinometry$discardFlow();
        STOCK.invalidate(network);
        JOBS.invalidate(network);
        DEMAND.invalidate(network);
        PATTERNS.invalidate(network);
        return false;
    }

    static boolean blocksPublicRead(NetworkNode node) {
        // Every relay output implements the provider interface, even without security passthrough.
        if (node instanceof RelayOutputNetworkNode relay) return relay.isProviderActive();
        return node instanceof SecurityDecisionProvider;
    }

    // RS materializes a copy of the bridge cache for getAll. Share it across every face this tick.
    private static final NetworkSamples<ExposedExternalStorage, Reading> EXTERNAL = new NetworkSamples<>(1, storage -> {
        BigInteger total = BigInteger.ZERO;
        for (var entry : storage.getAll()) {
            if (entry.resource() instanceof ItemResource) total = total.add(BigInteger.valueOf(entry.amount()));
        }
        return Reading.of(total);
    });

    private record Stock(BigInteger items, BigInteger fluid) {}
    private static final NetworkSamples<Network, Stock> STOCK = new NetworkSamples<>(20, network -> {
        BigInteger items = BigInteger.ZERO;
        BigInteger fluid = BigInteger.ZERO;
        for (var entry : network.getComponent(StorageNetworkComponent.class).getAll()) {
            if (entry.resource() instanceof ItemResource) items = items.add(BigInteger.valueOf(entry.amount()));
            if (entry.resource() instanceof FluidResource) fluid = fluid.add(BigInteger.valueOf(entry.amount()));
        }
        return new Stock(items, fluid);
    });
    private record Jobs(int count, Reading progress, Reading backlog, Reading errors) {}
    private static final NetworkSamples<Network, Jobs> JOBS = new NetworkSamples<>(10, network -> {
        var statuses = network.getComponent(AutocraftingNetworkComponent.class).getStatuses();
        var mean = statuses.stream().mapToDouble(status -> status.percentageCompleted()).average();
        BigInteger requested = BigInteger.ZERO;
        int errors = 0;
        for (var status : statuses) {
            if (status.info().resource() instanceof ItemResource)
                requested = requested.add(BigInteger.valueOf(status.info().amount()));
            for (var entry : status.items()) {
                if (entry.type() == TaskStatus.ItemType.LOCKED || entry.type() == TaskStatus.ItemType.REJECTED
                        || entry.type() == TaskStatus.ItemType.NONE_FOUND) {
                    errors++;
                    break;
                }
            }
        }
        return new Jobs(statuses.size(), mean.isPresent() && Double.isFinite(mean.getAsDouble())
                ? Reading.of(100 * mean.getAsDouble(), 100) : Reading.unavailable(),
                Reading.of(requested), Reading.of(errors));
    });
    private static final NetworkSamples<Network, Reading> DEMAND = new NetworkSamples<>(10, network -> {
        BigInteger demand = BigInteger.ZERO;
        for (var container : network.getComponent(GraphNetworkComponent.class).getContainers()) {
            if (!(container.getNode() instanceof AbstractNetworkNode node)) return Reading.unavailable();
            if (node.isActive()) demand = demand.add(BigInteger.valueOf(node.getEnergyUsage()));
        }
        return Reading.of(demand);
    });
    private static final NetworkSamples<Network, Integer> PATTERNS = new NetworkSamples<>(20,
            network -> network.getComponent(AutocraftingNetworkComponent.class).getPatterns().size());

    // Keep block registration out of the server-independent security checks.
    static final class Blocks {
        static ProbeBlock create(Dial dial) {
            return new ProbeBlock(dial.instrument, (level, pos, face) ->
                    Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), dial)) {
                @Override public com.nstut.machinometry.api.Reading sampleTracked(net.minecraft.server.level.ServerLevel level,
                                             net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face,
                        com.nstut.machinometry.api.History history) {
                    return Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), dial, history);
                }

                public boolean acceptsTarget(net.minecraft.server.level.ServerLevel level,
                                             net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face) {
                    return Monitor.accepts(level, level.getBlockEntity(pos), dial);
                }
            };
        }
    }

    // Validate the node type without requesting a forecast, enumerating the network or subscribing to transfers.
    private static boolean accepts(net.minecraft.server.level.ServerLevel level, BlockEntity target, Dial dial) {
        if (!(target instanceof AbstractNetworkNodeContainerBlockEntity<?> machine)) return false;
        var containers = machine.getContainerProvider().getContainers();
        if (containers.size() != 1) return false;
        var container = containers.iterator().next();
        var node = container.getNode();
        switch (dial) {
            case SELECTED_ITEM_STOCK: return target instanceof StorageMonitorBlockEntity;
            case WIRELESS_RANGE: return target instanceof WirelessTransmitterBlockEntity;
            case CRAFTER_SLOTS: return container instanceof Autocrafter;
            case EXTERNAL_ITEM_STORAGE: return node instanceof ExternalStorageNetworkNode;
            case ITEM_DISK_EXHAUSTION: case ITEM_DISK_DEPLETION:
            case FLUID_DISK_EXHAUSTION: case FLUID_DISK_DEPLETION:
            case ITEM_DISK_CAPACITY: case FLUID_DISK_CAPACITY:
            case DISK_OCCUPANCY: case SATURATION_ALARM:
                return target instanceof AbstractDiskDriveBlockEntity;
            default: return node != null;
        }
    }

    static Reading sample(BlockEntity target, long tick, Dial dial) {
        return sample(target, tick, dial, null);
    }

    static Reading sample(BlockEntity target, long tick, Dial dial, com.nstut.machinometry.api.History history) {
        if (!(target instanceof AbstractNetworkNodeContainerBlockEntity<?> machine) || target.isRemoved()
                || !(target.getLevel() instanceof net.minecraft.server.level.ServerLevel)) return DiskForecast.reset(target);
        var containers = machine.getContainerProvider().getContainers();
        // A relay may expose both sides. Never silently select a different network.
        if (containers.size() != 1) return DiskForecast.reset(target);
        var node = containers.iterator().next().getNode();
        var network = node.getNetwork();
        if (network == null || !PUBLIC.read(network, tick)) return DiskForecast.reset(target);
        if (history != null && "network".equals(com.nstut.machinometry.api.MeasurementProfile.forId(dial.instrument.id()).scope()))
            history.trackNetwork(network);
        return switch (dial) {
            case CRAFTING_BACKLOG -> JOBS.read(network, tick).backlog();
            case CRAFTING_ERRORS -> JOBS.read(network, tick).errors();
            case SELECTED_ITEM_STOCK -> {
                if (!(target instanceof StorageMonitorBlockEntity monitor)
                        || !(node instanceof AbstractNetworkNode active && active.isActive())
                        || !(monitor.getConfiguredResource() instanceof ItemResource key)) yield Reading.unavailable();
                if (history != null) history.track(monitor, java.util.List.of(key, monitor.isFuzzyMode()));
                var storage = network.getComponent(StorageNetworkComponent.class);
                if (monitor.isFuzzyMode() && storage instanceof FuzzyRootStorage fuzzy) {
                    yield SelectedStock.sum(fuzzy.getFuzzy(key), match -> storage.get(match));
                }
                yield Reading.of(storage.get(key));
            }
            case WIRELESS_RANGE -> {
                if (!(target instanceof WirelessTransmitterBlockEntity transmitter)) yield Reading.unavailable();
                var data = transmitter.getMenuData();
                yield data.active() && data.range() >= 0 ? Reading.of(data.range()) : Reading.unavailable();
            }
            case CRAFTER_SLOTS -> {
                if (!(containers.iterator().next() instanceof Autocrafter crafter)) yield Reading.unavailable();
                var patterns = crafter.getPatternContainer();
                int used = 0;
                for (int slot = 0; slot < patterns.getContainerSize(); slot++)
                    if (!patterns.getItem(slot).isEmpty()) used++;
                yield Reading.of(used, patterns.getContainerSize());
            }
            case EXTERNAL_ITEM_STORAGE -> {
                if (!(node instanceof ExternalStorageNetworkNode bridge) || !bridge.isActive()
                        || !(bridge.getStorage() instanceof ExposedExternalStorage storage)
                        || storage.getExternalStorageProvider() == null) yield Reading.unavailable();
                var facing = AbstractDirectionalBlock.tryExtractDirection(target.getBlockState());
                if (facing == null || !target.getLevel().hasChunkAt(target.getBlockPos().relative(facing)))
                    yield Reading.unavailable();
                yield EXTERNAL.read(storage, tick);
            }
            case ITEM_INSERTION, ITEM_EXTRACTION, FLUID_INSERTION, FLUID_EXTRACTION ->
                    NetworkFlow.sample(network.getComponent(StorageNetworkComponent.class), target.getLevel(), dial);
            case NODE_ACTIVITY -> node instanceof AbstractNetworkNode active
                    ? Reading.of(active.isActive() ? 1 : 0, 1) : Reading.unavailable();
            case DEVICE_COUNTER -> Reading.of(network.getComponent(GraphNetworkComponent.class).getContainers().size());
            case ENERGY_RESERVE -> {
                var energy = network.getComponent(EnergyNetworkComponent.class);
                long capacity = energy.getCapacity();
                yield capacity > 0 && capacity != Long.MAX_VALUE
                        ? Reading.of(energy.getStored(), capacity) : Reading.unavailable();
            }
            case ITEM_STOCK -> Reading.of(STOCK.read(network, tick).items());
            case FLUID_STOCK -> Reading.of(STOCK.read(network, tick).fluid());
            case CRAFTING_MONITOR -> Reading.of(JOBS.read(network, tick).count());
            case CRAFTING_PROGRESS -> JOBS.read(network, tick).progress();
            case ENERGY_DEMAND -> DEMAND.read(network, tick);
            case ITEM_DISK_EXHAUSTION, ITEM_DISK_DEPLETION, FLUID_DISK_EXHAUSTION, FLUID_DISK_DEPLETION,
                    ITEM_DISK_CAPACITY, FLUID_DISK_CAPACITY -> {
                boolean items = dial == Dial.ITEM_DISK_CAPACITY || dial == Dial.ITEM_DISK_EXHAUSTION
                        || dial == Dial.ITEM_DISK_DEPLETION;
                boolean forecast = dial != Dial.ITEM_DISK_CAPACITY && dial != Dial.FLUID_DISK_CAPACITY;
                boolean empty = dial == Dial.ITEM_DISK_DEPLETION || dial == Dial.FLUID_DISK_DEPLETION;
                java.util.List<Object> media = forecast ? new java.util.ArrayList<>() : null;
                var totals = new Dial.DiskTotals();
                if (!(target instanceof AbstractDiskDriveBlockEntity drive) || target.getLevel() == null)
                    yield DiskForecast.reset(target);
                var disks = drive.getDiskInventory();
                var api = RefinedStorageApi.INSTANCE;
                var repository = api.getStorageRepository(target.getLevel());
                for (int i = 0; i < disks.getContainerSize(); i++) {
                    var stack = disks.getItem(i);
                    if (items ? !(stack.getItem() instanceof ItemStorageDiskItem)
                              : !(stack.getItem() instanceof FluidStorageDiskItem)) continue;
                    var info = api.getStorageContainerItemHelper().getInfo(repository, stack);
                    if (info.isEmpty()) yield DiskForecast.reset(target);
                    if (forecast) media.add(stack);
                    totals.add(info.get().stored(), info.get().capacity());
                }
                if (forecast && !(node instanceof AbstractNetworkNode active && active.isActive())) yield DiskForecast.reset(target);
                yield forecast ? DiskForecast.read(target, network, media, tick, items, empty, totals.reading())
                        : totals.reading();
            }
            case DISK_OCCUPANCY, SATURATION_ALARM -> {
                if (!(target instanceof AbstractDiskDriveBlockEntity) || !(node instanceof StorageNetworkNode drive))
                    yield Reading.unavailable();
                int used = 0, full = 0;
                for (int i = 0; i < drive.getSize(); i++) {
                    StorageState state = drive.getState(i);
                    if (state == StorageState.NONE) continue;
                    if (dial == Dial.SATURATION_ALARM && state == StorageState.INACTIVE) yield Reading.unavailable();
                    used++;
                    if (state == StorageState.FULL) full++;
                }
                yield Dial.diskReading(dial, used, full, drive.getSize());
            }
            case PATTERN_INDEX -> Reading.of(PATTERNS.read(network, tick));
        };
    }
}
