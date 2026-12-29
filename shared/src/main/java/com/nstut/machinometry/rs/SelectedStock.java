package com.nstut.machinometry.rs;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;
import java.util.function.ToLongFunction;

/** A fuzzy filter can match several individually indexed variants of one item. */
final class SelectedStock {
    private SelectedStock() {}

    static <T> Reading sum(Iterable<T> variants, ToLongFunction<T> matchedCount) {
        BigInteger total = BigInteger.ZERO;
        for (T variant : variants) {
            long count = matchedCount.applyAsLong(variant);
            if (count < 0) return Reading.unavailable();
            total = total.add(BigInteger.valueOf(count));
        }
        return Reading.of(total);
    }
}
