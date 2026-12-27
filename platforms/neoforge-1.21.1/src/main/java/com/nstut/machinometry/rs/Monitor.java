package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import java.math.BigInteger;
import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.storage.StorageState;
import com.refinedmods.refinedstorage.common.storage.diskdrive.AbstractDiskDriveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

final class Monitor {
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
    private record Jobs(int count, Reading progress) {}
    private static final NetworkSamples<Network, Jobs> JOBS = new NetworkSamples<>(10, network -> {
        var statuses = network.getComponent(AutocraftingNetworkComponent.class).getStatuses();
        var mean = statuses.stream().mapToDouble(status -> status.percentageCompleted()).average();
        return new Jobs(statuses.size(), mean.isPresent() && Double.isFinite(mean.getAsDouble())
                ? Reading.of(100 * mean.getAsDouble(), 100) : Reading.unavailable());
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

    static Reading sample(BlockEntity target, long tick, Dial dial) {
        if (!(target instanceof AbstractNetworkNodeContainerBlockEntity<?> machine)) return Reading.unavailable();
        var containers = machine.getContainerProvider().getContainers();
        // A relay may expose both sides. Never silently select a different network.
        if (containers.size() != 1) return Reading.unavailable();
        var node = containers.iterator().next().getNode();
        var network = node.getNetwork();
        if (network == null) return Reading.unavailable();
        return switch (dial) {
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
