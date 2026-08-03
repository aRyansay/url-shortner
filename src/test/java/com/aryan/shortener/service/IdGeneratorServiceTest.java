package com.aryan.shortener.service;

import com.aryan.shortener.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class IdGeneratorServiceTest {

    private IdGeneratorService newGenerator(long machineId) {
        AppProperties props = new AppProperties();
        props.getIdGenerator().setMachineId(machineId);
        return new IdGeneratorService(props);
    }

    @Test
    void generatesUniqueIdsUnderSingleThreadedLoad() {
        IdGeneratorService generator = newGenerator(1);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 50_000; i++) {
            assertThat(ids.add(generator.nextId())).isTrue();
        }
    }

    @Test
    void generatesUniqueIdsUnderConcurrentLoad() throws InterruptedException {
        IdGeneratorService generator = newGenerator(2);
        int threadCount = 16;
        int idsPerThread = 5_000;

        Set<Long> ids = java.util.Collections.synchronizedSet(new HashSet<>());
        AtomicBoolean duplicateFound = new AtomicBoolean(false);
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);

        IntStream.range(0, threadCount).forEach(t -> pool.submit(() -> {
            for (int i = 0; i < idsPerThread; i++) {
                if (!ids.add(generator.nextId())) {
                    duplicateFound.set(true);
                }
            }
        }));

        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        assertThat(duplicateFound).isFalse();
        assertThat(ids).hasSize(threadCount * idsPerThread);
    }

    @Test
    void differentMachineIdsProduceDifferentIdsForSameMoment() {
        IdGeneratorService gen1 = newGenerator(1);
        IdGeneratorService gen2 = newGenerator(2);

        long id1 = gen1.nextId();
        long id2 = gen2.nextId();

        assertThat(id1).isNotEqualTo(id2);
    }

    @Test
    void rejectsOutOfRangeMachineId() {
        AppProperties props = new AppProperties();
        props.getIdGenerator().setMachineId(9999);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new IdGeneratorService(props));
    }
}
