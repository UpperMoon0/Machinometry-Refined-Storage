package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Reading;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DiskForecastTest {
    private Object drive = new String("2,64,10");
    private Object network = new Object();
    private Object disk = new Object();

    private Reading sample(int tick, int used, boolean empty) {
        return DiskForecast.read(drive, network, Collections.singletonList(disk), tick,
                true, empty, Reading.of(used, 1000));
    }

    private void fill() {
        for (int tick = 0; tick < 200; tick += 10) assertFalse(sample(tick, tick, false).available());
        assertEquals(40, sample(200, 200, false).value().intValueExact());
    }

    @Test public void rollingGrowthAndOppositeTrendAreIndependent() {
        fill();
        for (int tick = 210; tick <= 500; tick += 10) {
            assertEquals((1000 - tick + 19) / 20, sample(tick, tick, false).value().intValueExact());
            assertFalse(sample(tick, tick, true).available());
        }
        for (int tick = 510; tick < 700; tick += 10)
            assertFalse(sample(tick, 1000 - tick, true).available());
        assertEquals(15, sample(700, 300, true).value().intValueExact());
        assertFalse(sample(700, 300, false).available());
    }

    @Test public void equalCoordinatesDoNotCarryHistoryIntoReplacementDrives() {
        fill();
        Object replacement = new String("2,64,10");
        assertEquals(drive, replacement);
        assertNotSame(drive, replacement);
        drive = replacement;
        assertFalse(sample(210, 210, false).available());
    }

    @Test public void interleavedDialsSeeAnExactEndpointImmediately() {
        fill();
        assertEquals(0, sample(205, 1000, false).value().signum());
        fill();
        assertEquals(0, sample(205, 0, true).value().signum());
    }

    @Test public void interleavedReversalCannotReuseThePreviousSlope() {
        fill();
        assertFalse(sample(205, 180, false).available());
        assertFalse(sample(205, 180, true).available());
        assertFalse(sample(210, 210, false).available());
        fill();
        assertTrue(sample(202, 240, false).available());
        assertFalse(sample(205, 220, false).available());
        assertEquals(0, sample(207, 0, true).value().signum());
        assertFalse(sample(210, 210, false).available());
    }

    @Test public void replacementOrSameCapacitySwapResets() {
        fill();
        disk = new Object();
        assertFalse(sample(210, 210, false).available());
        fill();
        network = new Object();
        assertFalse(sample(210, 210, false).available());
        fill();
        DiskForecast.reset(drive);
        assertFalse(sample(210, 210, false).available());
    }

    @Test public void gapsNoGrowthAndUnlimitedCapacityInvalidate() {
        fill();
        assertFalse(sample(231, 220, false).available());
        fill();
        sample(210, 200, false);
        assertFalse(sample(220, 200, false).available());
        fill();
        assertFalse(DiskForecast.read(drive, network, Collections.singletonList(disk), 210,
                true, false, Reading.unavailable()).available());
        assertFalse(sample(220, 220, false).available());
        assertEquals(0, sample(230, 1000, false).value().signum());
    }
}
