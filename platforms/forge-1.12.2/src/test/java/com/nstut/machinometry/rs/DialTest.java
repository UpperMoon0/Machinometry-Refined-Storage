package com.nstut.machinometry.rs;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class DialTest {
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
