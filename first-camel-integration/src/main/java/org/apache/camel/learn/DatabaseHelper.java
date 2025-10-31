package org.apache.camel.learn;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

public class DatabaseHelper {

    private final String jdbcUrl;

    public DatabaseHelper() {
        // Use a file-based H2 database inside target so it's persistent across runs
        this.jdbcUrl = "jdbc:h2:./target/data/lecturas;AUTO_SERVER=TRUE";
        try {
            // ensure driver is loaded
            Class.forName("org.h2.Driver");
            initDb();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void initDb() throws SQLException {
        try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", "")) {
            try (Statement st = c.createStatement()) {
                // create table with an auto-increment id column to allow ordering by insertion
                st.execute("CREATE TABLE IF NOT EXISTS lecturas (id BIGINT AUTO_INCREMENT PRIMARY KEY, id_sensor VARCHAR(10), fecha VARCHAR(64), humedad DOUBLE, temperatura DOUBLE)");
                // If an older table existed without the id column, try to add it (safe-guard)
                try {
                    // check if id column exists
                    var rs = c.getMetaData().getColumns(null, null, "LECTURAS", "ID");
                    if (!rs.next()) {
                        st.execute("ALTER TABLE lecturas ADD COLUMN id BIGINT AUTO_INCREMENT PRIMARY KEY");
                    }
                    rs.close();
                } catch (SQLException ignore) {
                    // ignore - best effort to add id column for ordering
                }
            }
        }
    }

    public void insertReading(String id, String fecha, double humedad, double temperatura) {
        String sql = "INSERT INTO lecturas (id_sensor, fecha, humedad, temperatura) VALUES (?, ?, ?, ?);";
        try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", "")) {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, fecha);
                ps.setDouble(3, humedad);
                ps.setDouble(4, temperatura);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Map<String,Object> getLatestById(String id) {
    // order by auto-increment id to get the latest inserted row
    String sql = "SELECT id_sensor, fecha, humedad, temperatura FROM lecturas WHERE id_sensor = ? ORDER BY id DESC LIMIT 1";
        try (Connection c = DriverManager.getConnection(jdbcUrl, "sa", "")) {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Map<String,Object> m = new HashMap<>();
                        m.put("id_sensor", rs.getString("id_sensor"));
                        m.put("fecha", rs.getString("fecha"));
                        m.put("humedad", rs.getDouble("humedad"));
                        m.put("temperatura", rs.getDouble("temperatura"));
                        return m;
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return null;
    }

}
