package ubbcluj.saramunteanu.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.model.Employee;
import ubbcluj.saramunteanu.model.Page;

import java.util.List;

public class EmployeeDao {
    private final SessionFactory sessionFactory = HibernateUtil.getSessionFactory();

    public Page<Employee> getEmployeesPageOffset(int pageNumber, int pageSize) {
        try (Session session = sessionFactory.openSession()) {
            int offset = pageNumber * pageSize;
            List<Employee> employees = session
                    .createQuery("SELECT e FROM Employee e ORDER BY e.id", Employee.class)
                    .setFirstResult(offset)
                    .setMaxResults(pageSize)
                    .getResultList();
            Long total = session
                    .createQuery("SELECT COUNT(e) FROM Employee e", Long.class)
                    .getSingleResult();
            return new Page<>(employees, pageNumber, pageSize, total);
        }
    }

    public Page<Employee> getEmployeesAfterKeyset(Long lastId, int pageSize) {
        try (Session session = sessionFactory.openSession()) {
            long cursor = lastId == null ? 0L : lastId;
            List<Employee> employees = session
                    .createQuery("SELECT e FROM Employee e WHERE e.id > :lastId ORDER BY e.id", Employee.class)
                    .setParameter("lastId", cursor)
                    .setMaxResults(pageSize)
                    .getResultList();
            Long nextLast = employees.isEmpty() ? cursor : employees.get(employees.size() - 1).getId();
            return new Page<>(employees, -1, pageSize, -1, nextLast);
        }
    }

    public long countAll() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("SELECT COUNT(e) FROM Employee e", Long.class).getSingleResult();
        }
    }

    public List<Employee> findByDepartmentId(Long deptId) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT e FROM Employee e WHERE e.department.id = :deptId",
                            Employee.class)
                    .setParameter("deptId", deptId)
                    .getResultList();
        }
    }

    public int bulkUpdateSalaryByDepartmentIndividual(Long deptId) {
        List<Employee> employees = findByDepartmentId(deptId);
        executeInTransaction(session -> {
            for (Employee emp : employees) {
                emp.setSalary(emp.getSalary().multiply(java.math.BigDecimal.valueOf(1.1)));
                session.merge(emp);
            }
        });
        return employees.size();
    }

    public int bulkUpdateSalaryByDepartmentQuery(Long deptId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();
            int updated = session.createMutationQuery(
                            "UPDATE Employee e SET e.salary = e.salary * 1.1 WHERE e.department.id = :deptId")
                    .setParameter("deptId", deptId)
                    .executeUpdate();
            tx.commit();
            return updated;
        }
    }

    public int bulkUpdateSalaryByDepartmentBatch(Long deptId, int batchSize) {
        List<Employee> employees = findByDepartmentId(deptId);
        executeInTransaction(session -> {
            for (int i = 0; i < employees.size(); i++) {
                Employee emp = employees.get(i);
                Employee managed = session.find(Employee.class, emp.getId());
                if (managed != null) {
                    managed.setSalary(managed.getSalary().multiply(java.math.BigDecimal.valueOf(1.1)));
                }
                if (i % batchSize == 0 && i > 0) {
                    session.flush();
                    session.clear();
                }
            }
        });
        return employees.size();
    }

    public void runPreparedStatementReuseTest(boolean reuseQuery, int iterations) {
        try (Session session = sessionFactory.openSession()) {
            if (reuseQuery) {
                var query = session.createQuery("SELECT e FROM Employee e WHERE e.id = :id", Employee.class);
                for (int i = 1; i <= iterations; i++) {
                    query.setParameter("id", (long) i);
                    query.getSingleResultOrNull();
                }
            } else {
                for (int i = 1; i <= iterations; i++) {
                    var query = session.createQuery("SELECT e FROM Employee e WHERE e.id = :id", Employee.class);
                    query.setParameter("id", (long) i);
                    query.getSingleResultOrNull();
                }
            }
        }
    }

    private void executeInTransaction(SessionWork work) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            work.run(session);
            tx.commit();
        } catch (RuntimeException ex) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        }
    }

    @FunctionalInterface
    private interface SessionWork {
        void run(Session session);
    }
}
