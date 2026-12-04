package com.grandstay.service;

import com.grandstay.db.Dao;
import com.grandstay.model.Stat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.Map;

/** Live dashboard numbers from MySQL. */
public final class StatService {
    private StatService() { }

    public static Map<Stat, String> load() throws SQLException {
        long total = Dao.count("SELECT COUNT(*) FROM rooms");
        long avail = Dao.count("SELECT COUNT(*) FROM rooms WHERE status = 'Available'");
        long occ   = Dao.count("SELECT COUNT(*) FROM rooms WHERE status = 'Occupied'");
        long res   = Dao.count("SELECT COUNT(*) FROM reservations WHERE check_in_date = CURDATE()");
        long ins   = Dao.count("SELECT COUNT(*) FROM check_in_out WHERE DATE(check_in_time) = CURDATE()");
        Object rev = Dao.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status = 'Paid' AND issue_date = CURDATE()");
        double revenue = rev == null ? 0 : ((BigDecimal) (rev instanceof BigDecimal ? rev : new BigDecimal(rev.toString()))).doubleValue();

        Map<Stat, String> m = new EnumMap<>(Stat.class);
        m.put(Stat.TOTAL_ROOMS, String.valueOf(total));
        m.put(Stat.AVAILABLE_ROOMS, String.valueOf(avail));
        m.put(Stat.OCCUPIED_ROOMS, String.valueOf(occ));
        m.put(Stat.RESERVATIONS, String.valueOf(res));
        m.put(Stat.CHECKINS, String.valueOf(ins));
        m.put(Stat.REVENUE, String.format("EGP %,.0f", revenue));
        m.put(Stat.OCCUPANCY, total == 0 ? "0%" : Math.round(occ * 100.0 / total) + "%");
        return m;
    }
}
