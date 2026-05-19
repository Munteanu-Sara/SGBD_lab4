package ubbcluj.saramunteanu.service;

import org.ehcache.Cache;
import org.ehcache.CacheManager;
import org.ehcache.config.builders.CacheConfigurationBuilder;
import org.ehcache.config.builders.CacheManagerBuilder;
import org.ehcache.config.builders.ExpiryPolicyBuilder;
import org.ehcache.config.builders.ResourcePoolsBuilder;
import ubbcluj.saramunteanu.dao.DepartmentDao;
import ubbcluj.saramunteanu.model.Department;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cache layer for read-mostly departments (Lab 4 – Sarcina 4).
 * Simulates @Cacheable / @CacheEvict from the lab without Spring.
 */
public class DepartmentCacheService {
    private static final String CACHE_NAME = "departments";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final DepartmentDao departmentDao = new DepartmentDao();
    private final CacheManager cacheManager;
    private final Cache<Long, Department> cache;

    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    public DepartmentCacheService() {
        cacheManager = CacheManagerBuilder.newCacheManagerBuilder().build(true);
        cache = cacheManager.createCache(CACHE_NAME,
                CacheConfigurationBuilder.newCacheConfigurationBuilder(
                                Long.class, Department.class,
                                ResourcePoolsBuilder.heap(200))
                        .withExpiry(ExpiryPolicyBuilder.timeToLiveExpiration(TTL))
                        .build());
    }

    /** Cache miss on first call; cache hit on subsequent calls. */
    public Department getDepartmentById(Long id) {
        Department cached = cache.get(id);
        if (cached != null) {
            hits.incrementAndGet();
            return cached;
        }
        misses.incrementAndGet();
        Department fromDb = departmentDao.findById(id);
        if (fromDb != null) {
            cache.put(id, fromDb);
        }
        return fromDb;
    }

    /** Update DB and evict cache entry. */
    public void updateDepartment(Department department) {
        departmentDao.update(department);
        cache.remove(department.getId());
        evictions.incrementAndGet();
    }

    public void clearCache() {
        cache.clear();
    }

    public CacheStatistics cacheStatistics() {
        long h = hits.get();
        long m = misses.get();
        long total = h + m;
        double hitRate = total == 0 ? 0.0 : (double) h / total * 100.0;
        return new CacheStatistics(h, m, evictions.get(), hitRate);
    }

    public void shutdown() {
        cacheManager.close();
    }

    public record CacheStatistics(long hits, long misses, long evictions, double hitRatePercent) {
    }
}
