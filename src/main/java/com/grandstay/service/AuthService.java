package com.grandstay.service;

import com.grandstay.db.Dao;
import com.grandstay.model.Employee;
import com.grandstay.model.Role;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Logs in against the MySQL "employees" table. If MySQL is not reachable (for example on a
 * computer without the database) it falls back to the built-in team accounts so the UI still opens.
 * Every demo password is the person's university ID.
 */
public final class AuthService {

    private static final List<Employee> DEMO = List.of(
        emp("ahmed.mostafa@grandstay.com",       "Ahmed Mostafa El-Sayed",    "أحمد مصطفى السيد",     Role.SUPER_ADMIN,        "2420228"),
        emp("ahmed.abdelmoneam@grandstay.com",   "Ahmed Mohamed Abdelmoneam", "أحمد محمد عبدالمنعم",  Role.RECEPTIONIST,       "2420081"),
        emp("shahd.ahmed@grandstay.com",         "Shahd Ahmed Ali",           "شهد أحمد علي",         Role.ACCOUNTANT,         "2420594"),
        emp("nourhan.abdelrahman@grandstay.com", "Nourhan Abdelrahman",       "نورهان عبدالرحمن",     Role.HOUSEKEEPING_STAFF, "2421361"),
        emp("mayada.saber@grandstay.com",        "Mayada Saber Abdellatif",   "ميادة صابر عبداللطيف", Role.MAINTENANCE_STAFF,  "2421284"),
        emp("menna.talaat@grandstay.com",        "Menna Talaat Zohair",       "منة طلعت زهير",        Role.RESTAURANT_STAFF,   "2422039"),
        emp("mennaallah.mahmoud@grandstay.com",  "Menna Allah Mahmoud",       "منة الله محمود",       Role.TOURISM_STAFF,      "2421249"),
        emp("shahd.mahmoud@grandstay.com",       "Shahd Mahmoud Mohamed",     "شهد محمود محمد",       Role.INVENTORY_MANAGER,  "2420912"),
        emp("shorouk.samir@grandstay.com",       "Shorouk Samir Salem",       "شروق سمير سالم",       Role.HR_MANAGER,         "2420578"),
        emp("shaimaa.awad@grandstay.com",        "Shaimaa Awad Abdelhamid",   "شيماء عوض عبد الحميد", Role.RESERVATIONS_AGENT, "2420625")
    );

    private static boolean offline;

    private AuthService() { }

    public static List<Employee> all() { return DEMO; }
    public static boolean isOffline()  { return offline; }

    /** Blocking (database call): run it off the JavaFX thread. */
    public static Optional<Employee> authenticate(String email, String password) {
        if (email == null || password == null || email.isBlank()) return Optional.empty();
        String e = email.trim().toLowerCase();
        String h = Passwords.sha256(password);
        try {
            List<Map<String, Object>> rows = Dao.query(
                "SELECT * FROM employees WHERE LOWER(email) = ? AND password_hash = ?", e, h);
            offline = false;
            if (rows.isEmpty()) return Optional.empty();
            Map<String, Object> r = rows.get(0);
            Role role = Role.valueOf((String) r.get("role"));
            if (!role.canLogin()) return Optional.empty();       // staff records (cleaners...) cannot sign in
            return Optional.of(new Employee((String) r.get("email"), (String) r.get("full_name_en"),
                    (String) r.get("full_name_ar"), role, h));
        } catch (Exception ex) {
            offline = true;
            return DEMO.stream().filter(x -> x.email().equals(e) && x.passwordHash().equals(h)).findFirst();
        }
    }

    private static Employee emp(String email, String en, String ar, Role role, String password) {
        return new Employee(email, en, ar, role, Passwords.sha256(password));
    }
}
