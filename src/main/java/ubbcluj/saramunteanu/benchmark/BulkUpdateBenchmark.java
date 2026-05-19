package ubbcluj.saramunteanu.benchmark;

import ubbcluj.saramunteanu.dao.EmployeeDao;

public class BulkUpdateBenchmark {
    private static final Long TEST_DEPT_ID = 1L;
    private static final int BATCH_SIZE = 50;

    private final EmployeeDao employeeDao = new EmployeeDao();

    public void runAll() {
        System.out.println("=== Bulk Update Benchmark (dept " + TEST_DEPT_ID + ") ===");
        var r1 = measure("Individual merge", () -> employeeDao.bulkUpdateSalaryByDepartmentIndividual(TEST_DEPT_ID));
        var r2 = measure("Bulk UPDATE query", () -> employeeDao.bulkUpdateSalaryByDepartmentQuery(TEST_DEPT_ID));
        var r3 = measure("Batch merge (50)", () -> employeeDao.bulkUpdateSalaryByDepartmentBatch(TEST_DEPT_ID, BATCH_SIZE));
        System.out.printf("  Best: %s (%d ms, %d rows)%n",
                fastest(r1, r2, r3).label(), fastest(r1, r2, r3).timeMs(), fastest(r1, r2, r3).rows());
    }

    private BulkResult measure(String label, RunnableUpdate update) {
        long start = System.nanoTime();
        int rows = update.run();
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("  %s: %d ms, rows=%d%n", label, ms, rows);
        return new BulkResult(label, ms, rows);
    }

    private static BulkResult fastest(BulkResult... results) {
        BulkResult best = results[0];
        for (BulkResult r : results) {
            if (r.timeMs() < best.timeMs()) {
                best = r;
            }
        }
        return best;
    }

    public record BulkResult(String label, long timeMs, int rows) {
    }

    @FunctionalInterface
    private interface RunnableUpdate {
        int run();
    }
}
