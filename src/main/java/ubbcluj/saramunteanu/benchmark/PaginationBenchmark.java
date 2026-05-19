package ubbcluj.saramunteanu.benchmark;

import ubbcluj.saramunteanu.dao.EmployeeDao;
import ubbcluj.saramunteanu.dao.SqlScriptRunner;
import ubbcluj.saramunteanu.model.Page;

public class PaginationBenchmark {
    private static final int PAGE_SIZE = 100;
    private static final int TOTAL_PAGES = 100;

    private final EmployeeDao employeeDao = new EmployeeDao();
    private final SqlScriptRunner scriptRunner = new SqlScriptRunner();

    public void runAll() {
        System.out.println("=== Pagination Benchmark (page size " + PAGE_SIZE + ") ===");
        measureOffset("Prima pagina", 0);
        measureOffset("Pagina din mijloc (50/100)", 49);
        measureOffset("Ultima pagina", TOTAL_PAGES - 1);

        measureKeyset("Keyset prima pagina", null);
        Long lastId = findIdAtOffset(49 * PAGE_SIZE);
        measureKeyset("Keyset pagina ~50", lastId);
        lastId = findIdAtOffset((TOTAL_PAGES - 1) * PAGE_SIZE);
        measureKeyset("Keyset ultima pagina", lastId);

        System.out.println("--- EXPLAIN OFFSET page 50 ---");
        System.out.println(scriptRunner.explainAnalyze(
                "SELECT * FROM employees ORDER BY id LIMIT 100 OFFSET 4900"));
        System.out.println("--- EXPLAIN KEYSET ---");
        long cursor = findIdAtOffset(4900);
        System.out.println(scriptRunner.explainAnalyze(
                "SELECT * FROM employees WHERE id > " + cursor + " ORDER BY id LIMIT 100"));
    }

    private void measureOffset(String label, int page) {
        long start = System.nanoTime();
        Page<?> result = employeeDao.getEmployeesPageOffset(page, PAGE_SIZE);
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("  OFFSET %s: %d ms, rows=%d, total=%d%n",
                label, ms, result.content().size(), result.totalElements());
    }

    private void measureKeyset(String label, Long lastId) {
        long start = System.nanoTime();
        Page<?> result = employeeDao.getEmployeesAfterKeyset(lastId, PAGE_SIZE);
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("  KEYSET %s: %d ms, rows=%d, lastId=%s%n",
                label, ms, result.content().size(), result.lastId());
    }

    private Long findIdAtOffset(int offset) {
        try (var conn = ubbcluj.saramunteanu.config.HibernateUtil.getDataSource().getConnection();
             var ps = conn.prepareStatement(
                     "SELECT id FROM employees ORDER BY id OFFSET ? LIMIT 1")) {
            ps.setInt(1, Math.max(0, offset));
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
