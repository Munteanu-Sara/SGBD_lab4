package ubbcluj.saramunteanu.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.model.Department;
import ubbcluj.saramunteanu.model.Employee;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Lab4DataSeeder {
    public static final int MIN_DEPARTMENTS = 12;
    public static final int MIN_EMPLOYEES = 10_000;

    private final SessionFactory sessionFactory = HibernateUtil.getSessionFactory();

    public void seedIfNeeded() {
        try (Session session = sessionFactory.openSession()) {
            long deptCount = session.createQuery("select count(d) from Department d", Long.class).getSingleResult();
            long empCount = session.createQuery("select count(e) from Employee e", Long.class).getSingleResult();
            if (deptCount >= MIN_DEPARTMENTS && empCount >= MIN_EMPLOYEES) {
                System.out.println("[Lab4] Data already seeded: " + deptCount + " departments, " + empCount + " employees.");
                return;
            }
        }
        System.out.println("[Lab4] Seeding departments and employees (this may take a minute)...");
        seedDepartments();
        seedEmployees();
    }

    private void seedDepartments() {
        List<String> names = List.of(
                "IT", "HR", "Finance", "Marketing", "Sales", "Legal",
                "Operations", "R&D", "Support", "Logistics", "QA", "Admin", "Security", "Procurement", "Training"
        );
        executeInTransaction(session -> {
            for (String name : names) {
                session.persist(new Department(name));
            }
        });
    }

    private void seedEmployees() {
        List<Department> departments;
        try (Session session = sessionFactory.openSession()) {
            departments = session.createQuery("from Department d order by d.id", Department.class).getResultList();
        }
        if (departments.isEmpty()) {
            throw new IllegalStateException("No departments found for employee seeding.");
        }

        int batchSize = 100;
        List<Employee> batch = new ArrayList<>(batchSize);
        executeInTransaction(session -> {
            for (int i = 0; i < MIN_EMPLOYEES; i++) {
                Department dept = departments.get(i % departments.size());
                String email = "emp" + i + "@example.com";
                if (i == 0) {
                    email = "test@example.com";
                }
                BigDecimal salary = BigDecimal.valueOf(40_000 + (i % 50) * 1_000L);
                batch.add(new Employee("Employee " + i, email, salary, dept));
                if (batch.size() == batchSize) {
                    flushBatch(session, batch);
                }
            }
            if (!batch.isEmpty()) {
                flushBatch(session, batch);
            }
        });
        System.out.println("[Lab4] Seeding complete.");
    }

    private static void flushBatch(Session session, List<Employee> batch) {
        for (Employee e : batch) {
            session.persist(e);
        }
        session.flush();
        session.clear();
        batch.clear();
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
