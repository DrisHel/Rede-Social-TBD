package br.edu.redeacademica.config;

/** Lê as configurações das variáveis de ambiente, com padrões para execução local. */
public final class DatabaseConfig {
    private DatabaseConfig() {}

    public static String neo4jUri() { return env("NEO4J_URI", "bolt://localhost:7687"); }
    public static String neo4jUser() { return env("NEO4J_USER", "neo4j"); }
    public static String neo4jPassword() { return env("NEO4J_PASSWORD", "senha_academica"); }
    public static String cassandraHost() { return env("CASSANDRA_HOST", "127.0.0.1"); }
    public static int cassandraPort() { return Integer.parseInt(env("CASSANDRA_PORT", "9042")); }
    public static String cassandraDatacenter() { return env("CASSANDRA_DATACENTER", "datacenter1"); }
    public static String cassandraKeyspace() { return env("CASSANDRA_KEYSPACE", "rede_social"); }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
