package com.grandstay.model;

import java.util.List;

import static com.grandstay.model.Department.*;
import static com.grandstay.model.Stat.*;

/** A role decides which department cards (and statistics) an employee can see. */
public enum Role {
    SUPER_ADMIN("superAdmin",
        List.of(GUESTS, ROOMS, Department.RESERVATIONS, CHECKIN, BILLING, RESTAURANT, Department.HOUSEKEEPING,
                Department.MAINTENANCE, TOURISM, Department.INVENTORY, Department.EMPLOYEES, Department.REPORTS),
        List.of(TOTAL_ROOMS, AVAILABLE_ROOMS, OCCUPIED_ROOMS, Stat.RESERVATIONS, CHECKINS, REVENUE, OCCUPANCY)),
    RECEPTIONIST("receptionist",
        List.of(GUESTS, ROOMS, Department.RESERVATIONS, CHECKIN),
        List.of(AVAILABLE_ROOMS, OCCUPIED_ROOMS, Stat.RESERVATIONS, CHECKINS)),
    ACCOUNTANT("accountant",
        List.of(BILLING, Department.REPORTS),
        List.of(REVENUE, OCCUPANCY)),
    HOUSEKEEPING_STAFF("housekeeping",
        List.of(Department.HOUSEKEEPING, ROOMS),
        List.of(TOTAL_ROOMS, AVAILABLE_ROOMS, OCCUPIED_ROOMS)),
    MAINTENANCE_STAFF("maintenance",
        List.of(Department.MAINTENANCE),
        List.of(AVAILABLE_ROOMS, OCCUPIED_ROOMS)),
    RESTAURANT_STAFF("restaurant",
        List.of(Department.RESTAURANT),
        List.of(OCCUPIED_ROOMS, REVENUE)),
    TOURISM_STAFF("tourism",
        List.of(CAR_RENTALS, MARINE_TRIPS, SAFARI_TRIPS),
        List.of(Stat.RESERVATIONS, REVENUE)),
    INVENTORY_MANAGER("inventory",
        List.of(Department.INVENTORY),
        List.of(TOTAL_ROOMS, AVAILABLE_ROOMS)),
    HR_MANAGER("hr",
        List.of(Department.EMPLOYEES, Department.REPORTS),
        List.of(TOTAL_ROOMS, REVENUE, OCCUPANCY)),
    RESERVATIONS_AGENT("reservations",
        List.of(Department.RESERVATIONS, Department.GUESTS, Department.CHECKIN),
        List.of(Stat.RESERVATIONS, CHECKINS)),
    /** A person on the staff list (e.g. a cleaner) who has NO login and no access to the system. */
    STAFF("staff", List.of(), List.of());

    private final String key;
    private final List<Department> departments;
    private final List<Stat> stats;

    Role(String key, List<Department> departments, List<Stat> stats) {
        this.key = key; this.departments = departments; this.stats = stats;
    }

    public String labelKey()              { return "role." + key; }
    public List<Department> departments() { return departments; }
    public List<Stat> stats()             { return stats; }
    public boolean canAccess(Department d){ return departments.contains(d); }
    /** Only roles with a login can sign in. STAFF are just records. */
    public boolean canLogin()             { return this != STAFF; }
}
