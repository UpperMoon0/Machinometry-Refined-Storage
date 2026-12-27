package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Reading;
import java.lang.ref.WeakReference;
import java.math.BigInteger;
import net.minecraft.world.WorldServer;
import net.minecraft.world.World;

/**
 * One bounded, lazy subscription per observed RS network. Never retain the server
 * or level after the target disappears. All operations run on the logical server.
 */
public final class NetworkFlow {
    public enum Lane { ITEM_IN, ITEM_OUT, FLUID_IN, FLUID_OUT }

    // TileController.equals uses position and dimension. Store the subscription on
    // the exact instance so a replacement at the same position starts cold.
    public interface Observed {
        NetworkFlow machinometry$getFlow();
        void machinometry$setFlow(NetworkFlow flow);
    }
    private static final Lane[] LANES = Lane.values();


    public static void returned(Object result, Object controller, Object original, int requested, Object action, int index) {
        if (action != com.raoulvdberge.refinedstorage.api.util.Action.PERFORM || original == null || requested <= 0)
            return;
        if (index == 0 && ((net.minecraft.item.ItemStack) original).isEmpty()) return;
        World world = ((net.minecraft.tileentity.TileEntity) controller).getWorld();
        if (!(world instanceof WorldServer) || !((WorldServer) world).isCallingFromMinecraftThread()) return;
        NetworkFlow flow = ((Observed) controller).machinometry$getFlow();
        if (flow == null || flow.windows[index] == null) return;
        int count = result == null ? 0 : index < 2 ? ((net.minecraft.item.ItemStack) result).getCount()
                : ((net.minecraftforge.fluids.FluidStack) result).amount;
        flow.committed(LANES[index], accepted(index % 2 == 0, requested, count, original == result));
    }

    static int accepted(boolean insertion, int requested, int returned, boolean unchanged) {
        if (requested <= 0 || returned < 0 || returned > requested) return 0;
        // When all targets are extraction-only RS returns the untouched template.
        return insertion ? (unchanged ? 0 : requested - returned) : returned;
    }

    private final Window[] windows = new Window[Lane.values().length];
    private WeakReference<WorldServer> clock = new WeakReference<>(null);

    static Reading sample(Object source, World level, Dial dial) {
        if (!(level instanceof WorldServer) || !(source instanceof Observed))
            return Reading.unavailable();
        Lane lane;
        switch (dial) {
            case ITEM_INSERTION: lane = Lane.ITEM_IN; break;
            case ITEM_EXTRACTION: lane = Lane.ITEM_OUT; break;
            case FLUID_INSERTION: lane = Lane.FLUID_IN; break;
            case FLUID_EXTRACTION: lane = Lane.FLUID_OUT; break;
            default: throw new IllegalArgumentException("Not a transfer dial");
        }
        Observed observed = (Observed) source;
        NetworkFlow flow = observed.machinometry$getFlow();
        if (flow == null) observed.machinometry$setFlow(flow = new NetworkFlow());
        return flow.watch((WorldServer) level, lane);
    }

    private Reading watch(WorldServer level, Lane lane) {
        WorldServer shared = level;
        if (clock.get() != shared) {
            java.util.Arrays.fill(windows, null);
            clock = new WeakReference<>(shared);
        }
        long now = shared.getTotalWorldTime();
        int i = lane.ordinal();
        if (windows[i] == null || windows[i].expired(now)) windows[i] = new Window(now);
        return windows[i].read(now);
    }

    public void committed(Lane lane, long amount) {
        Window window = windows[lane.ordinal()];
        if (amount <= 0 || window == null) return;
        WorldServer level = clock.get();
        if (level == null || window.expired(level.getTotalWorldTime())) {
            windows[lane.ordinal()] = null;
            return;
        }
        window.add(level.getTotalWorldTime(), amount);
    }

    // Include space for the current tick, but display only 20 complete ticks.
    static final class Window {
        private final long start;
        private long lastWatch;
        private final long[] stamps = new long[21];
        private final BigInteger[] amounts = new BigInteger[21];
        private long lastRead = Long.MIN_VALUE;
        private Reading cached;

        Window(long start) {
            this.start = lastWatch = start;
        }

        boolean expired(long now) {
            return now < lastWatch || now - lastWatch > 20;
        }

        void add(long now, long value) {
            if (value <= 0 || now <= start) return;
            int i = (int) Math.floorMod(now, 21L);
            BigInteger old = stamps[i] == now && amounts[i] != null ? amounts[i] : BigInteger.ZERO;
            amounts[i] = old.add(BigInteger.valueOf(value));
            stamps[i] = now;
        }

        Reading read(long now) {
            lastWatch = now;
            if (now - start <= 20) return Reading.unavailable();
            if (lastRead == now) return cached;
            BigInteger sum = BigInteger.ZERO;
            for (int i = 0; i < amounts.length; i++) {
                long age = now - stamps[i];
                if (amounts[i] != null && age > 0 && age <= 20) sum = sum.add(amounts[i]);
            }
            lastRead = now;
            return cached = Reading.of(sum);
        }
    }
}
