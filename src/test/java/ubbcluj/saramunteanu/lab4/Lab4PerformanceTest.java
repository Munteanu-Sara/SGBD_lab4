package ubbcluj.saramunteanu.lab4;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ubbcluj.saramunteanu.benchmark.NPlusOneBenchmark;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.dao.EmployeeDao;
import ubbcluj.saramunteanu.dao.Lab4DataSeeder;
import ubbcluj.saramunteanu.health.DatabaseHealthCheck;
import ubbcluj.saramunteanu.model.Page;

import static org.junit.jupiter.api.Assertions.*;

class Lab4PerformanceTest {

    @BeforeAll
    static void assumeDatabaseUp() {
        try {
            Assumptions.assumeTrue(new DatabaseHealthCheck().isHealthy());
            new Lab4DataSeeder().seedIfNeeded();
        } catch (Exception e) {
            Assumptions.assumeTrue(false, "Database not available: " + e.getMessage());
        }
    }

    @Test
    void nPlusOne_fixedUsesFewerQueriesThanBad() {
        NPlusOneBenchmark benchmark = new NPlusOneBenchmark();
        var bad = benchmark.runBad();
        var good = benchmark.runGood();
        assertTrue(bad.queryCount() > good.queryCount(),
                "JOIN FETCH should execute fewer queries than N+1");
        assertTrue(bad.departmentCount() >= Lab4DataSeeder.MIN_DEPARTMENTS);
    }

    @Test
    void offsetPaginationReturnsRequestedSize() {
        EmployeeDao dao = new EmployeeDao();
        Page<?> page = dao.getEmployeesPageOffset(0, 10);
        assertEquals(10, page.content().size());
        assertTrue(page.totalElements() >= Lab4DataSeeder.MIN_EMPLOYEES);
    }

    @Test
    void keysetPaginationReturnsResults() {
        EmployeeDao dao = new EmployeeDao();
        Page<?> page = dao.getEmployeesAfterKeyset(null, 25);
        assertFalse(page.content().isEmpty());
        assertNotNull(page.lastId());
    }

    @Test
    void healthCheckReturnsUp() {
        assertEquals("UP", new DatabaseHealthCheck().check().get("status"));
    }

    @Test
    void bulkUpdateQueryUpdatesRows() {
        EmployeeDao dao = new EmployeeDao();
        int updated = dao.bulkUpdateSalaryByDepartmentQuery(1L);
        assertTrue(updated > 0);
    }
}
