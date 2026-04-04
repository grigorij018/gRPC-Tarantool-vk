package com.example.kv;

import com.example.kv.config.AppConfig;
import com.example.kv.repository.KvRepository;
import com.example.kv.repository.TarantoolKvRepository;
import com.example.kv.service.KeyValueGrpcService;
import io.grpc.Grpc;
import io.grpc.InsecureServerCredentials;
import io.grpc.Server;
import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.client.factory.TarantoolFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.concurrent.TimeUnit;

public final class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromEnvironment();

        TarantoolBoxClient client = TarantoolFactory.box()
                .withHost(config.tarantoolHost())
                .withPort(config.tarantoolPort())
                .withUser(config.tarantoolUser())
                .withPassword(config.tarantoolPassword())
                .withFetchSchema(true)
                .build();

        KvRepository repository = new TarantoolKvRepository(
                client,
                config.tarantoolSpace(),
                config.rangeBatchSize()
        );

        Server server = Grpc.newServerBuilderForPort(config.grpcPort(), InsecureServerCredentials.create())
                .addService(new KeyValueGrpcService(repository))
                .build()
                .start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
            try {
                server.awaitTermination(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {}
            repository.close();
        }));

        LOG.info(
                "Server started. grpcPort={}, tarantool={}:{} space={} batchSize={}",
                config.grpcPort(),
                config.tarantoolHost(),
                config.tarantoolPort(),
                config.tarantoolSpace(),
                config.rangeBatchSize()
        );

        server.awaitTermination();
    }
}
