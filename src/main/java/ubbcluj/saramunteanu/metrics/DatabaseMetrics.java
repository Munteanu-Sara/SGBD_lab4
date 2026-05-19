package ubbcluj.saramunteanu.metrics;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import ubbcluj.saramunteanu.config.HibernateUtil;

import java.util.LinkedHashMap;
import java.util.Map;

public class DatabaseMetrics {
    private final SessionFactory sessionFactory = HibernateUtil.getSessionFactory();

    public Map<String, Object> snapshot() {
        Statistics stats = sessionFactory.getStatistics();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("queryExecutionCount", stats.getQueryExecutionCount());
        m.put("entityLoadCount", stats.getEntityLoadCount());
        m.put("sessionOpenCount", stats.getSessionOpenCount());
        m.put("transactionCount", stats.getTransactionCount());
        m.put("secondLevelCacheHitCount", stats.getSecondLevelCacheHitCount());
        m.put("secondLevelCacheMissCount", stats.getSecondLevelCacheMissCount());
        m.put("queryCacheHitCount", stats.getQueryCacheHitCount());
        m.put("queryCacheMissCount", stats.getQueryCacheMissCount());
        return m;
    }

    public void printSnapshot() {
        System.out.println("=== Database Metrics ===");
        snapshot().forEach((k, v) -> System.out.println("  " + k + ": " + v));
    }
}
