package inboxia.entities;

import java.sql.*;
import java.util.*;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class UserEntityDataRepository {

    @Inject
    AgroalDataSource dataSource;

    public List<String> listTables() {
        List<String> tables = new ArrayList<>();

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    if (!name.startsWith("user_entities") && !name.startsWith("hibernate"))
                        tables.add(name);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list tables", e);
        }

        return tables;
    }

    public PaginatedResult getTableData(String tableName, int page, int size) {
        if (!tableName.matches("^[a-zA-Z0-9_]+$")) {
            throw new IllegalArgumentException("Invalid table name: " + tableName);
        }

        List<Map<String, Object>> data = new ArrayList<>();
        long total = 0;
        int offset = (page - 1) * size;

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            // ✅ Count total rows
            try (ResultSet countRs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
                if (countRs.next()) total = countRs.getLong(1);
            }

            // ✅ Paginated query
            String sql = "SELECT * FROM " + tableName + " LIMIT " + size + " OFFSET " + offset;
            try (ResultSet rs = stmt.executeQuery(sql)) {
                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= cols; i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    data.add(row);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to query table: " + tableName, e);
        }

        return new PaginatedResult(data, total, page, size);
    }

    public record PaginatedResult(List<Map<String, Object>> data, long total, int page, int size) {}
}
