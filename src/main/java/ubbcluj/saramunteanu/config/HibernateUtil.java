package ubbcluj.saramunteanu.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;
import ubbcluj.saramunteanu.model.Department;
import ubbcluj.saramunteanu.model.Employee;
import ubbcluj.saramunteanu.model.SectieSpital;
import ubbcluj.saramunteanu.model.Spital;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class HibernateUtil {
    private static SessionFactory sessionFactory;
    private static HikariDataSource dataSource;

    private HibernateUtil() {
    }

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            Properties db = loadDbProperties();
            dataSource = createDataSource(db);

            Configuration cfg = new Configuration();
            cfg.configure("hibernate.cfg.xml");
            cfg.addAnnotatedClass(Spital.class);
            cfg.addAnnotatedClass(SectieSpital.class);
            cfg.addAnnotatedClass(Department.class);
            cfg.addAnnotatedClass(Employee.class);
            cfg.getProperties().put(Environment.DATASOURCE, dataSource);
            cfg.setProperty(Environment.SHOW_SQL, String.valueOf(Lab4Properties.showSql()));
            cfg.setProperty(Environment.FORMAT_SQL, String.valueOf(Lab4Properties.formatSql()));
            cfg.setProperty(Environment.USE_SQL_COMMENTS, String.valueOf(Lab4Properties.showSql()));
            // Keep statistics for benchmarks, but do not log "Session Metrics" blocks
            cfg.setProperty("hibernate.session.events.log.LOG_SESSION_METRICS", "false");

            sessionFactory = cfg.buildSessionFactory();
        }
        return sessionFactory;
    }

    public static HikariDataSource getDataSource() {
        getSessionFactory();
        return dataSource;
    }

    public static synchronized void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static Properties loadDbProperties() {
        Properties props = new Properties();
        try (InputStream in = HibernateUtil.class.getClassLoader().getResourceAsStream("database.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        return props;
    }

    private static HikariDataSource createDataSource(Properties props) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("jdbc.url", "jdbc:postgresql://localhost:5432/Spitale"));
        config.setUsername(props.getProperty("jdbc.user", "postgres"));
        config.setPassword(props.getProperty("jdbc.password", "postgres"));
        config.setMaximumPoolSize(Integer.parseInt(props.getProperty("pool.maxSize", "10")));
        config.setMinimumIdle(Integer.parseInt(props.getProperty("pool.minIdle", "5")));
        config.setConnectionTimeout(Long.parseLong(props.getProperty("pool.connectionTimeoutMs", "30000")));
        config.setIdleTimeout(Long.parseLong(props.getProperty("pool.idleTimeoutMs", "600000")));
        config.setMaxLifetime(Long.parseLong(props.getProperty("pool.maxLifetimeMs", "1800000")));
        config.setConnectionTestQuery(props.getProperty("pool.connectionTestQuery", "SELECT 1"));
        config.setPoolName("SpitalePool");
        return new HikariDataSource(config);
    }
}
