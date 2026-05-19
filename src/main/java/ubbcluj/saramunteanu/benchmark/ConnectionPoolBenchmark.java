package ubbcluj.saramunteanu.benchmark;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ConnectionPoolBenchmark {
    private final String jdbcUrl;
    private final String user;
    private final String password;

    public ConnectionPoolBenchmark() {
        Properties props = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("database.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        jdbcUrl = props.getProperty("jdbc.url", "jdbc:postgresql://localhost:5432/Spitale");
        user = props.getProperty("jdbc.user", "postgres");
        password = props.getProperty("jdbc.password", "postgres");
    }

    // Prints benchmark results for opening 100 connections with and without pooling.
    // Then runs a connection leak demo and shows average and total timings.
    public void runAll() {
        int count = 100;
        System.out.println("=== Connection Benchmark (" + count + " connections) ===");
        long withoutPoolingMs = runWithoutPooling(count);
        long withPoolingMs = runWithPooling(count);
        runLeakDemo();
        printResult("Without pooling", withoutPoolingMs, count);
        printResult("With HikariCP pooling", withPoolingMs, count);
    }

    private long runWithoutPooling(int count) {
        long start = System.nanoTime();
        for (int i = 0; i < count; i++) {
            try (Connection ignored = DriverManager.getConnection(jdbcUrl, user, password)) {
            } catch (SQLException e) {
                throw new RuntimeException("Benchmark without pooling failed", e);
            }
        }
        return toMs(start);
    }

    private long runWithPooling(int count) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        try (HikariDataSource ds = new HikariDataSource(config)) {
            long start = System.nanoTime();
            for (int i = 0; i < count; i++) {
                try (Connection ignored = ds.getConnection()) {
                } catch (SQLException e) {
                    throw new RuntimeException("Benchmark with pooling failed", e);
                }
            }
            return toMs(start);
        }
    }
    // Opens 2 connections without closing them, then tries to open a third one.
    // With a pool size of 2, this simulates exhaustion; finally closes leaked connections.
    private void runLeakDemo() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(2);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(1000);
        try (HikariDataSource ds = new HikariDataSource(config)) {
            List<Connection> leaked = new ArrayList<>();
            try {
                leaked.add(ds.getConnection());
                leaked.add(ds.getConnection());
                ds.getConnection();
            } catch (SQLException ex) {
                System.out.println("Leak demo: pool exhausted when connections are not closed.");
                System.out.println("Message: " + ex.getMessage());
            } finally {
                for (Connection c : leaked) {
                    try {
                        c.close();
                    } catch (SQLException ignored) {
                    }
                }
            }
            System.out.println("Leak demo fixed: closed leaked connections.");
        }
    }

    private static long toMs(long startNano) {
        return (System.nanoTime() - startNano) / 1_000_000;
    }

    private static void printResult(String label, long totalMs, int count) {
        double avg = (double) totalMs / count;
        System.out.printf("%s -> total: %d ms, avg: %.2f ms/connection%n", label, totalMs, avg);
    }
}
