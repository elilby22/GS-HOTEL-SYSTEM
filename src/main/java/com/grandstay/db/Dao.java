package com.grandstay.db;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tiny JDBC helper: always uses PreparedStatement (no string-built values). */
public final class Dao {
    private Dao() { }

    private static void bind(PreparedStatement ps, Object... p) throws SQLException {
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
    }

    public static List<Map<String, Object>> query(String sql, Object... p) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) row.put(md.getColumnLabel(i), rs.getObject(i));
                    rows.add(row);
                }
                return rows;
            }
        }
    }

    /** Rows as arrays (used for lookups: id, label). */
    public static List<Object[]> queryRows(String sql, Object... p) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                int n = rs.getMetaData().getColumnCount();
                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] r = new Object[n];
                    for (int i = 0; i < n; i++) r[i] = rs.getObject(i + 1);
                    rows.add(r);
                }
                return rows;
            }
        }
    }

    public static Object scalar(String sql, Object... p) throws SQLException {
        List<Object[]> rows = queryRows(sql, p);
        return rows.isEmpty() ? null : rows.get(0)[0];
    }

    public static long count(String sql, Object... p) throws SQLException {
        Object o = scalar(sql, p);
        return o == null ? 0 : ((Number) o).longValue();
    }

    public static int update(String sql, Object... p) throws SQLException {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        }
    }
}
