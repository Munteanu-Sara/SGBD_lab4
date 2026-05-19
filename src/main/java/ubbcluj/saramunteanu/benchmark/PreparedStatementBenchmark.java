package ubbcluj.saramunteanu.benchmark;

import ubbcluj.saramunteanu.dao.EmployeeDao;

public class PreparedStatementBenchmark {
    private static final int ITERATIONS = 1000;

    private final EmployeeDao employeeDao = new EmployeeDao();

    public void runAll() {
        System.out.println("=== Prepared Statement Reuse (" + ITERATIONS + " iterations) ===");
        long noReuse = measure(false);
        long reuse = measure(true);
        System.out.printf("  Fara reutilizare: %d ms%n", noReuse);
        System.out.printf("  Cu reutilizare:   %d ms%n", reuse);
        System.out.printf("  Imbunatatire:     %.1f%%%n",
                noReuse == 0 ? 0 : (1.0 - (double) reuse / noReuse) * 100);
    }

    private long measure(boolean reuse) {
        long start = System.nanoTime();
        employeeDao.runPreparedStatementReuseTest(reuse, ITERATIONS);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
