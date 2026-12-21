package Backend;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small JDBC helper used by the newer DAOs and servlets.
 * It uses the same DataBaseConnection class as the original DAOs,
 * always works with PreparedStatement, and returns plain rows
 * (column names converted to camelCase) that Gson can serialize.
 */
public final class DbUtil {

    private DbUtil() { }

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    private static Connection open() throws SQLException {
        Connection con = DataBaseConnection.getConnection();
        if (con == null) {
            throw new SQLException("Database connection failed.");
        }
        return con;
    }

    // ---------- transaction ----------
    public static <T> T tx(Work<T> work) throws SQLException {
        try (Connection con = open()) {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    con.rollback();
                } catch (SQLException ignored) {
                    // original exception is more useful
                }
                throw e;
            }
        }
    }

    // ---------- queries ----------
    public static List<Map<String, Object>> query(String sql, Object... params)
            throws SQLException {
        try (Connection con = open()) {
            return query(con, sql, params);
        }
    }

    public static List<Map<String, Object>> query(Connection con, String sql,
                                                  Object... params)
            throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                String[] names = new String[n];
                for (int i = 0; i < n; i++) {
                    names[i] = camel(md.getColumnLabel(i + 1));
                }
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < n; i++) {
                        row.put(names[i], convert(rs.getObject(i + 1)));
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public static Map<String, Object> one(String sql, Object... params)
            throws SQLException {
        List<Map<String, Object>> rows = query(sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static Map<String, Object> one(Connection con, String sql,
                                          Object... params)
            throws SQLException {
        List<Map<String, Object>> rows = query(con, sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** First column of first row as a number (0 when there is no row). */
    public static long count(String sql, Object... params) throws SQLException {
        try (Connection con = open()) {
            return count(con, sql, params);
        }
    }

    public static long count(Connection con, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    // ---------- updates ----------
    public static int update(String sql, Object... params) throws SQLException {
        try (Connection con = open()) {
            return update(con, sql, params);
        }
    }

    public static int update(Connection con, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    // ---------- internals ----------
    private static void bind(PreparedStatement ps, Object[] params)
            throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p == null) {
                ps.setNull(i + 1, Types.VARCHAR);
            } else if (p instanceof LocalDate d) {
                ps.setDate(i + 1, java.sql.Date.valueOf(d));
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    static String camel(String column) {
        String[] parts = column.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0)))
                  .append(parts[i].substring(1));
            }
        }
        return sb.toString();
    }

    private static Object convert(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime().toLocalDate().toString();
        }
        if (o instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        if (o instanceof LocalDateTime t) {
            return t.toLocalDate().toString();
        }
        if (o instanceof LocalDate d) {
            return d.toString();
        }
        if (o instanceof BigDecimal b) {
            if (b.scale() <= 0) {
                return b.longValue();
            }
            return b.doubleValue();
        }
        return o;
    }
}
