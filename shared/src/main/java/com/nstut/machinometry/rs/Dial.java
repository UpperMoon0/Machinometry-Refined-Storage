package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
    SELECTED_ITEM_STOCK("items", 65536),
    WIRELESS_RANGE("blocks", 64),
    CRAFTER_SLOTS("slots", 9),
    EXTERNAL_ITEM_STORAGE("items", 65536),
    CRAFTING_BACKLOG("items", 1024),
    CRAFTING_ERRORS("tasks", 1),
    NODE_ACTIVITY("active", 1),
    DEVICE_COUNTER("nodes", 64),
    ENERGY_RESERVE(StorageInstruments.ENERGY_UNIT, 100000),
    ITEM_STOCK("items", 65536),
    FLUID_STOCK(StorageInstruments.FLUID_UNIT, StorageInstruments.BUCKET * 256),
    CRAFTING_MONITOR("tasks", 8),
    DISK_OCCUPANCY("slots", 8),
    SATURATION_ALARM("full disks", 8),
    CRAFTING_PROGRESS("%", 100),
    ENERGY_DEMAND(StorageInstruments.ENERGY_UNIT + "/t", 256),
    PATTERN_INDEX("patterns", 128),
    ITEM_DISK_EXHAUSTION("s (est.)", 3600),
    ITEM_DISK_DEPLETION("s (est.)", 3600),
    FLUID_DISK_EXHAUSTION("s (est.)", 3600),
    FLUID_DISK_DEPLETION("s (est.)", 3600),
    ITEM_DISK_CAPACITY("items", 65536),
    FLUID_DISK_CAPACITY(StorageInstruments.FLUID_UNIT, StorageInstruments.BUCKET * 256),
    ITEM_INSERTION("items/s", 128),
    ITEM_EXTRACTION("items/s", 128),
    FLUID_INSERTION(StorageInstruments.FLUID_UNIT + "/s", StorageInstruments.BUCKET * 16),
    FLUID_EXTRACTION(StorageInstruments.FLUID_UNIT + "/s", StorageInstruments.BUCKET * 16);

    static final String MOD = "machinometry_refined_storage";
    final Instrument instrument;

    Dial(String unit, long scale) {
        instrument = new Instrument(MOD + ":" + path(), unit, BigDecimal.valueOf(scale));
    }

    String path() { return name().toLowerCase(Locale.ROOT); }

    static Reading diskReading(Dial dial, int used, int full, int slots) {
        if (dial == DISK_OCCUPANCY) return Reading.of(used, slots);
        return used == 0 ? Reading.unavailable() : Reading.of(full, used);
    }

    static final class DiskTotals {
        private java.math.BigInteger stored = java.math.BigInteger.ZERO;
        private java.math.BigInteger capacity = java.math.BigInteger.ZERO;
        private boolean finite = true;

        void add(long count, long maximum) {
            if (count < 0 || maximum <= 0 || maximum == Long.MAX_VALUE || count > maximum) {
                finite = false;
                return;
            }
            stored = stored.add(java.math.BigInteger.valueOf(count));
            capacity = capacity.add(java.math.BigInteger.valueOf(maximum));
        }

        Reading reading() {
            return finite && capacity.signum() > 0 ? Reading.of(stored, capacity) : Reading.unavailable();
        }
    }

    ProbeBlock create() {
        return new ProbeBlock(instrument, (level, pos, face) ->
                Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), this));
    }
}
