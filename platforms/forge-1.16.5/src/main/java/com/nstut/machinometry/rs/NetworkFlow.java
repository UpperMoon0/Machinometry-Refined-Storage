package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Reading;
import java.lang.ref.WeakReference;
import java.math.BigInteger;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;

/**
 * One bounded, lazy subscription per observed RS network. Never retain the server
 * or level after the target disappears. All operations run on the logical server.
 */
public final class NetworkFlow {
    public enum Lane { ITEM_IN, ITEM_OUT, FLUID_IN, FLUID_OUT }

    private final Window[] windows = new Window[Lane.values().length];
    private WeakReference<ServerWorld> clock = new WeakReference<>(null);

    static Reading sample(Object source, World level, Dial dial) {
        if (!(level instanceof ServerWorld) || !(source instanceof FlowSource))
            return Reading.unavailable();
        Lane lane;
        switch (dial) {
            case ITEM_INSERTION: lane = Lane.ITEM_IN; break;
            case ITEM_EXTRACTION: lane = Lane.ITEM_OUT; break;
            case FLUID_INSERTION: lane = Lane.FLUID_IN; break;
            case FLUID_EXTRACTION: lane = Lane.FLUID_OUT; break;
            default: throw new IllegalArgumentException("Not a transfer dial");
        }
        return ((FlowSource) source).machinometry$flow().watch((ServerWorld) level, lane);
    }

    private Reading watch(ServerWorld level, Lane lane) {
        ServerWorld shared = level.getServer().overworld();
        if (clock.get() != shared) {
            java.util.Arrays.fill(windows, null);
            clock = new WeakReference<>(shared);
        }
        long now = shared.getGameTime();
        int i = lane.ordinal();
        if (windows[i] == null || windows[i].expired(now)) windows[i] = new Window(now);
        return windows[i].read(now);
    }

    public void committed(Lane lane, long amount) {
        Window window = windows[lane.ordinal()];
        if (amount <= 0 || window == null) return;
        ServerWorld level = clock.get();
        if (level == null || window.expired(level.getGameTime())) {
            windows[lane.ordinal()] = null;
            return;
        }
        window.add(level.getGameTime(), amount);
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
