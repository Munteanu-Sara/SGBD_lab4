package ubbcluj.saramunteanu.benchmark;

import org.hibernate.Session;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.config.Lab4Properties;
import ubbcluj.saramunteanu.dao.DepartmentDao;
import ubbcluj.saramunteanu.model.Department;
import ubbcluj.saramunteanu.performance.QueryStats;

import java.util.List;

public class NPlusOneBenchmark {
    private final DepartmentDao departmentDao = new DepartmentDao();

    /**
     * N+1 demo: 1 query for departments, then N lazy loads for employees.
     * Session must stay open while iterating (same as EntityManager in lab).
     */
    public BenchmarkResult runBad() {
        QueryStats.reset(HibernateUtil.getSessionFactory());
        long start = System.nanoTime();
        List<Department> departments;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            departments = session
                    .createQuery("SELECT d FROM Department d ORDER BY d.id", Department.class)
                    .getResultList(); // 1 query
            for (Department dept : departments) {
                int count = dept.getEmployees().size(); // N queries
                if (Lab4Properties.verbose()) {
                    System.out.println(dept.getName() + " are " + count + " angajati");
                }
            }
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        long queries = QueryStats.queryCount(HibernateUtil.getSessionFactory());
        return new BenchmarkResult("N+1 (LAZY)", ms, queries, departments.size());
    }

    public BenchmarkResult runGood() {
        QueryStats.reset(HibernateUtil.getSessionFactory());
        long start = System.nanoTime();
        List<Department> departments = departmentDao.findAllWithEmployeesEager();
        for (Department dept : departments) {
            int count = dept.getEmployees().size();
            if (Lab4Properties.verbose()) {
                System.out.println(dept.getName() + " are " + count + " angajati");
            }
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        long queries = QueryStats.queryCount(HibernateUtil.getSessionFactory());
        return new BenchmarkResult("JOIN FETCH (EAGER)", ms, queries, departments.size());
    }

    public record BenchmarkResult(String label, long timeMs, long queryCount, int departmentCount) {
    }
}
