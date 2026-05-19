package ubbcluj.saramunteanu;

import ubbcluj.saramunteanu.benchmark.ConnectionPoolBenchmark;
import ubbcluj.saramunteanu.config.HibernateUtil;
import ubbcluj.saramunteanu.config.Lab4Properties;
import ubbcluj.saramunteanu.dao.Lab4DataSeeder;
import ubbcluj.saramunteanu.dao.SqlScriptRunner;
import ubbcluj.saramunteanu.lab4.Lab4BenchmarkRunner;
import ubbcluj.saramunteanu.ui.MainApplicationFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        if (Lab4Properties.showSql()) {
            System.out.println("[Config] SQL logging ON (hibernate.show_sql=true)");
        } else {
            System.out.println("[Config] Quiet mode. For SQL logs set hibernate.show_sql=true in database.properties");
        }

        new ConnectionPoolBenchmark().runAll();

        if (Lab4Properties.runSeeder()) {
            new Lab4DataSeeder().seedIfNeeded();
            new SqlScriptRunner().runClasspathScript("sql/lab4_indexes.sql");
        }

        if (Lab4Properties.runBenchmarks()) {
            new Lab4BenchmarkRunner().runAll();
        }

        Runtime.getRuntime().addShutdownHook(new Thread(HibernateUtil::shutdown));

        SwingUtilities.invokeLater(() -> {
            MainApplicationFrame frame = new MainApplicationFrame();
            frame.setVisible(true);
        });
    }
}
