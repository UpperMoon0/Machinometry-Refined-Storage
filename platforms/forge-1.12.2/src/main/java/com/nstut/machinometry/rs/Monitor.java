package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.ProbeBlock;

import com.nstut.machinometry.api.NetworkSamples;
import com.raoulvdberge.refinedstorage.apiimpl.network.node.NetworkNodeWirelessTransmitter;
import com.raoulvdberge.refinedstorage.apiimpl.network.node.NetworkNodeStorageMonitor;
import com.raoulvdberge.refinedstorage.apiimpl.network.node.NetworkNodeExternalStorage;
import com.raoulvdberge.refinedstorage.apiimpl.network.node.NetworkNodeCrafter;
import com.raoulvdberge.refinedstorage.tile.config.IType;
import com.raoulvdberge.refinedstorage.apiimpl.storage.externalstorage.StorageExternalItem;
import com.raoulvdberge.refinedstorage.util.WorldUtils;
import net.minecraftforge.items.IItemHandler;
import com.raoulvdberge.refinedstorage.apiimpl.autocrafting.craftingmonitor.CraftingMonitorElementError;
import java.math.BigInteger;
import com.raoulvdberge.refinedstorage.api.util.IComparer;
import com.raoulvdberge.refinedstorage.api.network.security.ISecurityCardContainer;
import com.nstut.machinometry.api.Reading;
import com.raoulvdberge.refinedstorage.api.network.INetwork;
import com.raoulvdberge.refinedstorage.apiimpl.API;
import com.raoulvdberge.refinedstorage.tile.TileController;
import com.raoulvdberge.refinedstorage.tile.TileNode;
import net.minecraft.world.WorldServer;
import net.minecraft.tileentity.TileEntity;
import com.raoulvdberge.refinedstorage.apiimpl.network.node.diskdrive.NetworkNodeDiskDrive;

final class Monitor {
    // A public dial has no player identity. Fail closed, even for an inactive security device.
    private static final NetworkSamples<INetwork, Boolean> PUBLIC =
            new NetworkSamples<>(1, Monitor::checkAccess);

    private static boolean checkAccess(INetwork network) {
        if (network.getNodeGraph().all().stream().noneMatch(entry -> entry instanceof ISecurityCardContainer)) return true;
        // A short security change must also end the public transfer interval.
        if (network instanceof NetworkFlow.Observed)
            ((NetworkFlow.Observed) network).machinometry$setFlow(null);
        ITEMS.invalidate(network);
        FLUID.invalidate(network);
        BACKLOG.invalidate(network);
        ERRORS.invalidate(network);
        PROGRESS.invalidate(network);
        return false;
    }

    private static final NetworkSamples<INetwork, Long> ITEMS = new NetworkSamples<>(20, network ->
            network.getItemStorageCache().getList().getStacks().stream().mapToLong(e -> e.getCount()).sum());
    private static final NetworkSamples<INetwork, Long> FLUID = new NetworkSamples<>(20, network ->
            network.getFluidStorageCache().getList().getStacks().stream().mapToLong(e -> e.amount).sum());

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
                    .filter(task -> task.getCraftingMonitorElements().stream().anyMatch(CraftingMonitorElementError.class::isInstance))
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
                    Monitor.sample(level.getTileEntity(pos), level.getTotalWorldTime(), dial)) {
                @Override public com.nstut.machinometry.api.Reading sampleTracked(net.minecraft.world.WorldServer level,
                                             net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing face,
                        com.nstut.machinometry.api.History history) {
                    return Monitor.sample(level.getTileEntity(pos), level.getTotalWorldTime(), dial, history);
                }

                public boolean acceptsTarget(net.minecraft.world.WorldServer level,
                                             net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing face) {
                    return Monitor.accepts(level, level.getTileEntity(pos), dial);
                }
            };
        }
    }

    // Validate the node type without requesting a forecast, enumerating the network or subscribing to transfers.
    private static boolean accepts(net.minecraft.world.WorldServer level, TileEntity target, Dial dial) {
        boolean controller = target instanceof TileController;
        if (!controller && !(target instanceof TileNode<?>)) return false;
        com.raoulvdberge.refinedstorage.api.network.node.INetworkNode node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getPos());
        switch (dial) {
            case SELECTED_ITEM_STOCK: return node instanceof NetworkNodeStorageMonitor;
            case WIRELESS_RANGE: return node instanceof NetworkNodeWirelessTransmitter;
            case CRAFTER_SLOTS: return node instanceof NetworkNodeCrafter;
            case EXTERNAL_ITEM_STORAGE: return node instanceof NetworkNodeExternalStorage;
            case ITEM_DISK_EXHAUSTION: case ITEM_DISK_DEPLETION:
            case FLUID_DISK_EXHAUSTION: case FLUID_DISK_DEPLETION:
            case ITEM_DISK_CAPACITY: case FLUID_DISK_CAPACITY:
            case DISK_OCCUPANCY: case SATURATION_ALARM:
                return node instanceof NetworkNodeDiskDrive;
            default: return controller || node != null;
        }
    }

    static Reading sample(TileEntity target, long tick, Dial dial) {
        return sample(target, tick, dial, null);
    }

    static Reading sample(TileEntity target, long tick, Dial dial, com.nstut.machinometry.api.History history) {
        if (target == null || target.isInvalid() || !(target.getWorld() instanceof WorldServer))
            return DiskForecast.reset(target);
        // The BE getters create replacement nodes on a cache miss. Read only existing entries.
        WorldServer level = (WorldServer) target.getWorld();
        boolean controller = target instanceof TileController;
        if (!controller && !(target instanceof TileNode<?>)) return DiskForecast.reset(target);
        com.raoulvdberge.refinedstorage.api.network.node.INetworkNode node = controller ? null : API.instance().getNetworkNodeManager(level).getNode(target.getPos());
        INetwork network = controller ? (TileController) target
                : node == null ? null : node.getNetwork();
        if (network == null || !PUBLIC.read(network, tick)) return DiskForecast.reset(target);
        if (history != null && "network".equals(com.nstut.machinometry.api.MeasurementProfile.forId(dial.instrument.id()).scope()))
            history.trackNetwork(network);
        switch (dial) {
            case CRAFTING_BACKLOG: return BACKLOG.read(network, tick);
            case CRAFTING_ERRORS: return ERRORS.read(network, tick);
            case SELECTED_ITEM_STOCK: {
                if (!(node instanceof NetworkNodeStorageMonitor) || !node.canUpdate()) return Reading.unavailable();
                NetworkNodeStorageMonitor monitor = (NetworkNodeStorageMonitor) node;
                if (monitor.getItemFilters().getStackInSlot(0).isEmpty())
                    return Reading.unavailable();
                if (history != null) history.track(monitor, java.util.Arrays.asList(
                        monitor.getItemFilters().getStackInSlot(0).serializeNBT(), monitor.getCompare()));
                int flags = monitor.getCompare();
                if (flags == (IComparer.COMPARE_DAMAGE | IComparer.COMPARE_NBT)) return Reading.of(monitor.getAmount());
                // RS 1.6.16 has no getStacks(filter), and getAmount() stops at the first match.
                net.minecraft.item.ItemStack filter = monitor.getItemFilters().getStackInSlot(0);
                IComparer comparer = API.instance().getComparer();
                return SelectedStock.sum(network.getItemStorageCache().getList().getStacks(),
                        stack -> comparer.isEqual(stack, filter, flags) ? stack.getCount() : 0);
            }
            case WIRELESS_RANGE: {
                if (!(node instanceof NetworkNodeWirelessTransmitter) || !node.canUpdate()) return Reading.unavailable();
                int range = ((NetworkNodeWirelessTransmitter) node).getRange();
                return range >= 0 ? Reading.of(range) : Reading.unavailable();
            }
            case CRAFTER_SLOTS: {
                if (!(node instanceof NetworkNodeCrafter)) return Reading.unavailable();
                net.minecraftforge.items.IItemHandler patterns = ((NetworkNodeCrafter) node).getPatternInventory();
                int used = 0;
                for (int slot = 0; slot < patterns.getSlots(); slot++)
                    if (!patterns.getStackInSlot(slot).isEmpty()) used++;
                return Reading.of(used, patterns.getSlots());
            }
            case EXTERNAL_ITEM_STORAGE: {
                if (!(node instanceof NetworkNodeExternalStorage) || !node.canUpdate()) return Reading.unavailable();
                NetworkNodeExternalStorage bridge = (NetworkNodeExternalStorage) node;
                if (bridge.getType() != IType.ITEMS || bridge.getItemStorages().size() != 1
                        || bridge.getItemStorages().get(0).getClass() != StorageExternalItem.class
                        || !level.isBlockLoaded(target.getPos().offset(bridge.getDirection()))) return Reading.unavailable();
                IItemHandler handler = WorldUtils.getItemHandler(bridge.getFacingTile(), bridge.getDirection().getOpposite());
                return handler == null ? Reading.unavailable() : EXTERNAL.read(handler, tick);
            }
            case ITEM_INSERTION: case ITEM_EXTRACTION: case FLUID_INSERTION: case FLUID_EXTRACTION:
                return network instanceof TileController ? NetworkFlow.sample(network, ((TileController) network).getWorld(), dial) : Reading.unavailable();
            case NODE_ACTIVITY: return Reading.of((controller ? network.canRun() : node.canUpdate()) ? 1 : 0, 1);
            case DEVICE_COUNTER: return Reading.of(network.getNodeGraph().all().size());
            case ENERGY_RESERVE: {
                com.raoulvdberge.refinedstorage.api.energy.IEnergy energy = network.getEnergy();
                return energy.getCapacity() > 0
                        ? Reading.of(energy.getStored(), energy.getCapacity()) : Reading.unavailable();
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
                if (!(node instanceof NetworkNodeDiskDrive)) return DiskForecast.reset(target);
                NetworkNodeDiskDrive drive = (NetworkNodeDiskDrive) node;
                for (com.raoulvdberge.refinedstorage.api.storage.disk.IStorageDisk<?> disk : items ? drive.getItemDisks() : drive.getFluidDisks()) {
                    if (disk != null) {
                        if (forecast) media.add(disk);
                        totals.add(disk.getStored(), disk.getCapacity());
                    }
                }
                if (forecast && !(node.canUpdate())) return DiskForecast.reset(target);
                return forecast ? DiskForecast.read(target, network, media, tick, items, empty, totals.reading())
                        : totals.reading();
            }
            case DISK_OCCUPANCY: case SATURATION_ALARM: {
                if (!(node instanceof NetworkNodeDiskDrive)) return Reading.unavailable();
                NetworkNodeDiskDrive drive = (NetworkNodeDiskDrive) node;
                int used = 0, full = 0;
                com.raoulvdberge.refinedstorage.api.storage.disk.IStorageDisk<?>[] items = drive.getItemDisks();
                com.raoulvdberge.refinedstorage.api.storage.disk.IStorageDisk<?>[] fluids = drive.getFluidDisks();
                if (dial == Dial.SATURATION_ALARM && !drive.canUpdate()) return Reading.unavailable();
                for (int slot = 0; slot < items.length; slot++) {
                    com.raoulvdberge.refinedstorage.api.storage.disk.IStorageDisk<?> disk =
                            items[slot] != null ? items[slot] : fluids[slot];
                    if (disk == null) continue;
                    used++;
                    if (disk.getCapacity() > 0 && disk.getStored() >= disk.getCapacity()) full++;
                }
                return Dial.diskReading(dial, used, full, items.length);
            }
            case PATTERN_INDEX: return Reading.of(network.getCraftingManager().getPatterns().size());
            default: return Reading.unavailable();
        }
    }
}
