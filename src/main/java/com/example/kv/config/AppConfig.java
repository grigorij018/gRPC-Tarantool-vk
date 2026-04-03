package com.example.kv.config;

public record AppConfig(
        int grpcPort,
        String tarantoolHost,
        int tarantoolPort,
        String tarantoolUser,
        String tarantoolPassword,
        String tarantoolSpace,
        int rangeBatchSize) {

    public static AppConfig fromEnvironment() {
        return new AppConfig(
                intEnv("GRPC_PORT", 9090),
                stringEnv("TARANTOOL_HOST", "localhost"),
                intEnv("TARANTOOL_PORT", 3301),
                stringEnv("TARANTOOL_USER", "app"),
                stringEnv("TARANTOOL_PASSWORD", "app-password"),
                stringEnv("TARANTOOL_SPACE", "KV"),
                intEnv("TARANTOOL_RANGE_BATCH_SIZE", 1024)
        );
    }

    private static String stringEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static int intEnv(String key, int defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(key + " must be > 0");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(key + " must be an integer", ex);
        }
    }
}
