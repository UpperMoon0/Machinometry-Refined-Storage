package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.NetworkSamples;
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
            return Reading.unavailable();
        // The BE getters create replacement nodes on a cache miss. Read only existing entries.
        boolean controller = target instanceof ControllerBlockEntity;
        if (!controller && !(target instanceof NetworkNodeBlockEntity<?>)) return Reading.unavailable();
        var node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getBlockPos());
        var network = controller ? API.instance().getNetworkManager(level).getNetwork(target.getBlockPos())
                : node == null ? null : node.getNetwork();
        if (network == null) return Reading.unavailable();
        return switch (dial) {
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
