package com.nstut.machinometry.rs;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class DialTest {
    @Test public void selectedStockCountsEveryMatchingVariant() {
        java.util.List<Long> variants = Arrays.asList(12L, -1L, 30L);
        assertEquals(42, SelectedStock.sum(variants, n -> n > 0 ? n : 0).value().intValueExact());
        assertEquals(0, SelectedStock.sum(variants, n -> 0).value().signum());
        assertFalse(SelectedStock.sum(variants, n -> n).available());
        assertEquals("9223372036854775808", SelectedStock.sum(Arrays.asList(Long.MAX_VALUE, 1L),
                n -> n).value().toPlainString());
    }

    @Test public void controllerReturnSemantics() {
        assertEquals(27, Dial.values().length);
        assertEquals(11, NetworkFlow.accepted(true, 15, 4, false));
        assertEquals(4, NetworkFlow.accepted(false, 15, 4, false));
        assertEquals(15, NetworkFlow.accepted(true, 15, 0, false));
        assertEquals(0, NetworkFlow.accepted(true, 15, 1, true));
        assertEquals(0, NetworkFlow.accepted(true, 15, 15, false));
        assertEquals(0, NetworkFlow.accepted(false, 15, 0, false));
        assertEquals(0, NetworkFlow.accepted(false, 15, 16, false));
    }

    @Test public void closedTicksOnlyWithWarmupAndExactAccumulation() {
        NetworkFlow.Window window = new NetworkFlow.Window(0);
        window.add(0, 5);
        window.add(1, Long.MAX_VALUE);
        window.add(1, Long.MAX_VALUE);
        assertFalse(window.read(20).available());
        window.add(21, 8);
        assertEquals("18446744073709551614", window.read(21).value().toPlainString());
        assertEquals(8, window.read(22).value().intValueExact());
        assertTrue(window.expired(43));
        assertTrue(window.expired(1));
    }

    @Test public void capacityPreservesPrecisionAndRejectsUnlimitedOrUnknown() {
        Dial.DiskTotals totals = new Dial.DiskTotals();
        assertFalse(totals.reading().available());
        for (int i = 0; i < 4; ++i) totals.add(1L << 61, 1L << 62);
        assertEquals("18446744073709551616", totals.reading().capacity().toPlainString());
        assertEquals(7, totals.reading().signal(Dial.ITEM_DISK_CAPACITY.instrument));
        totals.add(200, -1);
        assertFalse(totals.reading().available());
    }

    @Test public void emptyDriveHasAvailableOccupancyButNoSaturationRatio() {
        com.nstut.machinometry.api.Reading occupancy = Dial.diskReading(Dial.DISK_OCCUPANCY, 0, 0, 8);
        assertTrue(occupancy.available());
        assertEquals(0, occupancy.value().intValueExact());
        assertFalse(Dial.diskReading(Dial.SATURATION_ALARM, 0, 0, 8).available());
    }

    @Test public void fullDiskRatioUsesInstalledCount() {
        com.nstut.machinometry.api.Reading full = Dial.diskReading(Dial.SATURATION_ALARM, 2, 2, 8);
        assertEquals(15, full.signal(Dial.SATURATION_ALARM.instrument));
        com.nstut.machinometry.api.Reading slots = Dial.diskReading(Dial.DISK_OCCUPANCY, 2, 2, 8);
        assertEquals(3, slots.signal(Dial.DISK_OCCUPANCY.instrument));
    }

    @Test public void platformUnitsCoverTheSameNumberOfBuckets() {
        assertEquals(256L * StorageInstruments.BUCKET, Dial.FLUID_STOCK.instrument.fullScale().longValueExact());
        assertEquals(Dial.values().length, Arrays.stream(Dial.values()).map(Dial::path).distinct().count());
    }

    @Test public void allRegisteredDialsHaveLegacyResources() {
        String root = "/assets/" + Dial.MOD + "/";
        assertNotNull(DialTest.class.getResource("/mcmod.info"));
        assertNotNull(DialTest.class.getResource(root + "lang/en_us.lang"));
        for (Dial dial : Dial.values()) {
            for (String folder : Arrays.asList("models/block", "models/item", "blockstates", "recipes")) {
                String path = root + folder + "/" + dial.path() + ".json";
                assertNotNull(path, DialTest.class.getResource(path));
            }
        }
    }
}
