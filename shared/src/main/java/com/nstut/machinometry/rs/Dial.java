package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
    SELECTED_ITEM_STOCK("items", 65536,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    WIRELESS_RANGE("blocks", 64,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CRAFTER_SLOTS("slots", 9,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    EXTERNAL_ITEM_STORAGE("items", 65536,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CRAFTING_BACKLOG("items", 1024,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CRAFTING_ERRORS("tasks", 1,
            new MeasurementProfile("panel", "network", "count", "none", 0, false)),
    NODE_ACTIVITY("active", 1,
            new MeasurementProfile("panel", "machine", "binary", "none", 0, false)),
    DEVICE_COUNTER("nodes", 64,
            new MeasurementProfile("panel", "network", "count", "none", 0, false)),
    ENERGY_RESERVE(StorageInstruments.ENERGY_UNIT, 100000,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    ITEM_STOCK("items", 65536,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    FLUID_STOCK(StorageInstruments.FLUID_UNIT, StorageInstruments.BUCKET * 256,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CRAFTING_MONITOR("tasks", 8,
            new MeasurementProfile("panel", "network", "count", "none", 0, false)),
    DISK_OCCUPANCY("slots", 8,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    SATURATION_ALARM("full disks", 8,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CRAFTING_PROGRESS("%", 100,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    ENERGY_DEMAND(StorageInstruments.ENERGY_UNIT + "/t", 256,
            new MeasurementProfile("panel", "network", "rate", "consumption", 0, false)),
    PATTERN_INDEX("patterns", 128,
            new MeasurementProfile("panel", "network", "count", "none", 0, false)),
    ITEM_DISK_EXHAUSTION("s (est.)", 3600,
            new MeasurementProfile("panel", "machine", "duration", "none", 0, true)),
    ITEM_DISK_DEPLETION("s (est.)", 3600,
            new MeasurementProfile("panel", "machine", "duration", "none", 0, true)),
    FLUID_DISK_EXHAUSTION("s (est.)", 3600,
            new MeasurementProfile("panel", "machine", "duration", "none", 0, true)),
    FLUID_DISK_DEPLETION("s (est.)", 3600,
            new MeasurementProfile("panel", "machine", "duration", "none", 0, true)),
    ITEM_DISK_CAPACITY("items", 65536,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    FLUID_DISK_CAPACITY(StorageInstruments.FLUID_UNIT, StorageInstruments.BUCKET * 256,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    ITEM_INSERTION("items/s", 128,
            new MeasurementProfile("panel", "network", "rate", "input", 20, false)),
    ITEM_EXTRACTION("items/s", 128,
            new MeasurementProfile("panel", "network", "rate", "output", 20, false)),
    FLUID_INSERTION(StorageInstruments.FLUID_UNIT + "/s", StorageInstruments.BUCKET * 16,
            new MeasurementProfile("panel", "network", "rate", "input", 20, false)),
    FLUID_EXTRACTION(StorageInstruments.FLUID_UNIT + "/s", StorageInstruments.BUCKET * 16,
            new MeasurementProfile("panel", "network", "rate", "output", 20, false));

    static final String MOD = "machinometry_refined_storage";
    final Instrument instrument;

    Dial(String unit, long scale, MeasurementProfile profile) {
        instrument = new Instrument(MOD + ":" + path(), unit, BigDecimal.valueOf(scale));
        profile.register(instrument);
        com.nstut.machinometry.api.Housing.register(instrument, HousingModels.boxes(instrument.id()));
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
        return Monitor.Blocks.create(this);
    }

    static {
        com.nstut.machinometry.api.ProbeModes.define("machinometry_refined_storage",
                "item_disk_exhaustion", "item_disk_depletion");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_refined_storage",
                "fluid_disk_exhaustion", "fluid_disk_depletion");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_refined_storage",
                "item_insertion", "item_extraction", "fluid_insertion", "fluid_extraction");
    }

    static {
        com.nstut.machinometry.api.History.Metric.DRAIN.register("machinometry_refined_storage",
                "selected_item_stock", "energy_reserve");
        com.nstut.machinometry.api.History.Metric.LOSS.register("machinometry_refined_storage",
                "wireless_range", "external_item_storage", "device_counter", "pattern_index");
        com.nstut.machinometry.api.History.Metric.RESERVE.register("machinometry_refined_storage",
                "crafter_slots", "item_disk_capacity", "fluid_disk_capacity");
        com.nstut.machinometry.api.History.Metric.RISE.register("machinometry_refined_storage",
                "crafting_backlog", "energy_demand");
        com.nstut.machinometry.api.History.Metric.ACTIVE.register("machinometry_refined_storage",
                "crafting_errors", "saturation_alarm", "crafting_monitor");
        com.nstut.machinometry.api.History.Metric.IDLE.register("machinometry_refined_storage",
                "node_activity");
        com.nstut.machinometry.api.History.Metric.VELOCITY.register("machinometry_refined_storage",
                "item_stock", "fluid_stock");
        com.nstut.machinometry.api.History.Metric.CHANGES.register("machinometry_refined_storage",
                "disk_occupancy");
        com.nstut.machinometry.api.History.Metric.STABLE.register("machinometry_refined_storage",
                "crafting_progress");
    }
}
