package com.nstut.machinometry.rs;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class DialTest {
    @Test public void selectedStockCountsEveryMatchingVariant() {
        java.util.List<Long> variants = Arrays.asList(12L, -1L, 30L);
        assertEquals(42, SelectedStock.sum(variants, n -> n > 0 ? n : 0).value().intValueExact());
        assertEquals(0, SelectedStock.sum(variants, n -> 0).value().signum());
        assertFalse(SelectedStock.sum(variants, n -> n).available());
        assertEquals("9223372036854775808", SelectedStock.sum(Arrays.asList(Long.MAX_VALUE, 1L),
                n -> n).value().toPlainString());
    }

    @Test void capacityPreservesPrecisionAndRejectsUnlimitedOrUnknown() {
        var totals = new Dial.DiskTotals();
        assertFalse(totals.reading().available());
        for (int i = 0; i < 4; ++i) totals.add(1L << 61, 1L << 62);
        assertEquals("18446744073709551616", totals.reading().capacity().toPlainString());
        assertEquals(7, totals.reading().signal(Dial.ITEM_DISK_CAPACITY.instrument));
        totals.add(200, -1);
        assertFalse(totals.reading().available());
    }

    @Test void emptyDriveHasAvailableOccupancyButNoSaturationRatio() {
        var occupancy = Dial.diskReading(Dial.DISK_OCCUPANCY, 0, 0, 8);
        assertTrue(occupancy.available());
        assertEquals(0, occupancy.value().intValueExact());
        assertFalse(Dial.diskReading(Dial.SATURATION_ALARM, 0, 0, 8).available());
    }

    @Test void fullDiskRatioUsesInstalledCount() {
        var full = Dial.diskReading(Dial.SATURATION_ALARM, 2, 2, 8);
        assertEquals(15, full.signal(Dial.SATURATION_ALARM.instrument));
        var slots = Dial.diskReading(Dial.DISK_OCCUPANCY, 2, 2, 8);
        assertEquals(3, slots.signal(Dial.DISK_OCCUPANCY.instrument));
    }

    @Test void platformUnitsCoverTheSameNumberOfBuckets() {
        for (Dial dial : new Dial[]{Dial.FLUID_INSERTION, Dial.FLUID_EXTRACTION}) {
            assertEquals(StorageInstruments.FLUID_UNIT + "/s", dial.instrument.unit());
            assertEquals(16L * StorageInstruments.BUCKET, dial.instrument.fullScale().longValueExact());
        }
        for (Dial dial : new Dial[]{Dial.ITEM_INSERTION, Dial.ITEM_EXTRACTION}) {
            assertEquals("items/s", dial.instrument.unit());
            assertEquals(128, dial.instrument.fullScale().intValueExact());
        }
        assertEquals(256L * StorageInstruments.BUCKET, Dial.FLUID_STOCK.instrument.fullScale().longValueExact());
        assertEquals(Dial.values().length, Arrays.stream(Dial.values()).map(Dial::path).distinct().count());
    }
}
