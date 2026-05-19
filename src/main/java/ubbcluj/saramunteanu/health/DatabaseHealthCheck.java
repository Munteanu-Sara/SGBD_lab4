package ubbcluj.saramunteanu.health;

import ubbcluj.saramunteanu.config.HibernateUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class DatabaseHealthCheck {
    public Map<String, Object> check() {
        Map<String, Object> result = new LinkedHashMap<>();
        long start = System.nanoTime();
        try (Connection conn = HibernateUtil.getDataSource().getConnection()) {
            boolean valid = conn.isValid(3);
            try (var ps = conn.prepareStatement("SELECT 1");
                 var rs = ps.executeQuery()) {
                boolean hasRow = rs.next() && rs.getInt(1) == 1;
                result.put("status", valid && hasRow ? "UP" : "DOWN");
            }
            result.put("database", conn.getCatalog());
            result.put("responseTimeMs", (System.nanoTime() - start) / 1_000_000);
        } catch (SQLException e) {
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
            result.put("responseTimeMs", (System.nanoTime() - start) / 1_000_000);
        }
        return result;
    }

    public boolean isHealthy() {
        return "UP".equals(check().get("status"));
    }
}
