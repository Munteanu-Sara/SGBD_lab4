package ubbcluj.saramunteanu.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.model.Department;

import java.util.List;

public class DepartmentDao {
    private final SessionFactory sessionFactory = HibernateUtil.getSessionFactory();

    /** N+1: load departments only; caller must access employees to trigger N queries. */
    public List<Department> findAllWithLazyEmployees() {
        try (Session session = sessionFactory.openSession()) {
            return session
                    .createQuery("SELECT d FROM Department d ORDER BY d.id", Department.class)
                    .getResultList();
        }
    }

    /** Fixed: single query with JOIN FETCH. */
    public List<Department> findAllWithEmployeesEager() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT DISTINCT d FROM Department d LEFT JOIN FETCH d.employees ORDER BY d.id",
                            Department.class)
                    .getResultList();
        }
    }

    public Department findById(Long id) {
        try (Session session = sessionFactory.openSession()) {
            return session.find(Department.class, id);
        }
    }

    public void update(Department department) {
        try (Session session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            session.merge(department);
            tx.commit();
        }
    }
}
