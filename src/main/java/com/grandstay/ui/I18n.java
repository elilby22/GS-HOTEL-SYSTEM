package com.grandstay.ui;

import javafx.geometry.NodeOrientation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

/** English / Arabic switching. Arabic uses a right-to-left layout. */
public final class I18n {
    private static Locale locale = Locale.ENGLISH;
    private I18n() { }

    public static boolean isArabic()      { return locale.getLanguage().equals("ar"); }
    public static void toggle()           { locale = isArabic() ? Locale.ENGLISH : Locale.forLanguageTag("ar"); }
    public static Locale locale()         { return locale; }
    public static ResourceBundle bundle() { return ResourceBundle.getBundle("i18n.messages", locale); }
    public static String tr(String en, String ar) { return isArabic() ? ar : en; }
    public static String get(String key)  { return bundle().getString(key); }
    public static NodeOrientation orientation() {
        return isArabic() ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT;
    }

    private static final Map<String, String> VAL_AR = Map.ofEntries(
        Map.entry("Confirmed", "مؤكد"), Map.entry("Pending", "قيد الانتظار"), Map.entry("Checked-in", "تم تسجيل الدخول"),
        Map.entry("Checked-out", "تم تسجيل الخروج"), Map.entry("Cancelled", "ملغي"), Map.entry("Paid", "مدفوعة"),
        Map.entry("Unpaid", "غير مدفوعة"), Map.entry("Refunded", "مستردة"), Map.entry("Overdue", "متأخرة"),
        Map.entry("Available", "متاحة"), Map.entry("Occupied", "مشغولة"), Map.entry("Reserved", "محجوزة"),
        Map.entry("Cleaning", "قيد التنظيف"), Map.entry("Maintenance", "صيانة"),
        Map.entry("ready", "جاهز للتسجيل"), Map.entry("notready", "الغرفة غير جاهزة"), Map.entry("deposit", "الوديعة معلّقة"),
        Map.entry("checked", "تم الدخول"), Map.entry("due", "مستحق الخروج"), Map.entry("out", "تم الخروج"),
        Map.entry("Credit Card", "بطاقة ائتمان"), Map.entry("Cash", "نقدًا"), Map.entry("Vodafone Cash/Wallet", "فودافون كاش / محفظة"),
        Map.entry("Transfer", "تحويل"), Map.entry("Preparing", "قيد التحضير"), Map.entry("Served", "تم التقديم"),
        Map.entry("In Progress", "قيد التنفيذ"), Map.entry("Done", "تم"), Map.entry("Open", "مفتوح"), Map.entry("Resolved", "تم الحل"),
        Map.entry("Low", "منخفضة"), Map.entry("Medium", "متوسطة"), Map.entry("High", "عالية"), Map.entry("Urgent", "عاجلة"),
        Map.entry("Booked", "محجوز"), Map.entry("Completed", "مكتمل"), Map.entry("Car Rental", "تأجير سيارة"),
        Map.entry("Marine Trip", "رحلة بحرية"), Map.entry("Safari Trip", "رحلة سفاري"),
        Map.entry("Deluxe King", "ديلوكس كينغ"), Map.entry("Superior Twin", "سوبيريور توين"), Map.entry("Superior Queen", "سوبيريور كوين"),
        Map.entry("Executive Twin", "إكسكيوتيف توين"), Map.entry("Junior Suite", "جونيور سويت"),
        Map.entry("Passport", "جواز سفر"), Map.entry("National ID", "بطاقة قومية"), Map.entry("Guest", "نزيل"), Map.entry("Company", "شركة"),
        Map.entry("SUPER_ADMIN", "مدير النظام"), Map.entry("RECEPTIONIST", "موظف استقبال"), Map.entry("ACCOUNTANT", "محاسب"),
        Map.entry("HOUSEKEEPING_STAFF", "تدبير منزلي"), Map.entry("MAINTENANCE_STAFF", "صيانة"), Map.entry("RESTAURANT_STAFF", "مطعم"),
        Map.entry("TOURISM_STAFF", "سياحة"), Map.entry("INVENTORY_MANAGER", "مسؤول المخزون"), Map.entry("HR_MANAGER", "موارد بشرية"),
        Map.entry("RESERVATIONS_AGENT", "موظف حجوزات"),
        Map.entry("STAFF", "موظف (بدون دخول)"), Map.entry("Yes", "نعم"), Map.entry("No", "لا"));
    private static final Map<String, String> VAL_EN = Map.of("STAFF", "Staff (no login)", "ready", "Ready to check in", "notready", "Room not ready",
        "deposit", "Deposit pending", "checked", "Checked in", "due", "Due out", "out", "Checked out");

    /** Translates a status / type value for display (the database always keeps the English value). */
    public static String val(String v) {
        if (v == null || v.isEmpty()) return "-";
        if (isArabic()) return VAL_AR.getOrDefault(v, v);
        String en = VAL_EN.get(v);
        if (en != null) return en;
        if (v.matches("[A-Z]+(_[A-Z]+)+")) {            // ROLE_NAMES -> "Role Names"
            StringBuilder sb = new StringBuilder();
            for (String w : v.split("_")) sb.append(sb.isEmpty() ? "" : " ").append(w.charAt(0)).append(w.substring(1).toLowerCase());
            return sb.toString();
        }
        return v;
    }

    public static String date(LocalDate d) {
        return d == null ? "-" : d.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale));
    }

    /** Short date for table cells: no long month names, so narrow columns do not cut it off. */
    public static String dateTable(LocalDate d) {
        return d == null ? "-" : d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public static String range(LocalDate a, LocalDate b) {
        if (a == null || b == null) return "-";
        DateTimeFormatter dm = DateTimeFormatter.ofPattern("dd MMM", locale);
        return (a.getMonth() == b.getMonth() ? String.format("%02d", a.getDayOfMonth()) : a.format(dm))
            + "–" + b.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale));
    }

    public static String money(BigDecimal v) {
        return "EGP " + String.format(Locale.US, "%,.2f", v == null ? BigDecimal.ZERO : v);
    }
}
