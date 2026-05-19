package ubbcluj.saramunteanu.dao;

import ubbcluj.saramunteanu.config.HibernateUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class SqlScriptRunner {
    public void runClasspathScript(String resourcePath) {
        try (Connection conn = HibernateUtil.getDataSource().getConnection();
             Statement st = conn.createStatement()) {
            String sql = readResource(resourcePath);
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    st.execute(trimmed);
                }
            }
        } catch (SQLException | IOException e) {
            throw new RuntimeException("Failed to run SQL script: " + resourcePath, e);
        }
    }

    public String explainAnalyze(String query) {
        try (Connection conn = HibernateUtil.getDataSource().getConnection();
             var ps = conn.prepareStatement("EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT) " + query);
             var rs = ps.executeQuery()) {
            StringBuilder sb = new StringBuilder();
            while (rs.next()) {
                sb.append(rs.getString(1)).append(System.lineSeparator());
            }
            return sb.toString();
        } catch (SQLException e) {
            throw new RuntimeException("EXPLAIN ANALYZE failed", e);
        }
    }

    private static String readResource(String resourcePath) throws IOException {
        try (InputStream in = SqlScriptRunner.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        }
    }
}
