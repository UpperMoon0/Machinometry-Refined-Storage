package com.nstut.machinometry.rs;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class DialTest {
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
        assertEquals(256L * StorageInstruments.BUCKET, Dial.FLUID_STOCK.instrument.fullScale().longValueExact());
        assertEquals(Dial.values().length, Arrays.stream(Dial.values()).map(Dial::path).distinct().count());
    }
}
