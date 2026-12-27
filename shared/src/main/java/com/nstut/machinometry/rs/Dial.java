package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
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
    PATTERN_INDEX("patterns", 128);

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

    ProbeBlock create() {
        return new ProbeBlock(instrument, (level, pos, face) ->
                Monitor.sample(level.getBlockEntity(pos), level.getGameTime(), this));
    }
}
