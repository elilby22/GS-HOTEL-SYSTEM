package com.grandstay.model;

/** Every department card. "icon" is an SVG path on a 24x24 grid. */
public enum Department {
    GUESTS("guests", "M4 21c0-4 4-6 8-6s8 2 8 6M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8z"),
    ROOMS("rooms", "M3 20V8l9-5 9 5v12M9 20v-6h6v6"),
    RESERVATIONS("res", "M3 5h18v16H3zM3 10h18M8 3v4M16 3v4"),
    CHECKIN("chk", "M15 4h4v16h-4M10 8l4 4-4 4M3 12h11"),
    BILLING("bill", "M2 5h20v14H2zM2 10h20M6 15h4"),
    RESTAURANT("rest", "M6 3v8M10 3v8M6 7h4M8 11v10M17 3c-2 2-2 6 0 8v10"),
    HOUSEKEEPING("hk", "M4 20h16M6 20c0-5 3-8 6-8s6 3 6 8M12 12V8M10 8h4"),
    MAINTENANCE("mt", "M14 6a4 4 0 0 0 5 5l-9 9a2 2 0 0 1-3-3l9-9a4 4 0 0 0-2-2z"),
    TOURISM("tour", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM15 9l-2 6-4 0 2-6z"),
    INVENTORY("inv", "M3 7l9-4 9 4-9 4zM3 7v10l9 4 9-4V7"),
    EMPLOYEES("emp", "M9 4a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7zM2 20c0-3 3-5 7-5s7 2 7 5M17 4a3.5 3.5 0 0 1 0 7M22 20c0-2-1-4-3-4.5"),
    REPORTS("rep", "M4 20V4M4 20h16M8 16v-5M13 16V8M18 16v-3"),
    CAR_RENTALS("car", "M3 15l2-6h14l2 6M3 15v4h3v-2h12v2h3v-4M7 15h.01M17 15h.01"),
    MARINE_TRIPS("marine", "M3 16l9 4 9-4-2-5H5zM12 11V3l5 5"),
    SAFARI_TRIPS("safari", "M12 3l3 6 6 1-4.5 4 1.5 6-6-3.5L6 20l1.5-6L3 10l6-1z");

    private final String key;
    private final String icon;

    Department(String key, String icon) { this.key = key; this.icon = icon; }

    public String icon()    { return icon; }
    public String nameKey() { return "dept." + key + ".name"; }
    public String descKey() { return "dept." + key + ".desc"; }
}
