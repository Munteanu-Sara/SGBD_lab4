package ubbcluj.saramunteanu.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.model.SectieSpital;
import ubbcluj.saramunteanu.model.Spital;

import java.util.List;

public class DatabaseManager {
    private final SessionFactory sessionFactory = HibernateUtil.getSessionFactory();

    public List<Spital> getAllSpitale() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("from Spital s order by s.numeSpital", Spital.class).getResultList();
        }
    }

    //eager loading
    public List<Spital> getAllSpitaleWithSectiiEager() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                    "select distinct s from Spital s left join fetch s.sectii order by s.numeSpital",
                    Spital.class
            ).getResultList();
        }
    }

    public List<SectieSpital> getSectiiBySpital(int codSpital) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "from SectieSpital sec where sec.spital.codSpital = :id order by sec.numeSectie",
                            SectieSpital.class)
                    .setParameter("id", codSpital)
                    .getResultList();
        }
    }

    public void insertSpital(String numeSpital, String adresa) {
        executeInTransaction(session -> session.persist(new Spital(numeSpital, adresa)));
    }

    public void updateSpital(int codSpital, String numeSpital, String adresa) {
        executeInTransaction(session -> {
            Spital s = session.find(Spital.class, codSpital);
            if (s == null) {
                throw new IllegalArgumentException("Hospital not found.");
            }
            s.setNumeSpital(numeSpital);
            s.setAdresa(adresa);
        });
    }

    public void deleteSpital(int codSpital) {
        executeInTransaction(session -> {
            Spital s = session.find(Spital.class, codSpital);
            if (s != null) {
                session.remove(s);
            }
        });
    }

    public void insertSectie(String numeSectie, int codSpital) {
        executeInTransaction(session -> {
            Spital parent = session.find(Spital.class, codSpital);
            if (parent == null) {
                throw new IllegalArgumentException("Hospital not found.");
            }
            session.persist(new SectieSpital(numeSectie, parent));
        });
    }

    public void updateSectie(int codSectie, String numeSectie) {
        executeInTransaction(session -> {
            SectieSpital sec = session.find(SectieSpital.class, codSectie);
            if (sec == null) {
                throw new IllegalArgumentException("Department not found.");
            }
            sec.setNumeSectie(numeSectie);
        });
    }

    public void deleteSectie(int codSectie) {
        executeInTransaction(session -> {
            SectieSpital sec = session.find(SectieSpital.class, codSectie);
            if (sec != null) {
                session.remove(sec);
            }
        });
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
