package com.grandstay.crud;

/** One column of an entity: how it is labelled, validated and edited. */
public final class FieldDef {
    public enum Type { TEXT, TEXTAREA, INT, DECIMAL, DATE, CHOICE, LOOKUP, PASSWORD }

    public final String col, en, ar;
    public final Type type;
    public String[] choices = new String[0];
    public String lookupSql;
    public boolean required = true, inTable = true, inForm = true;

    private FieldDef(String col, String en, String ar, Type type) {
        this.col = col; this.en = en; this.ar = ar; this.type = type;
    }

    public static FieldDef text(String c, String en, String ar)     { return new FieldDef(c, en, ar, Type.TEXT); }
    public static FieldDef area(String c, String en, String ar)     { return new FieldDef(c, en, ar, Type.TEXTAREA); }
    public static FieldDef integer(String c, String en, String ar)  { return new FieldDef(c, en, ar, Type.INT); }
    public static FieldDef decimal(String c, String en, String ar)  { return new FieldDef(c, en, ar, Type.DECIMAL); }
    public static FieldDef date(String c, String en, String ar)     { return new FieldDef(c, en, ar, Type.DATE); }
    public static FieldDef password(String c, String en, String ar) { return new FieldDef(c, en, ar, Type.PASSWORD); }

    public static FieldDef choice(String c, String en, String ar, String... ch) {
        FieldDef f = new FieldDef(c, en, ar, Type.CHOICE);
        f.choices = ch;
        return f;
    }

    /** sql must select (id, label). The list query may return "col__label" to show the label in the table. */
    public static FieldDef lookup(String c, String en, String ar, String sql) {
        FieldDef f = new FieldDef(c, en, ar, Type.LOOKUP);
        f.lookupSql = sql;
        return f;
    }

    public FieldDef optional()  { required = false; return this; }
    public FieldDef hidden()    { inTable = false; return this; }
    public FieldDef tableOnly() { inForm = false; required = false; return this; }
}
