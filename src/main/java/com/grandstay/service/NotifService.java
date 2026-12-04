package com.grandstay.service;

import com.grandstay.db.Dao;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** The live "updates" behind the bell button on the dashboard. */
public final class NotifService {
    private NotifService() { }

    /** One kind of update and how many of them are waiting. key = unpaid | arrivals | cleaning | lowstock | maintenance */
    public record Note(String key, int count) { }

    public static List<Note> load() throws SQLException {
        List<Note> out = new ArrayList<>();
        out.add(new Note("unpaid", (int) Dao.count("SELECT COUNT(*) FROM invoices WHERE status = 'Unpaid'")));
        out.add(new Note("arrivals", (int) Dao.count("SELECT COUNT(*) FROM reservations WHERE check_in_date = CURDATE() AND status IN ('Pending','Confirmed')")));
        out.add(new Note("cleaning", (int) Dao.count("SELECT COUNT(*) FROM rooms WHERE status = 'Cleaning'")));
        out.add(new Note("maintenance", (int) Dao.count("SELECT COUNT(*) FROM maintenance_requests WHERE status <> 'Done'")));
        out.add(new Note("lowstock", (int) Dao.count("SELECT COUNT(*) FROM inventory_items WHERE quantity <= min_quantity")));
        return out;
    }
}
