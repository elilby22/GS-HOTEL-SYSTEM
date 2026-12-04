package com.grandstay.views;

import com.grandstay.db.Dao;
import com.grandstay.service.Session;
import com.grandstay.ui.*;
import com.grandstay.ui.Ui.Item;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.grandstay.ui.I18n.tr;
import static com.grandstay.ui.Ui.*;

/** Billing & Payments: overview, invoice table, "process new payment" dialog and the invoice page (printable). */
public class BillingView extends VBox {
    private static final BigDecimal VAT = new BigDecimal("1.14");
    private final ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
    private final FilteredList<Map<String, Object>> filtered = new FilteredList<>(data, r -> true);
    private final Set<String> selected = new HashSet<>();
    private final TableView<Map<String, Object>> table = new TableView<>();
    private final HBox stats = new HBox(16);
    private final Label footer = lbl("", "muted");
    private final Label selInfo = lbl("", "muted");
    private final TextField search = new TextField();
    private final ComboBox<String> status = choice(List.of("", "Paid", "Unpaid", "Refunded"), "");
    private final ComboBox<String> method = choice(List.of("", "Credit Card", "Cash", "Vodafone Cash/Wallet"), "");
    private Node overview;

    public BillingView() {
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));
        buildOverview();
        showOverview();
        load();
        autoRefresh(this, () -> Dao.query("SELECT * FROM invoices ORDER BY issue_date DESC, invoice_id DESC"), this::load, 6);
    }

    private void showOverview() {
        getChildren().setAll(overview);
        Anim.fadeUp(this, 0);
    }

    private void buildOverview() {
        search.setPromptText(tr("Search invoice, client or reservation…", "ابحث عن فاتورة أو عميل أو حجز…"));
        search.getStyleClass().add("field");
        search.textProperty().addListener((o, a, b) -> applyFilter());
        status.valueProperty().addListener((o, a, b) -> applyFilter());
        method.valueProperty().addListener((o, a, b) -> applyFilter());
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox filters = new HBox(14, search, status, method, sp, selInfo);
        HBox.setHgrow(search, Priority.ALWAYS);
        search.setMaxWidth(Double.MAX_VALUE);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setPadding(new Insets(10, 22, 16, 22));

        HBox head = new HBox(12, lbl(tr("All invoices", "كل الفواتير"), "card-title"), sp(),
            button(Icons.PRINT, tr("Print Selected", "طباعة المحدد"), "btn-outline", () ->
                toast(tr("Open an invoice to print it.", "افتح فاتورة لطباعتها."), false)),
            button(Icons.DOWNLOAD, tr("Export PDF", "تصدير PDF"), "btn-outline", () ->
                toast(tr("Open an invoice and choose 'Microsoft Print to PDF'.", "افتح فاتورة واختر 'Microsoft Print to PDF'."), false)),
            button(Icons.PLUS, tr("Process New Payment", "معالجة دفعة جديدة"), "btn-gold", this::payDialog));
        head.setAlignment(Pos.CENTER_LEFT);
        head.setPadding(new Insets(16, 22, 4, 22));

        buildTable();
        VBox foot = new VBox(footer);
        foot.getStyleClass().add("table-foot");
        overview = new VBox(22, pageHeader(tr("Payment overview", "نظرة عامة على المدفوعات"),
            tr("A clear view of every payment, from check-in to settlement.", "عرض واضح لكل دفعة من تسجيل الدخول حتى التسوية."),
            lbl(I18n.date(LocalDate.now()) + " · " + tr("All amounts in EGP", "كل المبالغ بالجنيه"), "muted")), stats, box(head, filters, table, foot));
    }

    private static Region sp() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private void applyFilter() {
        String q = search.getText().trim().toLowerCase();
        filtered.setPredicate(r -> {
            if (!q.isEmpty() && !(str(r.get("invoice_id")) + str(r.get("client")) + str(r.get("res_ref"))).toLowerCase().contains(q)) return false;
            if (status.getValue() != null && !status.getValue().isEmpty() && !status.getValue().equals(r.get("status"))) return false;
            return method.getValue() == null || method.getValue().isEmpty() || method.getValue().equals(r.get("method"));
        });
        int n = filtered.size();
        footer.setText(tr("Showing 1–" + n + " of " + n + " invoices", "عرض 1–" + n + " من " + n + " فاتورة"));
    }

    private void updateSel() {
        int n = selected.size();
        selInfo.setText(n == 0 ? "" : tr(n + " invoice selected", n + " فاتورة محددة"));
    }

    private void load() {
        async(() -> Dao.query("SELECT * FROM invoices ORDER BY issue_date DESC, invoice_id DESC"), rows -> {
            data.setAll(rows);
            BigDecimal paid = sum(rows, "Paid"), unpaid = sum(rows, "Unpaid"), ref = sum(rows, "Refunded");
            stats.getChildren().setAll(
                statCard(tr("Total revenue", "إجمالي الإيرادات"), "EGP " + String.format("%,.0f", paid), tr("Net collected · ", "صافي المحصّل · ") + I18n.date(LocalDate.now()), Icons.WALLET, true),
                statCard(tr("Paid invoices", "فواتير مدفوعة"), String.format("%02d", count(rows, "Paid")), I18n.money(paid) + " " + tr("collected", "محصّل"), Icons.CHECK, false),
                statCard(tr("Unpaid invoices", "فواتير غير مدفوعة"), String.format("%02d", count(rows, "Unpaid")), I18n.money(unpaid) + " " + tr("outstanding", "مستحق"), Icons.CLOCK, false),
                statCard(tr("Refunded invoices", "فواتير مستردة"), String.format("%02d", count(rows, "Refunded")), I18n.money(ref) + " " + tr("returned", "مُرجع"), Icons.UNDO, false));
            selected.retainAll(rows.stream().map(r -> str(r.get("invoice_id"))).toList());
            updateSel();
            applyFilter();
        }, e -> toast(dbError(e), true));
    }

    private static BigDecimal sum(List<Map<String, Object>> rows, String st) {
        BigDecimal t = BigDecimal.ZERO;
        for (Map<String, Object> r : rows) if (st.equals(r.get("status"))) t = t.add(dec(r.get("amount")));
        return t;
    }
    private static long count(List<Map<String, Object>> rows, String st) {
        return rows.stream().filter(r -> st.equals(r.get("status"))).count();
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        autoHeight(table, filtered, 58);
        table.setItems(filtered);
        table.setPlaceholder(new Label(tr("No invoices found", "لا توجد فواتير")));
        table.getColumns().addAll(
            nodeCol("", r -> {
                String id = str(r.get("invoice_id"));
                CheckBox cb = new CheckBox();
                cb.setSelected(selected.contains(id));
                cb.setOnAction(e -> { if (cb.isSelected()) selected.add(id); else selected.remove(id); updateSel(); });
                return cb;
            }),
            textCol(tr("Invoice ID", "رقم الفاتورة"), r -> str(r.get("invoice_id"))),
            nodeCol(tr("Client / Company Name", "العميل / الشركة"), r -> twoLines(str(r.get("client")), I18n.val(str(r.get("kind"))) + " · " + I18n.val(str(r.get("sub"))))),
            textCol(tr("Reservation ID", "رقم الحجز"), r -> str(r.get("res_ref"))),
            textCol(tr("Total Amount (EGP)", "الإجمالي (جنيه)"), r -> String.format("%,.2f", dec(r.get("amount")))),
            textCol(tr("Payment Method", "طريقة الدفع"), r -> I18n.val(str(r.get("method")))),
            nodeCol(tr("Status", "الحالة"), r -> pill(str(r.get("status")))),
            nodeCol(tr("Actions", "الإجراءات"), r -> {
                Hyperlink view = new Hyperlink(tr("View", "عرض"));
                view.setOnAction(e -> showInvoice(r));
                Button refund = button(Icons.UNDO, tr("Refund", "استرداد"), "btn-link", () -> refund(r));
                refund.setDisable(!"Paid".equals(r.get("status")));
                HBox h = new HBox(8, view, iconButton(Icons.PRINT, "icon-plain", tr("Print", "طباعة"), () -> showInvoice(r)), refund);
                h.setAlignment(Pos.CENTER_LEFT);
                return h;
            }));
        table.getColumns().get(0).setMaxWidth(46);
        table.getColumns().get(0).setMinWidth(46);
    }

    private void refund(Map<String, Object> r) {
        if (!confirm(tr("Refund invoice?", "استرداد الفاتورة؟"),
            tr("The amount of invoice " + r.get("invoice_id") + " will be marked as refunded.", "سيتم تحديد مبلغ الفاتورة " + r.get("invoice_id") + " كمسترد."),
            tr("Refund", "استرداد"))) return;
        Object id = r.get("invoice_id");
        async(() -> Dao.update("UPDATE invoices SET status = 'Refunded' WHERE invoice_id = ?", id), n -> {
            toast(tr("Invoice refunded.", "تم استرداد الفاتورة."), false);
            load();
        }, e -> toast(dbError(e), true));
    }

    // ================= process payment =================
    private void payDialog() {
        List<Map<String, Object>> unpaid = data.stream().filter(r -> "Unpaid".equals(r.get("status"))).toList();
        if (unpaid.isEmpty()) { toast(tr("No unpaid invoices.", "لا توجد فواتير غير مدفوعة."), true); return; }
        ComboBox<Item> inv = new ComboBox<>();
        for (Map<String, Object> r : unpaid) inv.getItems().add(new Item(r.get("invoice_id"), r.get("invoice_id") + " · " + r.get("client"), r));
        inv.setMaxWidth(Double.MAX_VALUE);
        inv.getStyleClass().add("field-combo");

        ToggleGroup tg = new ToggleGroup();
        String[] keys = {"Credit Card", "Cash", "Vodafone Cash/Wallet"};
        String[] icons = {Icons.CARD, Icons.WALLET, Icons.BELL};
        HBox methods = new HBox(10);
        for (int i = 0; i < 3; i++) {
            ToggleButton b = new ToggleButton(I18n.val(keys[i]), Icons.of(icons[i], 0.7));
            b.setToggleGroup(tg);
            b.setUserData(keys[i]);
            b.getStyleClass().add("method-btn");
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
            methods.getChildren().add(b);
        }
        tg.selectToggle(tg.getToggles().get(0));
        tg.selectedToggleProperty().addListener((o, a, b) -> { if (b == null) a.setSelected(true); });

        TextField holder = new TextField(), card = new TextField(), exp = new TextField(), cvv = new PasswordField();
        card.setPromptText("•••• •••• •••• 4821");
        exp.setPromptText("MM / YY");
        cvv.setPromptText("•••");
        for (TextField t : List.of(holder, card, exp, cvv)) t.getStyleClass().add("field");
        TextField amount = new TextField();
        amount.setEditable(false);
        amount.getStyleClass().add("field");
        GridPane cg = new GridPane();
        cg.setHgap(12);
        cg.setVgap(12);
        for (int i = 0; i < 3; i++) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(33.3); cg.getColumnConstraints().add(c); }
        add(cg, field(tr("Cardholder name", "اسم حامل البطاقة"), holder, false), 0, 0, 3);
        add(cg, field(tr("Card number", "رقم البطاقة"), card, false), 0, 1, 3);
        add(cg, field(tr("Expiry date", "تاريخ الانتهاء"), exp, false), 0, 2, 1);
        add(cg, field("CVV", cvv, false), 1, 2, 1);
        add(cg, field(tr("Amount (EGP)", "المبلغ (جنيه)"), amount, false), 2, 2, 1);
        Label cashNote = lbl(tr("Collect the amount at the front desk and confirm below.", "استلم المبلغ من الاستقبال ثم أكّد أدناه."), "note-box");
        cashNote.setWrapText(true);
        Label err = lbl("", "error-label");
        Label secure = lbl("🔒  " + tr("Encrypted processing. Full card details are never stored.", "معالجة مشفّرة. لا تُخزَّن بيانات البطاقة كاملة أبدًا."), "ok-text");
        secure.setText(tr("Encrypted processing. Full card details are never stored.", "معالجة مشفّرة. لا تُخزَّن بيانات البطاقة كاملة أبدًا."));
        VBox left = new VBox(14, lbl(tr("Invoice & payer", "الفاتورة والدافع"), "card-title"),
            field(tr("Select invoice", "اختر الفاتورة"), inv, false), lbl(tr("Payment method", "طريقة الدفع"), "card-title"), methods, cg, cashNote, err, secure);
        left.setPadding(new Insets(20, 24, 20, 24));
        HBox.setHgrow(left, Priority.ALWAYS);

        Label payFor = lbl("", "done-name"), invId = lbl("", "muted"), subL = lbl("", "kv-val"), vatL = lbl("", "kv-val"), totL = lbl("", "money-big");
        VBox summary = new VBox(8, lbl(tr("Payment summary", "ملخص الدفع"), "card-title"), lbl(tr("PAYING FOR", "الدفع لصالح"), "cell-small"), payFor, invId, sep(),
            labelRow(tr("Subtotal", "المجموع الفرعي"), subL), labelRow(tr("VAT (14%)", "ضريبة القيمة المضافة (14%)"), vatL),
            kv(tr("Previously paid", "المدفوع سابقًا"), I18n.money(BigDecimal.ZERO), false), sep(), lbl(tr("Total payment", "إجمالي الدفعة"), "cell-small"), totL,
            lbl(tr("Remaining balance after payment: EGP 0.00", "المتبقي بعد الدفع: 0.00 جنيه"), "muted"),
            lbl(tr("Receipt ready on completion — the invoice will be marked Paid.", "الإيصال جاهز عند الإتمام — ستُحدَّد الفاتورة كمدفوعة."), "note-box"));
        summary.getStyleClass().add("pay-summary");
        summary.setPrefWidth(320);
        summary.setPadding(new Insets(20, 24, 20, 24));

        Runnable refresh = () -> {
            Item it = inv.getValue();
            if (it == null) return;
            @SuppressWarnings("unchecked") Map<String, Object> r = (Map<String, Object>) it.data();
            BigDecimal amt = dec(r.get("amount")), sub = amt.divide(VAT, 2, RoundingMode.HALF_UP);
            payFor.setText(str(r.get("client")));
            invId.setText(str(r.get("invoice_id")));
            subL.setText(I18n.money(sub));
            vatL.setText(I18n.money(amt.subtract(sub)));
            totL.setText(I18n.money(amt));
            amount.setText(String.format("%,.2f", amt));
            holder.setText(str(r.get("client")).toUpperCase());
        };
        inv.valueProperty().addListener((o, a, b) -> refresh.run());
        inv.getSelectionModel().selectFirst();
        Runnable cardVis = () -> {
            boolean c = "Credit Card".equals(tg.getSelectedToggle().getUserData());
            cg.setVisible(c); cg.setManaged(c); secure.setVisible(c); secure.setManaged(c); cashNote.setVisible(!c); cashNote.setManaged(!c);
        };
        tg.selectedToggleProperty().addListener((o, a, b) -> cardVis.run());
        cardVis.run();

        HBox content = new HBox(left, summary);
        content.setPrefWidth(860);
        boolean ok = form(tr("Process new payment", "معالجة دفعة جديدة"), tr("Settle an outstanding invoice securely.", "سدِّد فاتورة مستحقة بأمان."),
            content, tr("Process payment", "معالجة الدفع"), "btn-gold", () -> {
                if ("Credit Card".equals(tg.getSelectedToggle().getUserData())) {
                    if (holder.getText().isBlank()) { err.setText(tr("Required: Cardholder name", "مطلوب: اسم حامل البطاقة")); return false; }
                    if (!card.getText().replaceAll("\\s", "").matches("\\d{12,19}")) { err.setText(tr("Enter a valid card number.", "أدخل رقم بطاقة صحيحًا.")); return false; }
                    if (!exp.getText().trim().matches("\\d{2}\\s?/\\s?\\d{2}")) { err.setText(tr("Expiry must look like 08 / 28.", "يجب أن يكون الانتهاء بصيغة 08 / 28.")); return false; }
                    if (!cvv.getText().trim().matches("\\d{3,4}")) { err.setText(tr("Enter a valid CVV.", "أدخل رمز CVV صحيحًا.")); return false; }
                }
                return inv.getValue() != null;
            });
        if (!ok) return;
        Object id = inv.getValue().id(), m = tg.getSelectedToggle().getUserData();
        async(() -> Dao.update("UPDATE invoices SET status = 'Paid', method = ?, issue_date = issue_date WHERE invoice_id = ?", m, id), n -> {
            toast(tr("Payment processed. Invoice marked Paid.", "تمت معالجة الدفع. الفاتورة مدفوعة."), false);
            load();
        }, e -> toast(dbError(e), true));
    }

    private static HBox labelRow(String k, Label v) {
        HBox h = new HBox(lbl(k, "kv-key"), sp(), v);
        h.setPadding(new Insets(4, 0, 4, 0));
        return h;
    }

    // ================= invoice page =================
    private void showInvoice(Map<String, Object> r) {
        async(() -> Dao.query("SELECT * FROM invoice_lines WHERE invoice_id = ? ORDER BY line_id", r.get("invoice_id")),
            lines -> buildInvoice(r, lines), e -> toast(dbError(e), true));
    }

    private void buildInvoice(Map<String, Object> r, List<Map<String, Object>> lines) {
        BigDecimal amt = dec(r.get("amount")), sub = BigDecimal.ZERO;
        boolean paid = "Paid".equals(r.get("status"));
        GridPane lt = new GridPane();
        lt.setHgap(0);
        lt.setVgap(0);
        ColumnConstraints c0 = new ColumnConstraints(), c1 = new ColumnConstraints(), c2 = new ColumnConstraints(), c3 = new ColumnConstraints();
        c0.setPercentWidth(46); c1.setPercentWidth(14); c2.setPercentWidth(20); c3.setPercentWidth(20);
        lt.getColumnConstraints().addAll(c0, c1, c2, c3);
        String[] hd = {tr("Description", "الوصف"), tr("Qty", "الكمية"), tr("Rate (EGP)", "السعر (جنيه)"), tr("Amount (EGP)", "المبلغ (جنيه)")};
        for (int i = 0; i < 4; i++) {
            Label h = lbl(hd[i], "inv-head");
            h.setMaxWidth(Double.MAX_VALUE);
            if (i > 0) h.setAlignment(Pos.CENTER_RIGHT);
            lt.add(h, i, 0);
        }
        if (lines.isEmpty()) {
            Map<String, Object> d = new java.util.HashMap<>();
            d.put("description", "Guest".equals(r.get("kind")) ? tr("Stay & services", "الإقامة والخدمات") : tr("Supplies & services", "توريدات وخدمات"));
            d.put("sub", r.get("sub"));
            d.put("qty", 1);
            d.put("rate", amt.divide(VAT, 2, RoundingMode.HALF_UP));
            lines = List.of(d);
        }
        int row = 1;
        for (Map<String, Object> l : lines) {
            BigDecimal rate = dec(l.get("rate")), qty = BigDecimal.valueOf(num(l.get("qty"))), line = rate.multiply(qty);
            sub = sub.add(line);
            VBox desc = new VBox(2, lbl(str(l.get("description")), "cell-main"), lbl(str(l.get("sub")), "cell-small"));
            desc.setPadding(new Insets(10, 12, 10, 12));
            lt.add(desc, 0, row);
            lt.add(right(String.valueOf(num(l.get("qty")))), 1, row);
            lt.add(right(String.format("%,.2f", rate)), 2, row);
            lt.add(right(String.format("%,.2f", line)), 3, row);
            row++;
        }
        BigDecimal vat = sub.multiply(new BigDecimal("0.14")).setScale(2, RoundingMode.HALF_UP), total = sub.add(vat);

        Label logo = lbl("G", "logo-letter-small");
        StackPane mark = new StackPane(logo);
        mark.getStyleClass().add("inv-mark");
        VBox brand = new VBox(0, lbl("GrandStay", "inv-brand"), lbl("HOTEL MANAGEMENT", "inv-brand-sub"));
        VBox titleR = new VBox(2, lbl(tr("INVOICE", "فاتورة"), "inv-title"), lbl(str(r.get("invoice_id")), "muted"));
        titleR.setAlignment(Pos.TOP_RIGHT);
        HBox top = new HBox(12, mark, brand, sp(), titleR);
        top.getStyleClass().add("inv-top");

        GridPane meta = new GridPane();
        meta.setHgap(30);
        meta.setVgap(10);
        meta.add(new VBox(3, lbl(tr("BILL TO", "فاتورة إلى"), "cell-small"), lbl(str(r.get("client")), "done-name"),
            lbl(str(r.get("client")).toLowerCase().replaceAll("[^a-z]+", ".") + "@email.com", "muted")), 0, 0, 1, 2);
        meta.add(meta(tr("ISSUE DATE", "تاريخ الإصدار"), I18n.date(date(r.get("issue_date")))), 1, 0);
        meta.add(meta(tr("RESERVATION", "الحجز"), str(r.get("res_ref"))), 2, 0);
        meta.add(meta(tr("DUE DATE", "تاريخ الاستحقاق"), I18n.date(date(r.get("issue_date")))), 1, 1);

        VBox payBox = new VBox(6, lbl(tr("PAYMENT DETAILS", "تفاصيل الدفع"), "cell-small"), lbl(I18n.val(str(r.get("method"))), "cell-main"),
            lbl(paid ? "✓ " + tr("Payment received in full", "تم استلام الدفعة كاملة") : "● " + tr("Awaiting payment", "بانتظار الدفع"), paid ? "ok-text" : "warn-text"));
        VBox totals = new VBox(4, kv(tr("Subtotal", "المجموع الفرعي"), String.format("%,.2f", sub), false), kv(tr("VAT (14%)", "ضريبة القيمة المضافة (14%)"), String.format("%,.2f", vat), false),
            kv(tr("Total (EGP)", "الإجمالي (جنيه)"), String.format("%,.2f", total), true),
            kv(tr("Balance due", "المتبقي"), paid ? "EGP 0.00" : I18n.money(amt), false));
        HBox bottom = new HBox(30, payBox, sp(), totals);
        totals.setPrefWidth(300);

        VBox doc = new VBox(18, top, meta, lt, bottom, sep(),
            lbl(tr("Thank you for choosing GrandStay.  GrandStay Cairo · 12 Nile Corniche, Garden City, Cairo, Egypt · billing@grandstay.com",
                "شكرًا لاختياركم جراند ستاي.  جراند ستاي القاهرة · 12 كورنيش النيل، جاردن سيتي، القاهرة · billing@grandstay.com"), "muted"));
        doc.getStyleClass().add("inv-doc");
        doc.setStyle("-fx-background-color: white;");

        VBox totalCard = new VBox(8, lbl(tr("Invoice total", "إجمالي الفاتورة"), "dark-small"), lbl(I18n.money(total), "dark-big"), new HBox(10, pill(str(r.get("status"))),
            lbl(paid ? tr("No outstanding balance", "لا يوجد رصيد مستحق") : tr("Outstanding balance", "رصيد مستحق"), "dark-small")));
        totalCard.getStyleClass().add("dark-card");
        VBox info = card(tr("Invoice information", "معلومات الفاتورة"), labelled(tr("Client / Company", "العميل / الشركة"), str(r.get("client"))),
            labelled(tr("Reservation reference", "مرجع الحجز"), str(r.get("res_ref"))), labelled(tr("Payment method", "طريقة الدفع"), I18n.val(str(r.get("method")))),
            labelled(tr("Created by", "أنشأها"), Session.get().displayName(I18n.isArabic())));
        Label printNote = lbl(tr("Ready for printing — A4 portrait, 1 page. Only the invoice document is printed.", "جاهزة للطباعة — A4 طولي، صفحة واحدة. تُطبع وثيقة الفاتورة فقط."), "note-box");
        printNote.setWrapText(true);
        VBox right = new VBox(18, totalCard, info, printNote);
        right.setPrefWidth(320);
        HBox cols = new HBox(22, doc, right);
        HBox.setHgrow(doc, Priority.ALWAYS);

        Hyperlink back = new Hyperlink((I18n.isArabic() ? "→ " : "← ") + tr("Back to all invoices", "العودة لكل الفواتير"));
        back.setOnAction(e -> showOverview());
        HBox title = new HBox(12, lbl(tr("Invoice ", "فاتورة ") + r.get("invoice_id"), "page-h1"), pill(str(r.get("status"))));
        title.setAlignment(Pos.CENTER_LEFT);
        HBox head = new HBox(16, title, sp(), button(Icons.DOWNLOAD, tr("Export PDF", "تصدير PDF"), "btn-outline", () -> print(doc)),
            button(Icons.PRINT, tr("Print Invoice", "طباعة الفاتورة"), "btn-gold", () -> print(doc)));
        head.setAlignment(Pos.CENTER_LEFT);
        getChildren().setAll(back, head, cols);
        Anim.fadeUp(this, 0);
    }

    private static Label right(String t) {
        Label l = lbl(t, "cell-main");
        l.setMaxWidth(Double.MAX_VALUE);
        l.setAlignment(Pos.CENTER_RIGHT);
        l.setPadding(new Insets(10, 12, 10, 12));
        return l;
    }

    private static Node meta(String k, String v) { return new VBox(3, lbl(k, "cell-small"), lbl(v, "cell-main")); }
    private static Node labelled(String k, String v) { return new VBox(3, lbl(k, "cell-small"), lbl(v, "cell-main")); }
}
