package com.grandstay.service;

import com.grandstay.db.Dao;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Messages the system admin sends to the team; they show up in the bell menu on the dashboard. */
public final class MessageService {
    private MessageService() { }

    /** Who a message is addressed to. */
    public static final String ALL = "ALL", ROLE = "ROLE", EMPLOYEE = "EMPLOYEE";

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd MMM  HH:mm");

    public record Msg(int id, Integer taskId, String subject, String body, String from, String when, boolean read) { }

    public record Person(String email, String nameEn, String nameAr, String role) { }

    /** A message reaches me if it is for everyone, for my role, or for my email. */
    private static final String MINE =
        "(m.target_type = 'ALL' OR (m.target_type = 'ROLE' AND m.target_value = ?)"
      + " OR (m.target_type = 'EMPLOYEE' AND m.target_value = ?))";

    /** My inbox, newest first. */
    public static List<Msg> inbox(String email, String role) throws SQLException {
        List<Map<String, Object>> rows = Dao.query(
            "SELECT m.message_id, m.task_id, m.subject, m.body, m.sender_email, m.sent_at,"
          + " (SELECT COUNT(*) FROM message_reads r WHERE r.message_id = m.message_id AND r.employee_email = ?) AS seen"
          + " FROM messages m WHERE " + MINE
          + " ORDER BY m.sent_at DESC, m.message_id DESC LIMIT 40",
            email, role, email);
        List<Msg> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Object seen = r.get("seen");
            Object task = r.get("task_id");
            out.add(new Msg(((Number) r.get("message_id")).intValue(),
                    task == null ? null : ((Number) task).intValue(),
                    str(r.get("subject")), str(r.get("body")), str(r.get("sender_email")),
                    when(r.get("sent_at")), seen != null && ((Number) seen).intValue() > 0));
        }
        return out;
    }

    /** How many of my messages I have not opened yet (drives the red dot on the bell). */
    public static int unread(String email, String role) throws SQLException {
        return (int) Dao.count("SELECT COUNT(*) FROM messages m WHERE " + MINE
            + " AND NOT EXISTS (SELECT 1 FROM message_reads r WHERE r.message_id = m.message_id AND r.employee_email = ?)",
            role, email, email);
    }

    /** Called when the bell menu is opened: everything in it counts as read. */
    public static void markRead(String email, List<Msg> messages) throws SQLException {
        for (Msg m : messages) {
            if (m.read()) continue;
            if (Dao.count("SELECT COUNT(*) FROM message_reads WHERE message_id = ? AND employee_email = ?",
                    m.id(), email) == 0) {
                Dao.update("INSERT INTO message_reads (message_id, employee_email) VALUES (?, ?)", m.id(), email);
            }
        }
    }

    public static void send(String fromEmail, String subject, String body,
                            String targetType, String targetValue) throws SQLException {
        send(fromEmail, subject, body, targetType, targetValue, null);
    }

    /** Same, but tied to a cleaning task so the worker's answer can move the task itself. */
    public static void send(String fromEmail, String subject, String body,
                            String targetType, String targetValue, Integer taskId) throws SQLException {
        Dao.update("INSERT INTO messages (sender_email, subject, body, target_type, target_value, task_id)"
                 + " VALUES (?, ?, ?, ?, ?, ?)",
                fromEmail, subject, body, targetType, targetValue == null ? "" : targetValue, taskId);
    }

    /** Employees who can actually sign in; STAFF records (cleaners ...) have no email, so they cannot. */
    public static List<Person> loggablePeople() throws SQLException {
        List<Person> out = new ArrayList<>();
        for (Map<String, Object> r : Dao.query(
                "SELECT email, full_name_en, full_name_ar, role FROM employees"
              + " WHERE email IS NOT NULL AND email <> '' ORDER BY full_name_en")) {
            out.add(new Person(str(r.get("email")), str(r.get("full_name_en")),
                    str(r.get("full_name_ar")), str(r.get("role"))));
        }
        return out;
    }

    /** The status an employee reports back on a task: done or in progress. */
    public static final String DONE = "DONE", WORKING = "WORKING";

    public static String statusLabel(String status) {
        return DONE.equals(status) ? "تم الانتهاء" : "جاري العمل";
    }

    /**
     * The employee answers a message with its status. It goes to the manager (HR) only - the system admin
     * does not receive it. Change this one query to send it to someone else.
     */
    public static void sendStatus(String fromEmail, String fromName, Msg about, String status) throws SQLException {
        String subject = "الحالة: " + statusLabel(status) + " — " + about.subject();
        String body = "الموظف: " + (fromName == null || fromName.isBlank() ? fromEmail : fromName)
            + "\nالحالة: " + statusLabel(status)
            + "\nالمهمة: " + about.subject()
            + "\n(" + fromEmail + ")";
        if (about.taskId() != null) applyToTask(about.taskId(), status);   // the app itself moves with the status
        for (Map<String, Object> r : Dao.query(
                "SELECT email FROM employees WHERE role = 'HR_MANAGER'"
              + " AND email IS NOT NULL AND email <> ''")) {
            Dao.update("INSERT INTO messages (sender_email, subject, body, target_type, target_value)"
                     + " VALUES (?, ?, ?, ?, ?)", fromEmail, subject, body, EMPLOYEE, str(r.get("email")));
        }
    }

    /** "جاري العمل" puts the task In Progress and the room in Cleaning; "تم الانتهاء" finishes both. */
    private static void applyToTask(int taskId, String status) throws SQLException {
        HousekeepingService.setStatus(taskId,
                DONE.equals(status) ? HousekeepingService.DONE : HousekeepingService.WORKING);
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }

    private static String when(Object o) {
        if (o instanceof Timestamp t) return t.toLocalDateTime().format(WHEN);
        return str(o);
    }
}
