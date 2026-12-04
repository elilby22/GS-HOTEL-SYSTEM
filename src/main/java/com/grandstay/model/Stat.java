package com.grandstay.model;

/** Sample (demo) statistics shown at the top of the dashboard. */
public enum Stat {
    TOTAL_ROOMS("totalRooms", "120", "", ""),
    AVAILABLE_ROOMS("availableRooms", "34", "+4", "yesterday"),
    OCCUPIED_ROOMS("occupiedRooms", "78", "+6", "yesterday"),
    RESERVATIONS("reservations", "23", "+3", "yesterday"),
    CHECKINS("checkins", "14", "+2", "yesterday"),
    REVENUE("revenue", "EGP 12,480", "+8.2%", "yesterday"),
    OCCUPANCY("occupancy", "65%", "+5%", "week");

    private final String key, value, delta, period;

    Stat(String key, String value, String delta, String period) {
        this.key = key; this.value = value; this.delta = delta; this.period = period;
    }

    public String labelKey()  { return "stat." + key; }
    public String value()     { return value; }
    public String delta()     { return delta; }
    public String periodKey() { return "stat.vs." + period; }
}
