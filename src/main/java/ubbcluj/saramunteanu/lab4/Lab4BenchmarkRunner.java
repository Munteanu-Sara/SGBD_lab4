package ubbcluj.saramunteanu.lab4;

import ubbcluj.saramunteanu.benchmark.*;
import ubbcluj.saramunteanu.health.DatabaseHealthCheck;
import ubbcluj.saramunteanu.metrics.DatabaseMetrics;

import java.util.Map;

public class Lab4BenchmarkRunner {
    public void runAll() {
        System.out.println("\n########## LAB 4 - Performance Benchmarks ##########\n");

        DatabaseHealthCheck health = new DatabaseHealthCheck();
        System.out.println("Health check: " + health.check());

        NPlusOneBenchmark nPlusOne = new NPlusOneBenchmark();
        System.out.println("\n--- 1) N+1 Problem (BAD) ---");
        var bad = nPlusOne.runBad();
        System.out.printf("Result: %d ms, %d queries, %d departments%n",
                bad.timeMs(), bad.queryCount(), bad.departmentCount());

        System.out.println("\n--- 1) N+1 Fixed (JOIN FETCH) ---");
        var good = nPlusOne.runGood();
        System.out.printf("Result: %d ms, %d queries, %d departments%n",
                good.timeMs(), good.queryCount(), good.departmentCount());
        System.out.printf("Query reduction: %d -> %d (%.0f%% fewer)%n",
                bad.queryCount(), good.queryCount(),
                bad.queryCount() == 0 ? 0 : (1 - (double) good.queryCount() / bad.queryCount()) * 100);

        IndexBenchmark indexBenchmark = new IndexBenchmark();
        Map<String, IndexBenchmark.IndexQueryResult> without = indexBenchmark.runWithoutIndexes();
        Map<String, IndexBenchmark.IndexQueryResult> with = indexBenchmark.runWithIndexes();
        printIndexComparison(without, with);

        new PaginationBenchmark().runAll();
        new CacheBenchmark().runAll();
        new BulkUpdateBenchmark().runAll();
        new PreparedStatementBenchmark().runAll();

        new DatabaseMetrics().printSnapshot();
        System.out.println("\n########## LAB 4 Benchmarks Complete ##########\n");
    }

    private void printIndexComparison(
            Map<String, IndexBenchmark.IndexQueryResult> without,
            Map<String, IndexBenchmark.IndexQueryResult> with) {
        System.out.println("\n| Interogare | Fara Index (ms) | Cu Index (ms) | Imbunatatire |");
        System.out.println("|------------|-----------------|---------------|--------------|");
        without.forEach((key, w) -> {
            IndexBenchmark.IndexQueryResult wi = with.get(key);
            double improvement = w.avgMs() == 0 ? 0 : (1 - wi.avgMs() / w.avgMs()) * 100;
            System.out.printf("| %s | %.3f | %.3f | %.1f%% |%n",
                    w.label(), w.avgMs(), wi.avgMs(), improvement);
        });
    }
}
