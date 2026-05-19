package ubbcluj.saramunteanu.performance;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;

public final class QueryStats {
    private QueryStats() {
    }

    public static void reset(SessionFactory sessionFactory) {
        Statistics stats = sessionFactory.getStatistics();
        stats.clear();
        stats.setStatisticsEnabled(true);
    }

    public static long queryCount(SessionFactory sessionFactory) {
        return sessionFactory.getStatistics().getQueryExecutionCount();
    }

    public static long entityLoadCount(SessionFactory sessionFactory) {
        return sessionFactory.getStatistics().getEntityLoadCount();
    }
}
