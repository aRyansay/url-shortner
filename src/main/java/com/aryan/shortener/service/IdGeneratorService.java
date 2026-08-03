package com.aryan.shortener.service;

import com.aryan.shortener.config.AppProperties;
import org.springframework.stereotype.Service;

/**
 * Snowflake-style unique id generator.
 *
 * Why this instead of the DB auto-increment the original project used:
 * an auto-increment primary key only guarantees uniqueness against a single
 * writer. The moment you run two instances of this service behind a load
 * balancer, both can hand out overlapping ranges depending on isolation/
 * replication setup, and either way every ID still costs a DB round trip
 * before you can even encode a short code. This generator produces a
 * unique 63-bit long entirely in memory, with no DB dependency on the
 * write path, and is safe across many instances as long as each one is
 * configured with a distinct machine id (app.id-generator.machine-id).
 *
 * Layout (63 usable bits):
 *   41 bits  - milliseconds since a custom epoch (good for ~69 years)
 *   10 bits  - machine id (0-1023, one per running instance)
 *   12 bits  - per-millisecond sequence (0-4095 ids/ms/instance)
 */
@Service
public class IdGeneratorService {

    // 2024-01-01T00:00:00Z - arbitrary custom epoch to keep the timestamp
    // component small relative to System.currentTimeMillis().
    private static final long CUSTOM_EPOCH = 1704067200000L;

    private static final long MACHINE_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_MACHINE_ID = (1L << MACHINE_ID_BITS) - 1;
    private static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1;

    private static final long MACHINE_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_ID_BITS;

    private final long machineId;

    private long lastTimestamp = -1L;
    private long sequence = 0L;

    public IdGeneratorService(AppProperties appProperties) {
        long configured = appProperties.getIdGenerator().getMachineId();
        if (configured < 0 || configured > MAX_MACHINE_ID) {
            throw new IllegalArgumentException(
                    "app.id-generator.machine-id must be between 0 and " + MAX_MACHINE_ID);
        }
        this.machineId = configured;
    }

    public synchronized long nextId() {
        long timestamp = currentTime();

        if (timestamp < lastTimestamp) {
            // Clock moved backwards (NTP adjustment, etc). Rather than risk a
            // duplicate id, wait it out - this is a deliberate correctness-
            // over-latency tradeoff worth being able to explain in an interview.
            timestamp = waitUntil(lastTimestamp);
        }

        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                // Exhausted this millisecond's sequence space, roll to the next one.
                timestamp = waitUntil(lastTimestamp + 1);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - CUSTOM_EPOCH) << TIMESTAMP_SHIFT)
                | (machineId << MACHINE_ID_SHIFT)
                | sequence;
    }

    private long currentTime() {
        return System.currentTimeMillis();
    }

    private long waitUntil(long targetTimestamp) {
        long current = currentTime();
        while (current < targetTimestamp) {
            current = currentTime();
        }
        return current;
    }
}
