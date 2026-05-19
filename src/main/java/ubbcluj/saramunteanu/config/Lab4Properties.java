package ubbcluj.saramunteanu.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class Lab4Properties {
    private static final Properties PROPS = load();

    private Lab4Properties() {
    }

    public static boolean runBenchmarks() {
        return getBoolean("lab4.run.benchmarks", true);
    }

    public static boolean runSeeder() {
        return getBoolean("lab4.run.seeder", true);
    }

    /** Print every department line in N+1 demo. */
    public static boolean verbose() {
        return getBoolean("lab4.verbose", false);
    }

    public static boolean showSql() {
        return getBoolean("hibernate.show_sql", false);
    }

    public static boolean formatSql() {
        return getBoolean("hibernate.format_sql", false);
    }

    private static boolean getBoolean(String key, boolean defaultValue) {
        String sys = System.getProperty(key);
        if (sys != null) {
            return Boolean.parseBoolean(sys);
        }
        return Boolean.parseBoolean(PROPS.getProperty(key, String.valueOf(defaultValue)));
    }

    private static Properties load() {
        Properties props = new Properties();
        try (InputStream in = Lab4Properties.class.getClassLoader().getResourceAsStream("database.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        return props;
    }
}
