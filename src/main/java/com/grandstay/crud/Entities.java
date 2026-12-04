package com.grandstay.crud;

import com.grandstay.model.Department;
import com.grandstay.model.Role;
import com.grandstay.ui.Icons;

import java.util.Arrays;

import static com.grandstay.crud.FieldDef.*;

/**
 * Generic list / add / edit / delete screens (CrudView). Guests, Reservations, Check-in/out and Billing
 * have their own custom screens in the "views" package, so they are not defined here.
 */
public final class Entities {
    private Entities() { }

    private static final String GUESTS_LOOKUP = "SELECT guest_id, full_name FROM guests ORDER BY full_name";
    private static final String ROOMS_LOOKUP  = "SELECT room_id, room_number FROM rooms ORDER BY room_number";

    public static EntityDef of(Department d) {
        return switch (d) {
            case ROOMS -> new EntityDef("Rooms Management", "إدارة الغرف", "rooms", "room_id",
                text("room_number", "Room number", "رقم الغرفة"),
                choice("type", "Type", "النوع", "Deluxe King", "Superior Twin", "Superior Queen", "Executive Twin", "Junior Suite"),
                integer("floor", "Floor", "الطابق"),
                integer("capacity", "Capacity", "السعة"),
                decimal("price_per_night", "Price / night (EGP)", "السعر لليلة (جنيه)"),
                choice("status", "Status", "الحالة", "Available", "Occupied", "Reserved", "Cleaning", "Maintenance"))
                .sub("Rooms, types, floors, rates and live status", "الغرف وأنواعها والطوابق والأسعار والحالة الحالية", Icons.KEY);

            case RESTAURANT -> new EntityDef("Restaurant", "المطعم", "restaurant_orders", "order_id",
                lookup("room_id", "Room", "الغرفة", ROOMS_LOOKUP).optional(),
                text("table_no", "Table", "الطاولة").optional(),
                area("items", "Items", "الأصناف"),
                decimal("price", "Price (EGP)", "السعر (جنيه)"),
                choice("status", "Status", "الحالة", "Preparing", "Served", "Paid"))
                .list("SELECT t.*, r.room_number AS room_id__label FROM restaurant_orders t LEFT JOIN rooms r ON r.room_id = t.room_id")
                .sub("Room-service and table orders with live status", "طلبات خدمة الغرف والطاولات بحالتها اللحظية", Icons.WALLET)
                .sum("price", "Orders value", "قيمة الطلبات");

            case HOUSEKEEPING -> new EntityDef("Housekeeping", "التدبير المنزلي", "housekeeping_tasks", "task_id",
                lookup("room_id", "Room", "الغرفة", ROOMS_LOOKUP),
                lookup("assigned_to", "Assigned to", "المكلّف", CLEANERS_LOOKUP).optional(),
                choice("status", "Status", "الحالة", "Pending", "In Progress", "Done"),
                date("due_date", "Due date", "تاريخ الاستحقاق"),
                area("notes", "Notes", "ملاحظات").optional())
                .list("SELECT t.*, r.room_number AS room_id__label, e.full_name_en AS assigned_to__label, e.phone AS assigned_to__phone FROM housekeeping_tasks t "
                    + "JOIN rooms r ON r.room_id = t.room_id LEFT JOIN employees e ON e.employee_id = t.assigned_to")
                .sub("Cleaning tasks for every room and who is assigned to them", "مهام تنظيف الغرف ومن المكلّف بكل مهمة", Icons.CHECK);

            case MAINTENANCE -> new EntityDef("Maintenance", "الصيانة", "maintenance_requests", "request_id",
                lookup("room_id", "Room", "الغرفة", ROOMS_LOOKUP),
                area("issue", "Issue", "المشكلة"),
                choice("priority", "Priority", "الأولوية", "Low", "Medium", "High", "Urgent"),
                choice("status", "Status", "الحالة", "Open", "In Progress", "Resolved"),
                text("reported_at", "Reported", "تاريخ البلاغ").tableOnly())
                .list("SELECT t.*, r.room_number AS room_id__label FROM maintenance_requests t JOIN rooms r ON r.room_id = t.room_id")
                .sub("Repair requests by room, priority and progress", "طلبات الإصلاح حسب الغرفة والأولوية والتقدم", Icons.SHIELD);

            case TOURISM -> tourism("Tourism Services", "الخدمات السياحية", null);
            case CAR_RENTALS -> tourism("Car Rentals", "تأجير السيارات", "Car Rental");
            case MARINE_TRIPS -> tourism("Marine Trips", "الرحلات البحرية", "Marine Trip");
            case SAFARI_TRIPS -> tourism("Safari Trips", "رحلات السفاري", "Safari Trip");

            case INVENTORY -> new EntityDef("Inventory", "المخزون", "inventory_items", "item_id",
                text("name", "Item", "الصنف"),
                text("category", "Category", "التصنيف"),
                integer("quantity", "Quantity", "الكمية"),
                integer("min_quantity", "Minimum", "الحد الأدنى"),
                text("unit", "Unit", "الوحدة"))
                .sub("Stock levels and low-stock warnings", "مستويات المخزون وتنبيهات النقص", Icons.INFO)
                .lowStock("quantity", "min_quantity");

            case EMPLOYEES -> new EntityDef("Employees Management", "إدارة الموظفين", "employees", "employee_id",
                text("full_name_en", "Name (English)", "الاسم (إنجليزي)"),
                text("full_name_ar", "Name (Arabic)", "الاسم (عربي)").optional().hidden(),
                text("job_title", "Job title", "المسمى الوظيفي").optional(),
                choice("role", "Access level", "مستوى الدخول", roleChoices()),
                text("email", "Email (login)", "البريد (للدخول)").optional(),
                password("password_hash", "Password", "كلمة المرور").optional().hidden(),
                text("phone", "Phone", "الهاتف").optional(),
                date("hire_date", "Hire date", "تاريخ التعيين").optional().hidden())
                .sub("Staff list. Only people with a system role can sign in; cleaners and other staff are just records.",
                     "قائمة الموظفين. فقط أصحاب أدوار النظام يستطيعون الدخول، أما عمال النظافة وغيرهم فهم مجرد سجلات.", Icons.GUEST)
                .validate(Entities::validateEmployee);

            default -> throw new IllegalArgumentException("No generic entity for " + d);
        };
    }

    private static final String CLEANERS_LOOKUP =
        "SELECT employee_id, full_name_en FROM employees WHERE role IN ('STAFF', 'HOUSEKEEPING_STAFF')"
        + " ORDER BY full_name_en";

    /** STAFF first (no login), then the system roles. */
    private static String[] roleChoices() {
        return Arrays.stream(Role.values()).sorted(java.util.Comparator.comparing(r -> r != Role.STAFF))
            .map(Enum::name).toArray(String[]::new);
    }

    /** System roles need email + password; STAFF must not get a login; only a Super Admin may create/edit Super Admins. */
    private static String validateEmployee(java.util.Map<String, Object> v, Boolean edit) {
        String role = String.valueOf(v.get("role"));
        boolean login = !role.equals(Role.STAFF.name());
        Object email = v.get("email"), pw = v.get("password_hash");
        if (login && email == null) return com.grandstay.ui.I18n.tr("A system role needs an email to sign in.", "الدور الخاص بالنظام يحتاج بريدًا إلكترونيًا للدخول.");
        if (login && !edit && pw == null) return com.grandstay.ui.I18n.tr("A system role needs a password.", "الدور الخاص بالنظام يحتاج كلمة مرور.");
        if (login && pw != null && pw.toString().length() < 6) return com.grandstay.ui.I18n.tr("Password must be at least 6 characters.", "كلمة المرور لا تقل عن 6 أحرف.");
        if (role.equals(Role.SUPER_ADMIN.name())) {
            var me = com.grandstay.service.Session.get();
            if (me == null || me.role() != Role.SUPER_ADMIN)
                return com.grandstay.ui.I18n.tr("Only a Super Admin can create or edit Super Admins.", "فقط مدير النظام يستطيع إضافة أو تعديل مديري النظام.");
        }
        return null;
    }

    private static EntityDef tourism(String en, String ar, String fixedType) {
        EntityDef e = new EntityDef(en, ar, "tourism_bookings", "booking_id",
            choice("service_type", "Service", "الخدمة", "Car Rental", "Marine Trip", "Safari Trip"),
            lookup("guest_id", "Guest", "النزيل", GUESTS_LOOKUP),
            date("service_date", "Date", "التاريخ"),
            integer("persons", "Persons", "عدد الأشخاص"),
            decimal("price", "Price (EGP)", "السعر (جنيه)"),
            choice("status", "Status", "الحالة", "Booked", "Completed", "Cancelled"))
            .list("SELECT t.*, g.full_name AS guest_id__label FROM tourism_bookings t JOIN guests g ON g.guest_id = t.guest_id")
            .sub("Car rentals, marine and safari trips for guests", "تأجير السيارات والرحلات البحرية ورحلات السفاري للنزلاء", Icons.GLOBE)
            .sum("price", "Bookings value", "قيمة الحجوزات");
        return fixedType == null ? e : e.fixed("service_type", fixedType);
    }
}
