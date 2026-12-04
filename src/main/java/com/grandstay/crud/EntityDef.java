package com.grandstay.crud;

import java.util.List;

/** Describes one database table + how its screen looks. */
public final class EntityDef {
    public final String titleEn, titleAr, table, pk;
    public final List<FieldDef> fields;
    public String listSql;           // optional custom SELECT (alias the main table as t, no WHERE/ORDER BY)
    public String fixedCol, fixedVal;
    public String subEn = "", subAr = "";          // sub-title under the page heading
    public String icon;                            // SVG path for the stat cards
    public String lowStockQty, lowStockMin;        // inventory: columns used for the "low stock" card
    public String sumCol, sumLabelEn, sumLabelAr;  // optional "total money" card
    /** Extra validation: (values, isEdit) -> error message or null. */
    public java.util.function.BiFunction<java.util.Map<String, Object>, Boolean, String> validator;

    public EntityDef(String titleEn, String titleAr, String table, String pk, FieldDef... fields) {
        this.titleEn = titleEn; this.titleAr = titleAr; this.table = table; this.pk = pk;
        this.fields = List.of(fields);
    }

    public EntityDef list(String sql) { listSql = sql; return this; }
    public EntityDef sub(String en, String ar, String iconPath) { subEn = en; subAr = ar; icon = iconPath; return this; }
    public EntityDef lowStock(String qty, String min) { lowStockQty = qty; lowStockMin = min; return this; }
    public EntityDef sum(String col, String en, String ar) { sumCol = col; sumLabelEn = en; sumLabelAr = ar; return this; }
    public EntityDef validate(java.util.function.BiFunction<java.util.Map<String, Object>, Boolean, String> v) { validator = v; return this; }

    /** Only rows where col = val; new rows get that value automatically. */
    public EntityDef fixed(String col, String val) { fixedCol = col; fixedVal = val; return this; }

    public String selectSql() {
        String s = listSql != null ? listSql : "SELECT t.* FROM " + table + " t";
        if (fixedCol != null) s += " WHERE t.`" + fixedCol + "` = ?";
        return s + " ORDER BY t.`" + pk + "` DESC";
    }
}
