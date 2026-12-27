package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.NetworkSamples;
import com.refinedmods.refinedstorage.api.network.security.ISecurityCardContainer;
import com.nstut.machinometry.api.Reading;
import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.blockentity.ControllerBlockEntity;
import com.refinedmods.refinedstorage.blockentity.NetworkNodeBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.refinedmods.refinedstorage.apiimpl.network.node.DiskState;
import com.refinedmods.refinedstorage.apiimpl.network.node.diskdrive.DiskDriveNetworkNode;

final class Monitor {
    // A public dial has no player identity. Fail closed, even for an inactive security device.
    private static final NetworkSamples<INetwork, Boolean> PUBLIC = new NetworkSamples<>(1,
            network -> network.getNodeGraph().all().stream().noneMatch(entry -> entry.getNode() instanceof ISecurityCardContainer));

    private static final NetworkSamples<INetwork, Long> ITEMS = new NetworkSamples<>(20, network ->
            network.getItemStorageCache().getList().getStacks().stream().mapToLong(e -> e.getStack().getCount()).sum());
    private static final NetworkSamples<INetwork, Long> FLUID = new NetworkSamples<>(20, network ->
            network.getFluidStorageCache().getList().getStacks().stream().mapToLong(e -> e.getStack().getAmount()).sum());

    private static final NetworkSamples<INetwork, Reading> PROGRESS = new NetworkSamples<>(10, network -> {
        var mean = network.getCraftingManager().getTasks().stream()
                .mapToInt(task -> task.getCompletionPercentage()).average();
        return mean.isPresent() ? Reading.of(mean.getAsDouble(), 100) : Reading.unavailable();
    });

    static Reading sample(BlockEntity target, long tick, Dial dial) {
        if (target == null || target.isRemoved() || !(target.getLevel() instanceof ServerLevel level))
            return DiskForecast.reset(target);
        // The BE getters create replacement nodes on a cache miss. Read only existing entries.
        boolean controller = target instanceof ControllerBlockEntity;
        if (!controller && !(target instanceof NetworkNodeBlockEntity<?>)) return DiskForecast.reset(target);
        var node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getBlockPos());
        var network = controller ? API.instance().getNetworkManager(level).getNetwork(target.getBlockPos())
                : node == null ? null : node.getNetwork();
        if (network == null || !PUBLIC.read(network, tick)) return DiskForecast.reset(target);
        return switch (dial) {
            case ITEM_INSERTION, ITEM_EXTRACTION, FLUID_INSERTION, FLUID_EXTRACTION ->
                    NetworkFlow.sample(network, level, dial);
            case NODE_ACTIVITY -> Reading.of((controller ? network.canRun() : node.isActive()) ? 1 : 0, 1);
            case DEVICE_COUNTER -> Reading.of(network.getNodeGraph().all().size());
            case ENERGY_RESERVE -> {
                var energy = network.getEnergyStorage();
                yield energy.getMaxEnergyStored() > 0
                        ? Reading.of(energy.getEnergyStored(), energy.getMaxEnergyStored()) : Reading.unavailable();
            }
            case ITEM_STOCK -> Reading.of(ITEMS.read(network, tick));
            case FLUID_STOCK -> Reading.of(FLUID.read(network, tick));
            case CRAFTING_MONITOR -> Reading.of(network.getCraftingManager().getTasks().size());
            case CRAFTING_PROGRESS -> PROGRESS.read(network, tick);
            case ENERGY_DEMAND -> Reading.of(network.getEnergyUsage());
            case ITEM_DISK_EXHAUSTION, ITEM_DISK_DEPLETION, FLUID_DISK_EXHAUSTION, FLUID_DISK_DEPLETION,
                    ITEM_DISK_CAPACITY, FLUID_DISK_CAPACITY -> {
                boolean items = dial == Dial.ITEM_DISK_CAPACITY || dial == Dial.ITEM_DISK_EXHAUSTION
                        || dial == Dial.ITEM_DISK_DEPLETION;
                boolean forecast = dial != Dial.ITEM_DISK_CAPACITY && dial != Dial.FLUID_DISK_CAPACITY;
                boolean empty = dial == Dial.ITEM_DISK_DEPLETION || dial == Dial.FLUID_DISK_DEPLETION;
                java.util.List<Object> media = forecast ? new java.util.ArrayList<>() : null;
                var totals = new Dial.DiskTotals();
                if (!(node instanceof DiskDriveNetworkNode drive)) yield DiskForecast.reset(target);
                for (var disk : items ? drive.getItemDisks() : drive.getFluidDisks()) {
                    if (disk != null) {
                        if (forecast) media.add(disk);
                        totals.add(disk.getStored(), disk.getCapacity());
                    }
                }
                if (forecast && !(node.isActive())) yield DiskForecast.reset(target);
                yield forecast ? DiskForecast.read(target, network, media, tick, items, empty, totals.reading())
                        : totals.reading();
            }
            case DISK_OCCUPANCY, SATURATION_ALARM -> {
                if (!(node instanceof DiskDriveNetworkNode drive)) yield Reading.unavailable();
                int used = 0, full = 0;
                var states = drive.getDiskState();
                for (DiskState state : states) {
                    if (state == DiskState.NONE) continue;
                    if (dial == Dial.SATURATION_ALARM && state == DiskState.DISCONNECTED) yield Reading.unavailable();
                    used++;
                    if (state == DiskState.FULL) full++;
                }
                yield Dial.diskReading(dial, used, full, states.length);
            }
            case PATTERN_INDEX -> Reading.of(network.getCraftingManager().getPatterns().size());
        };
    }
}
