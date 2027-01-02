package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlock;

import com.nstut.machinometry.api.NetworkSamples;
import com.refinedmods.refinedstorage.apiimpl.network.node.WirelessTransmitterNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.StorageMonitorNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.CrafterNetworkNode;
import com.refinedmods.refinedstorage.tile.config.IType;
import com.refinedmods.refinedstorage.apiimpl.storage.externalstorage.ItemExternalStorage;
import com.refinedmods.refinedstorage.util.WorldUtils;
import net.minecraftforge.items.IItemHandler;
import com.refinedmods.refinedstorage.apiimpl.autocrafting.craftingmonitor.ErrorCraftingMonitorElement;
import java.math.BigInteger;
import com.refinedmods.refinedstorage.api.util.IComparer;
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
    private static final NetworkSamples<INetwork, Boolean> PUBLIC =
            new NetworkSamples<>(1, Monitor::checkAccess);

    private static boolean checkAccess(INetwork network) {
        if (network.getNodeGraph().all().stream().noneMatch(entry -> entry.getNode() instanceof ISecurityCardContainer)) return true;
        // A short security change must also end the public transfer interval.
        if (network instanceof FlowSource) ((FlowSource) network).machinometry$discardFlow();
        ITEMS.invalidate(network);
        FLUID.invalidate(network);
        BACKLOG.invalidate(network);
        ERRORS.invalidate(network);
        PROGRESS.invalidate(network);
        return false;
    }

    private static final NetworkSamples<INetwork, Long> ITEMS = new NetworkSamples<>(20, network ->
            network.getItemStorageCache().getList().getStacks().stream().mapToLong(e -> e.getStack().getCount()).sum());
    private static final NetworkSamples<INetwork, Long> FLUID = new NetworkSamples<>(20, network ->
            network.getFluidStorageCache().getList().getStacks().stream().mapToLong(e -> e.getStack().getAmount()).sum());

    // RS 1.x sums external slots in a signed int. Read the same sided handler without
    // getStacks(), which also reinitializes the RS 1.12.4 transfer cache.
    private static final NetworkSamples<IItemHandler, Reading> EXTERNAL = new NetworkSamples<>(1, handler -> {
        BigInteger total = BigInteger.ZERO;
        for (int i = 0; i < handler.getSlots(); i++) {
            int count = handler.getStackInSlot(i).getCount();
            if (count < 0) return Reading.unavailable();
            total = total.add(BigInteger.valueOf(count));
        }
        return Reading.of(total);
    });

    private static final NetworkSamples<INetwork, Reading> BACKLOG = new NetworkSamples<>(10, network ->
            Reading.of(network.getCraftingManager().getTasks().stream()
                    .filter(task -> task.getRequested().getItem() != null)
                    .map(task -> BigInteger.valueOf(task.getQuantity()))
                    .reduce(BigInteger.ZERO, BigInteger::add)));

    // Building monitor elements walks the recipe tree. Only request them for an installed alarm.
    private static final NetworkSamples<INetwork, Reading> ERRORS = new NetworkSamples<>(20, network ->
            Reading.of(network.getCraftingManager().getTasks().stream()
                    .filter(task -> task.getCraftingMonitorElements().stream().anyMatch(ErrorCraftingMonitorElement.class::isInstance))
                    .count()));

    private static final NetworkSamples<INetwork, Reading> PROGRESS = new NetworkSamples<>(10, network -> {
        java.util.OptionalDouble mean = network.getCraftingManager().getTasks().stream()
                .mapToInt(task -> task.getCompletionPercentage()).average();
        return mean.isPresent() ? Reading.of(mean.getAsDouble(), 100) : Reading.unavailable();
    });

    // Keep block registration out of the server-independent security checks.
    static final class Blocks {
        static ProbeBlock create(Dial dial) {
            return new ProbeBlock(dial.instrument, (level, pos, face) ->
                    Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), dial)) {
                @Override public com.nstut.machinometry.api.Reading sampleTracked(net.minecraft.world.server.ServerWorld level,
                                             net.minecraft.util.math.BlockPos pos, net.minecraft.util.Direction face,
                        com.nstut.machinometry.api.History history) {
                    return Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), dial, history);
                }

                public boolean acceptsTarget(net.minecraft.world.server.ServerWorld level,
                                             net.minecraft.util.math.BlockPos pos, net.minecraft.util.Direction face) {
                    return Monitor.accepts(level, level.getBlockEntity(pos), dial);
                }
            };
        }
    }

    // Validate the node type without requesting a forecast, enumerating the network or subscribing to transfers.
    private static boolean accepts(net.minecraft.world.server.ServerWorld level, TileEntity target, Dial dial) {
        boolean controller = target instanceof ControllerTile;
        if (!controller && !(target instanceof NetworkNodeTile<?>)) return false;
        com.refinedmods.refinedstorage.api.network.node.INetworkNode node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getBlockPos());
        switch (dial) {
            case SELECTED_ITEM_STOCK: return node instanceof StorageMonitorNetworkNode;
            case WIRELESS_RANGE: return node instanceof WirelessTransmitterNetworkNode;
            case CRAFTER_SLOTS: return node instanceof CrafterNetworkNode;
            case EXTERNAL_ITEM_STORAGE: return node instanceof ExternalStorageNetworkNode;
            case ITEM_DISK_EXHAUSTION: case ITEM_DISK_DEPLETION:
            case FLUID_DISK_EXHAUSTION: case FLUID_DISK_DEPLETION:
            case ITEM_DISK_CAPACITY: case FLUID_DISK_CAPACITY:
            case DISK_OCCUPANCY: case SATURATION_ALARM:
                return node instanceof DiskDriveNetworkNode;
            default: return controller || node != null;
        }
    }

    static Reading sample(TileEntity target, long tick, Dial dial) {
        return sample(target, tick, dial, null);
    }

    static Reading sample(TileEntity target, long tick, Dial dial, com.nstut.machinometry.api.History history) {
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
        if (history != null && "network".equals(com.nstut.machinometry.api.MeasurementProfile.forId(dial.instrument.id()).scope()))
            history.trackNetwork(network);
        switch (dial) {
            case CRAFTING_BACKLOG: return BACKLOG.read(network, tick);
            case CRAFTING_ERRORS: return ERRORS.read(network, tick);
            case SELECTED_ITEM_STOCK: {
                if (!(node instanceof StorageMonitorNetworkNode) || !node.isActive()) return Reading.unavailable();
                StorageMonitorNetworkNode monitor = (StorageMonitorNetworkNode) node;
                if (monitor.getType() != IType.ITEMS || monitor.getItemFilters().getStackInSlot(0).isEmpty())
                    return Reading.unavailable();
                if (history != null) history.track(monitor, java.util.Arrays.asList(
                        monitor.getItemFilters().getStackInSlot(0).serializeNBT(), monitor.getCompare()));
                if (monitor.getCompare() == IComparer.COMPARE_NBT) return Reading.of(monitor.getAmount());
                net.minecraft.item.ItemStack filter = monitor.getItemFilters().getStackInSlot(0);
                return SelectedStock.sum(network.getItemStorageCache().getList().getStacks(filter),
                        entry -> entry.getStack().getCount());
            }
            case WIRELESS_RANGE: {
                if (!(node instanceof WirelessTransmitterNetworkNode) || !node.isActive()) return Reading.unavailable();
                int range = ((WirelessTransmitterNetworkNode) node).getRange();
                return range >= 0 ? Reading.of(range) : Reading.unavailable();
            }
            case CRAFTER_SLOTS: {
                if (!(node instanceof CrafterNetworkNode)) return Reading.unavailable();
                net.minecraftforge.items.IItemHandler patterns = ((CrafterNetworkNode) node).getPatternInventory();
                int used = 0;
                for (int slot = 0; slot < patterns.getSlots(); slot++)
                    if (!patterns.getStackInSlot(slot).isEmpty()) used++;
                return Reading.of(used, patterns.getSlots());
            }
            case EXTERNAL_ITEM_STORAGE: {
                if (!(node instanceof ExternalStorageNetworkNode) || !node.isActive()) return Reading.unavailable();
                ExternalStorageNetworkNode bridge = (ExternalStorageNetworkNode) node;
                if (bridge.getType() != IType.ITEMS || bridge.getItemStorages().size() != 1
                        || bridge.getItemStorages().get(0).getClass() != ItemExternalStorage.class
                        || !level.hasChunkAt(target.getBlockPos().relative(bridge.getDirection()))) return Reading.unavailable();
                IItemHandler handler = WorldUtils.getItemHandler(bridge.getFacingTile(), bridge.getDirection().getOpposite());
                return handler == null ? Reading.unavailable() : EXTERNAL.read(handler, tick);
            }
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
