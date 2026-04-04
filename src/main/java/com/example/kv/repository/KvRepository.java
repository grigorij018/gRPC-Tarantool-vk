package com.example.kv.repository;

import com.example.kv.model.KvTuple;

import java.util.Optional;
import java.util.function.Consumer;

public interface KvRepository extends AutoCloseable {

    void put(String key, byte[] value);

    Optional<byte[]> get(String key);

    Optional<KvTuple> delete(String key);

    long count();

    void range(String keySinceInclusive, String keyToExclusive, Consumer<KvTuple> consumer);

    @Override
    void close();
}
