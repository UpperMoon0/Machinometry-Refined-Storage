package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Reading;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/** A drive's recent net trend, never a transfer or guaranteed deadline. */
final class DiskForecast {
    private static final WeakHashMap<Object, DriveHistory> WATCHES = new WeakHashMap<>();

    private static final class DriveHistory {
        final WeakReference<Object> owner;
        final DiskForecast[] pair = new DiskForecast[2];

        DriveHistory(Object drive) {
            owner = new WeakReference<>(drive);
        }
    }
    private final WeakReference<Object> network;
    private final List<WeakReference<Object>> disks = new ArrayList<>();
    private final BigDecimal capacity;
    private final BigDecimal[] used = new BigDecimal[22];
    private final long[] ticks = new long[22];
    private int start, count;
    private long lastChange, observedAt;
    private BigDecimal observed;
    private int direction;

    private DiskForecast(Object grid, List<Object> media, BigDecimal capacity) {
        network = new WeakReference<>(grid);
        for (Object disk : media) disks.add(new WeakReference<>(disk));
        this.capacity = capacity;
    }

    private boolean matches(Object grid, List<Object> media, Reading snapshot) {
        if (network.get() != grid || disks.size() != media.size()
                || capacity.compareTo(snapshot.capacity()) != 0) return false;
        for (int i = 0; i < disks.size(); i++)
            if (disks.get(i).get() != media.get(i)) return false;
        return true;
    }

    static synchronized Reading reset(Object drive) {
        WATCHES.remove(drive);
        return Reading.unavailable();
    }

    static synchronized Reading read(Object drive, Object grid, List<Object> media, long tick,
                                     boolean items, boolean empty, Reading snapshot) {
        DriveHistory history = WATCHES.get(drive);
        if (history != null && history.owner.get() != drive) {
            // WeakHashMap uses equals. Replace the weak key too when the block changed.
            WATCHES.remove(drive);
            history = null;
        }
        if (grid == null || media.isEmpty() || !snapshot.available() || snapshot.capacity().signum() <= 0) {
            if (history != null) history.pair[items ? 0 : 1] = null;
            return Reading.unavailable();
        }
        if (history == null) {
            history = new DriveHistory(drive);
            WATCHES.put(drive, history);
        }
        DiskForecast[] pair = history.pair;
        int slot = items ? 0 : 1;
        if (pair[slot] == null || !pair[slot].matches(grid, media, snapshot))
            pair[slot] = new DiskForecast(grid, media, snapshot.capacity());
        return pair[slot].estimate(tick, snapshot.value(), empty);
    }

    private Reading estimate(long tick, BigDecimal value, boolean empty) {
        // Track every observation, even when several probes share one history
        // slot. A reversal invalidates the trend before either dial can read it.
        if (count > 0 && (tick < observedAt || tick - observedAt > 20)) count = 0;
        if (count > 0) {
            int movement = value.compareTo(observed);
            if (movement != 0) {
                if (direction != movement) {
                    start = 0;
                    count = 1;
                    ticks[0] = observedAt;
                    used[0] = observed;
                }
                direction = movement;
                lastChange = tick;
            } else if (tick - lastChange >= 20) count = 0;
        }
        observed = value;
        observedAt = tick;
        if (count == 0) {
            start = direction = 0;
            lastChange = tick;
        }
        int previous = (start + count + used.length - 1) % used.length;
        if (count == 0 || tick - ticks[previous] >= 10) {
            while (count > 1 && tick - ticks[(start + 1) % ticks.length] >= 200) {
                start = (start + 1) % ticks.length;
                count--;
            }
            previous = (start + count++) % ticks.length;
            ticks[previous] = tick;
            used[previous] = value;
        }
        // Other probes may sample the drive between history slots. Evaluate
        // the endpoint against this snapshot, retaining a common trend.
        BigDecimal remaining = empty ? value : capacity.subtract(value);
        if (remaining.signum() == 0) return Reading.of(0);
        long span = ticks[previous] - ticks[start];
        if (span < 200 || direction != (empty ? -1 : 1)) return Reading.unavailable();
        BigDecimal delta = used[previous].subtract(used[start]).abs();
        if (delta.signum() == 0) return Reading.unavailable();
        return Reading.of(remaining.multiply(BigDecimal.valueOf(span))
                .divide(delta.multiply(BigDecimal.valueOf(20)), 0, RoundingMode.CEILING));
    }
}
