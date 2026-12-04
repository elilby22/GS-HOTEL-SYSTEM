package com.grandstay.db;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** One place for the MySQL connection. Each team member edits their own db.properties (not shared in git). */
public final class Database {
    private static final Properties P = load();

    private Database() { }

    private static Properties load() {
        Properties p = new Properties();
        p.setProperty("url", "jdbc:mysql://localhost:3306/GrandStay?connectTimeout=3000&useUnicode=true&characterEncoding=UTF-8");
        p.setProperty("user", "root");
        p.setProperty("password", "");
        Path f = Path.of("db.properties");
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) { p.load(r); } catch (IOException ignored) { }
        }
        return p;
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(P.getProperty("url"), P.getProperty("user"), P.getProperty("password"));
    }

    /** Connection to the MySQL server without selecting the GrandStay database (used by the installer). */
    public static Connection server() throws SQLException {
        String url = P.getProperty("url").replaceFirst("^(jdbc:mysql://[^/]+)/[^?]*", "$1/");
        return DriverManager.getConnection(url, P.getProperty("user"), P.getProperty("password"));
    }

    /** Human readable target (no password) for error messages. */
    public static String describe() {
        return P.getProperty("url").replaceFirst("\\?.*", "") + "  user=" + P.getProperty("user");
    }
}
