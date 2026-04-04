package com.example.kv.repository;

import com.example.kv.model.KvTuple;
import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.client.box.TarantoolBoxSpace;
import io.tarantool.client.box.options.SelectOptions;
import io.tarantool.core.protocol.BoxIterator;
import io.tarantool.mapping.Tuple;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public final class TarantoolKvRepository implements KvRepository {

    private final TarantoolBoxClient client;
    private final TarantoolBoxSpace space;
    private final int batchSize;

    public TarantoolKvRepository(TarantoolBoxClient client, String spaceName, int batchSize) {
        this.client = Objects.requireNonNull(client, "client");
        Objects.requireNonNull(spaceName, "spaceName");
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be > 0");
        }
        client.call("kv_count", Long.class).join().get();
        this.space = client.space(spaceName);
        this.batchSize = batchSize;
    }

    @Override
    public void put(String key, byte[] value) {
        requireKey(key);
        space.replace(new KvTuple(key, value), KvTuple.class).join();
    }

    @Override
    public Optional<byte[]> get(String key) {
        requireKey(key);
        List<Tuple<KvTuple>> rows = space.select(List.of(key), KvTuple.class).join().get();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(rows.getFirst().get().value());
    }

    @Override
    public Optional<KvTuple> delete(String key) {
        requireKey(key);

        var deleted = space.delete(List.of(key), KvTuple.class).join();
        if (deleted == null) {
            return Optional.empty();
        }

        KvTuple tuple = deleted.get();
        if (tuple == null) {
            return Optional.empty();
        }

        return Optional.of(tuple);
    }

    @Override
    public long count() {
        List<Long> values = client.call("kv_count", Long.class).join().get();
        return values.isEmpty() ? 0L : values.getFirst();
    }

    @Override
    public void range(String keySinceInclusive, String keyToExclusive, Consumer<KvTuple> consumer) {
        requireKey(keySinceInclusive);
        requireKey(keyToExclusive);
        Objects.requireNonNull(consumer, "consumer");

        if (keySinceInclusive.compareTo(keyToExclusive) >= 0) {
            return;
        }

        String cursor = keySinceInclusive;
        boolean firstBatch = true;

        while (true) {
            SelectOptions options = SelectOptions.builder()
                    .withIndex("primary")
                    .withIterator(firstBatch ? BoxIterator.GE : BoxIterator.GT)
                    .withLimit(batchSize)
                    .build();

            List<Tuple<KvTuple>> batch = space.select(List.of(cursor), options, KvTuple.class).join().get();
            if (batch.isEmpty()) {
                return;
            }

            for (Tuple<KvTuple> wrapped : batch) {
                KvTuple tuple = wrapped.get();
                if (tuple.key().compareTo(keyToExclusive) >= 0) {
                    return;
                }
                consumer.accept(tuple);
                cursor = tuple.key();
            }
            firstBatch = false;
        }
    }

    @Override
    public void close() {
        try {
            client.close();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to close Tarantool client", e);
        }
    }

    private static void requireKey(String key) {
        Objects.requireNonNull(key, "key");
    }
}
