package ubbcluj.saramunteanu.benchmark;

import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.dao.SqlScriptRunner;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

public class IndexBenchmark {
    private static final int ITERATIONS = 100;

    private final SqlScriptRunner scriptRunner = new SqlScriptRunner();

    private static final String Q_EMAIL =
            "SELECT * FROM employees WHERE email = 'test@example.com'";
    private static final String Q_DEPT =
            "SELECT * FROM employees WHERE department_id = 5";
    private static final String Q_SALARY =
            "SELECT * FROM employees WHERE salary BETWEEN 50000 AND 80000";
    private static final String Q_MULTI =
            "SELECT * FROM employees WHERE department_id = 5 AND salary > 60000";

    public Map<String, IndexQueryResult> runWithoutIndexes() {
        scriptRunner.runClasspathScript("sql/lab4_drop_indexes.sql");
        return runAll("FARA index");
    }

    public Map<String, IndexQueryResult> runWithIndexes() {
        scriptRunner.runClasspathScript("sql/lab4_indexes.sql");
        return runAll("CU index");
    }

    private Map<String, IndexQueryResult> runAll(String phase) {
        System.out.println("=== Index Benchmark: " + phase + " ===");
        Map<String, IndexQueryResult> results = new LinkedHashMap<>();
        results.put("email", measure("Cautare email", Q_EMAIL));
        results.put("department", measure("Cautare departament", Q_DEPT));
        results.put("salary", measure("Interval salariu", Q_SALARY));
        results.put("multi", measure("Multi-coloana", Q_MULTI));
        if (phase.startsWith("CU")) {
            System.out.println("--- EXPLAIN ANALYZE (cu index) ---");
            System.out.println(scriptRunner.explainAnalyze(Q_EMAIL));
        }
        return results;
    }

    private IndexQueryResult measure(String label, String sql) {
        long totalNs = 0;
        for (int i = 0; i < ITERATIONS; i++) {
            long start = System.nanoTime();
            executeQuery(sql);
            totalNs += System.nanoTime() - start;
        }
        double avgMs = totalNs / 1_000_000.0 / ITERATIONS;
        System.out.printf("  %s: avg %.3f ms (%d runs)%n", label, avgMs, ITERATIONS);
        return new IndexQueryResult(label, avgMs, ITERATIONS);
    }

    private void executeQuery(String sql) {
        try (Connection conn = HibernateUtil.getDataSource().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet ignored = ps.executeQuery()) {
            while (ignored.next()) {
                // consume
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public record IndexQueryResult(String label, double avgMs, int iterations) {
    }
}
