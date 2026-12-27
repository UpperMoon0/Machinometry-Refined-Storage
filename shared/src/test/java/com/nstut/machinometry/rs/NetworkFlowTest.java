package com.nstut.machinometry.rs;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class NetworkFlowTest {
    @Test void waitForCompleteTicksAndShareTheRead() {
        var window = new NetworkFlow.Window(100);
        window.add(100, 88);
        window.add(101, 9);
        window.add(120, 1);
        window.add(121, 5);
        assertFalse(window.read(120).available());
        var reading = window.read(121);
        assertEquals(10, reading.value().intValueExact());
        assertSame(reading, window.read(121));
        assertEquals(6, window.read(122).value().intValueExact());
        assertEquals(5, window.read(141).value().intValueExact());
        assertEquals(0, window.read(142).value().intValueExact());
    }

    @Test void largeAmountsStayExactAndGapsExpire() {
        var window = new NetworkFlow.Window(0);
        window.add(4, Long.MAX_VALUE);
        window.add(4, Long.MAX_VALUE);
        window.add(4, -1);
        window.add(4, 0);
        assertFalse(window.expired(20));
        assertFalse(window.read(20).available());
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).shiftLeft(1), window.read(21).value().toBigIntegerExact());
        assertTrue(window.expired(42));
        assertTrue(window.expired(20));
    }
}
