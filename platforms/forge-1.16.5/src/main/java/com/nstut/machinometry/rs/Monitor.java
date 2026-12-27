package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.NetworkSamples;
import com.refinedmods.refinedstorage.api.network.security.ISecurityCardContainer;
import com.nstut.machinometry.api.Reading;
import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.tile.ControllerTile;
import com.refinedmods.refinedstorage.tile.NetworkNodeTile;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.tileentity.TileEntity;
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
        java.util.OptionalDouble mean = network.getCraftingManager().getTasks().stream()
                .mapToInt(task -> task.getCompletionPercentage()).average();
        return mean.isPresent() ? Reading.of(mean.getAsDouble(), 100) : Reading.unavailable();
    });

    static Reading sample(TileEntity target, long tick, Dial dial) {
        if (target == null || target.isRemoved() || !(target.getLevel() instanceof ServerWorld))
            return DiskForecast.reset(target);
        // The BE getters create replacement nodes on a cache miss. Read only existing entries.
        ServerWorld level = (ServerWorld) target.getLevel();
        boolean controller = target instanceof ControllerTile;
        if (!controller && !(target instanceof NetworkNodeTile<?>)) return DiskForecast.reset(target);
        com.refinedmods.refinedstorage.api.network.node.INetworkNode node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getBlockPos());
        INetwork network = controller ? API.instance().getNetworkManager(level).getNetwork(target.getBlockPos())
                : node == null ? null : node.getNetwork();
        if (network == null || !PUBLIC.read(network, tick)) return DiskForecast.reset(target);
        switch (dial) {
            case ITEM_INSERTION: case ITEM_EXTRACTION: case FLUID_INSERTION: case FLUID_EXTRACTION: return NetworkFlow.sample(network, level, dial);
            case NODE_ACTIVITY: return Reading.of((controller ? network.canRun() : node.isActive()) ? 1 : 0, 1);
            case DEVICE_COUNTER: return Reading.of(network.getNodeGraph().all().size());
            case ENERGY_RESERVE: {
                net.minecraftforge.energy.IEnergyStorage energy = network.getEnergyStorage();
                return energy.getMaxEnergyStored() > 0
                        ? Reading.of(energy.getEnergyStored(), energy.getMaxEnergyStored()) : Reading.unavailable();
            }
            case ITEM_STOCK: return Reading.of(ITEMS.read(network, tick));
            case FLUID_STOCK: return Reading.of(FLUID.read(network, tick));
            case CRAFTING_MONITOR: return Reading.of(network.getCraftingManager().getTasks().size());
            case CRAFTING_PROGRESS: return PROGRESS.read(network, tick);
            case ENERGY_DEMAND: return Reading.of(network.getEnergyUsage());
            case ITEM_DISK_EXHAUSTION: case ITEM_DISK_DEPLETION: case FLUID_DISK_EXHAUSTION: case FLUID_DISK_DEPLETION:
            case ITEM_DISK_CAPACITY: case FLUID_DISK_CAPACITY: {
                boolean items = dial == Dial.ITEM_DISK_CAPACITY || dial == Dial.ITEM_DISK_EXHAUSTION
                        || dial == Dial.ITEM_DISK_DEPLETION;
                boolean forecast = dial != Dial.ITEM_DISK_CAPACITY && dial != Dial.FLUID_DISK_CAPACITY;
                boolean empty = dial == Dial.ITEM_DISK_DEPLETION || dial == Dial.FLUID_DISK_DEPLETION;
                java.util.List<Object> media = forecast ? new java.util.ArrayList<>() : null;
                Dial.DiskTotals totals = new Dial.DiskTotals();
                if (!(node instanceof DiskDriveNetworkNode)) return DiskForecast.reset(target);
                DiskDriveNetworkNode drive = (DiskDriveNetworkNode) node;
                for (com.refinedmods.refinedstorage.api.storage.disk.IStorageDisk<?> disk : items ? drive.getItemDisks() : drive.getFluidDisks()) {
                    if (disk != null) {
                        if (forecast) media.add(disk);
                        totals.add(disk.getStored(), disk.getCapacity());
                    }
                }
                if (forecast && !(node.isActive())) return DiskForecast.reset(target);
                return forecast ? DiskForecast.read(target, network, media, tick, items, empty, totals.reading())
                        : totals.reading();
            }
            case DISK_OCCUPANCY: case SATURATION_ALARM: {
                if (!(node instanceof DiskDriveNetworkNode)) return Reading.unavailable();
                DiskDriveNetworkNode drive = (DiskDriveNetworkNode) node;
                int used = 0, full = 0;
                DiskState[] states = drive.getDiskState();
                for (DiskState state : states) {
                    if (state == DiskState.NONE) continue;
                    if (dial == Dial.SATURATION_ALARM && state == DiskState.DISCONNECTED) return Reading.unavailable();
                    used++;
                    if (state == DiskState.FULL) full++;
                }
                return Dial.diskReading(dial, used, full, states.length);
            }
            case PATTERN_INDEX: return Reading.of(network.getCraftingManager().getPatterns().size());
            default: return Reading.unavailable();
        }
    }
}
