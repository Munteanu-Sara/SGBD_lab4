package ubbcluj.saramunteanu.benchmark;

import ubbcluj.saramunteanu.model.Department;
import ubbcluj.saramunteanu.service.DepartmentCacheService;

public class CacheBenchmark {
    public void runAll() {
        System.out.println("=== Department Cache Benchmark ===");
        DepartmentCacheService cache = new DepartmentCacheService();
        Long id = 1L;

        long missStart = System.nanoTime();
        Department first = cache.getDepartmentById(id);
        long missMs = (System.nanoTime() - missStart) / 1_000_000;
        System.out.printf("  Cache MISS (first load): %d ms, dept=%s%n", missMs, first.getName());

        long hitStart = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            cache.getDepartmentById(id);
        }
        long hitMs = (System.nanoTime() - hitStart) / 1_000_000;
        System.out.printf("  Cache HIT (100 loads): total %d ms, avg %.3f ms%n", hitMs, hitMs / 100.0);

        Department updated = cache.getDepartmentById(id);
        updated.setName("IT (updated)"); // fixed name (do not append on each benchmark run)
        cache.updateDepartment(updated);
        System.out.println("  Cache EVICT on update");

        long reloadStart = System.nanoTime();
        cache.getDepartmentById(id);
        long reloadMs = (System.nanoTime() - reloadStart) / 1_000_000;
        System.out.printf("  Reload after evict: %d ms%n", reloadMs);

        var stats = cache.cacheStatistics();
        System.out.printf("  Stats: hits=%d, misses=%d, evictions=%d, hitRate=%.1f%%%n",
                stats.hits(), stats.misses(), stats.evictions(), stats.hitRatePercent());

        cache.shutdown();
    }
}
