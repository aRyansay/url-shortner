package com.aryan.shortener.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class Base62Test {

    @Test
    void encodesZeroAsSingleCharacter() {
        assertThat(Base62.encode(0)).isEqualTo("0");
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 61, 62, 3844, 123456789L, 9007199254740993L})
    void encodeThenDecodeRoundTrips(long value) {
        String encoded = Base62.encode(value);
        long decoded = Base62.decode(encoded);
        assertThat(decoded).isEqualTo(value);
    }

    @Test
    void largerValuesProduceLongerOrEqualLengthCodes() {
        String small = Base62.encode(100);
        String large = Base62.encode(100_000_000_000L);
        assertThat(large.length()).isGreaterThan(small.length());
    }

    @Test
    void rejectsInvalidCharacters() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> Base62.decode("!!!"));
    }
}
