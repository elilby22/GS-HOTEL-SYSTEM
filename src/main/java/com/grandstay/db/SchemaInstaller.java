package com.grandstay.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks the MySQL connection and can create the whole GrandStay database from the bundled script
 * (resources/database/grandstay.sql), so nobody needs Workbench just to get started.
 * WARNING: install() drops and re-creates the GrandStay database (sample data only).
 */
public final class SchemaInstaller {
    public enum Status { READY, NO_DATABASE, NO_SERVER }

    public record Result(Status status, String detail) { }

    private SchemaInstaller() { }

    /** Blocking: run off the JavaFX thread. */
    public static Result check() {
        try (Connection c = Database.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM employees")) {
            ensureColumns();           // older databases get the columns that were added later
            ensureMessages();          // and the notification tables
            return new Result(Status.READY, "");
        } catch (SQLException e) {
            // 1049 = unknown database, 1146 = table does not exist -> server is fine, data is missing
            if (e.getErrorCode() == 1049 || e.getErrorCode() == 1146) {
                try (Connection c = Database.server()) {
                    return new Result(Status.NO_DATABASE, e.getMessage());
                } catch (SQLException e2) {
                    return new Result(Status.NO_SERVER, e2.getMessage());
                }
            }
            return new Result(Status.NO_SERVER, e.getMessage());
        }
    }

    /** Columns that were added after the first release: table, column, definition. */
    private static final String[][] LATE_COLUMNS = {
        {"employees", "full_name_ar", "VARCHAR(120) NULL"},
        {"employees", "job_title", "VARCHAR(60) NULL"},
        {"employees", "phone", "VARCHAR(30) NULL"},
        {"employees", "hire_date", "DATE NULL"},
        {"messages", "task_id", "INT NULL"},
    };

    /**
     * Brings an older database up to date. Each column is added on its own and a failure is ignored,
     * so one missing table never blocks the rest (1060 = the column is already there).
     */
    public static void ensureColumns() {
        try (Connection c = Database.get(); Statement st = c.createStatement()) {
            for (String[] col : LATE_COLUMNS) {
                try {
                    st.executeUpdate("ALTER TABLE `" + col[0] + "` ADD COLUMN `" + col[1] + "` " + col[2]);
                } catch (SQLException ignored) {
                    // already there, or the table does not exist yet
                }
            }
        } catch (SQLException ignored) {
            // no database yet
        }
    }

    /**
     * Adds the notification tables to an existing database. Safe to call on every start:
     * CREATE TABLE IF NOT EXISTS does nothing when they are already there.
     */
    public static void ensureMessages() {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS messages ("
          + " message_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " sender_email VARCHAR(120) NOT NULL,"
          + " subject VARCHAR(140) NOT NULL,"
          + " body TEXT NOT NULL,"
          + " target_type VARCHAR(10) NOT NULL DEFAULT 'ALL',"
          + " target_value VARCHAR(120) NOT NULL DEFAULT '',"
          + " task_id INT NULL,"
          + " sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " INDEX idx_msg_sent (sent_at)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
            "CREATE TABLE IF NOT EXISTS message_reads ("
          + " message_id INT NOT NULL,"
          + " employee_email VARCHAR(120) NOT NULL,"
          + " read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " PRIMARY KEY (message_id, employee_email),"
          + " CONSTRAINT fk_reads_msg FOREIGN KEY (message_id)"
          + "   REFERENCES messages (message_id) ON DELETE CASCADE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        };
        try (Connection c = Database.get(); Statement st = c.createStatement()) {
            for (String s : ddl) st.executeUpdate(s);
            try {
                st.executeUpdate("ALTER TABLE messages ADD COLUMN task_id INT NULL");   // older installs
            } catch (SQLException alreadyThere) {
                // 1060 = duplicate column: this database already has it
            }
        } catch (SQLException ignored) {
            // no database yet: the login screen's "Create the database now" adds them with the full script
        }
    }

    /** Blocking: creates database + tables + sample data. */
    public static void install() throws SQLException, IOException {
        String sql;
        try (InputStream in = SchemaInstaller.class.getResourceAsStream("/database/grandstay.sql")) {
            if (in == null) throw new IOException("database/grandstay.sql is missing from the resources");
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Connection c = Database.server(); Statement st = c.createStatement()) {
            for (String s : split(sql)) st.execute(s);
        }
    }

    /** Splits the script on ';' (ignoring quotes and -- comments). */
    static List<String> split(String sql) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quote = false;
        for (int i = 0; i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (!quote && ch == '-' && i + 1 < sql.length() && sql.charAt(i + 1) == '-') {
                while (i < sql.length() && sql.charAt(i) != '\n') i++;
                continue;
            }
            if (ch == '\'') quote = !quote;          // '' (escaped quote) toggles twice = stays inside the string
            if (!quote && ch == ';') {
                String s = cur.toString().trim();
                if (!s.isEmpty()) out.add(s);
                cur.setLength(0);
                continue;
            }
            cur.append(ch);
        }
        String s = cur.toString().trim();
        if (!s.isEmpty()) out.add(s);
        return out;
    }
}
