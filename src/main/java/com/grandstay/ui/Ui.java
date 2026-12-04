package com.grandstay.ui;

import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Callback;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** Shared building blocks for the department screens (cards, tables, dialogs, toasts). */
public final class Ui {
    public static Stage stage;

    /** A combo-box entry: id + label (+ any extra data). */
    public record Item(Object id, String label, Object data) {
        public Item(Object id, String label) { this(id, label, null); }
        @Override public String toString() { return label; }
    }

    private Ui() { }

    private static String css() { return Ui.class.getResource("/css/grandstay.css").toExternalForm(); }

    // ---------- values from database rows ----------
    public static LocalDate date(Object o) {
        if (o == null) return null;
        if (o instanceof java.sql.Date d) return d.toLocalDate();
        if (o instanceof LocalDate l) return l;
        if (o instanceof java.sql.Timestamp t) return t.toLocalDateTime().toLocalDate();
        return LocalDate.parse(o.toString().substring(0, 10));
    }
    public static BigDecimal dec(Object o) {
        if (o == null) return BigDecimal.ZERO;
        return o instanceof BigDecimal b ? b : new BigDecimal(o.toString());
    }
    public static int num(Object o) { return o == null ? 0 : ((Number) o).intValue(); }
    public static String str(Object o) { return o == null ? "" : o.toString(); }

    // ---------- small widgets ----------
    public static Label lbl(String text, String... styles) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styles);
        return l;
    }

    public static Label pill(String key) {
        String c = switch (key == null ? "" : key) {
            case "Confirmed", "Paid", "Checked-in", "ready", "checked", "Available", "Completed", "Done", "Resolved", "Served" -> "pill-ok";
            case "Pending", "Unpaid", "notready", "deposit", "due", "Reserved", "Cleaning", "Booked", "Open", "In Progress", "Preparing" -> "pill-warn";
            case "Refunded", "Overdue", "Maintenance", "Urgent", "High" -> "pill-bad";
            default -> "pill-mute";
        };
        Label l = new Label(I18n.val(key));
        l.getStyleClass().addAll("pill", c);
        return l;
    }

    public static Button button(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add(style);
        if (action != null) b.setOnAction(e -> action.run());
        return b;
    }

    public static Button button(String iconPath, String text, String style, Runnable action) {
        Button b = button(text, style, action);
        b.setGraphic(Icons.of(iconPath, 0.7));
        b.setGraphicTextGap(8);
        return b;
    }

    public static Button iconButton(String iconPath, String style, String tip, Runnable action) {
        Button b = new Button();
        b.setGraphic(Icons.of(iconPath, 0.65));
        b.getStyleClass().addAll("icon-btn", style);
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    public static HBox statCard(String title, String value, String sub, String iconPath, boolean dark) {
        VBox text = new VBox(4, lbl(title, "stat-title2"), lbl(value, "stat-value2"), lbl(sub == null ? "" : sub, "stat-sub"));
        StackPane icon = new StackPane(Icons.of(iconPath, 0.75));
        icon.getStyleClass().add("stat-icon");
        icon.setMinSize(38, 38);
        icon.setMaxSize(38, 38);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox box = new HBox(text, sp, icon);
        box.getStyleClass().add("stat-card2");
        if (dark) box.getStyleClass().add("dark");
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    public static HBox row(Node... nodes) {
        HBox h = new HBox(16, nodes);
        h.setAlignment(Pos.TOP_LEFT);
        for (Node n : nodes) HBox.setHgrow(n, Priority.ALWAYS);
        return h;
    }

    public static HBox pageHeader(String title, String sub, Node... actions) {
        VBox t = new VBox(4, lbl(title, "page-h1"), lbl(sub == null ? "" : sub, "page-sub"));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox a = new HBox(10, actions);
        a.setAlignment(Pos.CENTER_RIGHT);
        HBox h = new HBox(16, t, sp, a);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static VBox box(Node... children) {
        VBox b = new VBox(0, children);
        b.getStyleClass().add("box");
        return b;
    }

    public static VBox field(String label, Node input, boolean required) {
        VBox v = new VBox(6, lbl(label + (required ? " *" : ""), "field-label"), input);
        if (input instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("clear-scroll");
        return sp;
    }

    public static VBox card(String title, Node... body) {
        VBox v = new VBox(8);
        v.getStyleClass().add("box-pad");
        if (title != null) v.getChildren().add(lbl(title, "card-title"));
        v.getChildren().addAll(body);
        return v;
    }

    /** Label on the left, value on the right (summary rows). */
    public static HBox kv(String k, String v, boolean total) {
        Label a = lbl(k, total ? "kv-total" : "kv-key"), b = lbl(v, total ? "kv-total" : "kv-val");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox h = new HBox(a, sp, b);
        h.setPadding(new Insets(4, 0, 4, 0));
        return h;
    }

    public static Separator sep() { return new Separator(); }

    /** Two equal columns for forms. Use add(grid, node, col, row, span). */
    public static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(14);
        g.setPadding(new Insets(18, 22, 14, 22));
        g.setPrefWidth(660);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(50);
            c.setHgrow(Priority.ALWAYS);
            g.getColumnConstraints().add(c);
        }
        return g;
    }

    public static void add(GridPane g, Node n, int col, int row, int span) {
        g.add(n, col, row, span, 1);
        GridPane.setFillWidth(n, true);
    }

    /** Combo box that shows translated values (database keeps the English text). */
    public static ComboBox<String> choice(java.util.List<String> values, String selected) {
        ComboBox<String> cb = new ComboBox<>(javafx.collections.FXCollections.observableArrayList(values));
        cb.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(String v) { return v == null ? "" : (v.isEmpty() ? I18n.tr("All", "الكل") : I18n.val(v)); }
            @Override public String fromString(String s) { return s; }
        });
        cb.setMaxWidth(Double.MAX_VALUE);
        cb.getStyleClass().add("field-combo");
        if (selected != null) cb.setValue(selected);
        return cb;
    }

    // ---------- tables ----------
    public static <T> TableColumn<T, String> textCol(String title, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(d -> new SimpleStringProperty(f.apply(d.getValue())));
        c.setPrefWidth(104);
        c.setMinWidth(72);          // below this the cell text turns into "..." but stays readable
        return c;
    }

    public static <T> TableColumn<T, Node> nodeCol(String title, Function<T, Node> f) {
        TableColumn<T, Node> c = new TableColumn<>(title);
        c.setCellValueFactory(d -> new SimpleObjectProperty<>(f.apply(d.getValue())));
        c.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Node n, boolean empty) {
                super.updateItem(n, empty);
                setText(null);
                setGraphic(empty ? null : n);
            }
        });
        c.setSortable(false);
        c.setPrefWidth(128);
        c.setMinWidth(128);         // wide enough for a status pill or three action icons, never squeezed
        return c;
    }

    /** Two lines: bold main text + small grey text. */
    public static Node twoLines(String main, String small) {
        return new VBox(2, lbl(main, "cell-main"), lbl(small, "cell-small"));
    }

    /** Table that grows with its rows (so the page scrolls instead of the table). */
    public static void autoHeight(TableView<?> t, ObservableList<?> items, double row) {
        t.setFixedCellSize(row);
        // when the table has to scroll sideways the bar takes a slice of the height, so the last row stays whole
        DoubleBinding bar = Bindings.createDoubleBinding(
            () -> t.getColumnResizePolicy() == TableView.UNCONSTRAINED_RESIZE_POLICY ? 18d : 0d,
            t.columnResizePolicyProperty());
        t.prefHeightProperty().bind(Bindings.max(3, Bindings.size(items)).multiply(row).add(row + 8).add(bar));
        t.minHeightProperty().bind(t.prefHeightProperty());
        t.maxHeightProperty().bind(t.prefHeightProperty());
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.widthProperty().addListener((o, a, b) -> fitColumns(t));
        javafx.application.Platform.runLater(() -> fitColumns(t));
    }

    /**
     * Fit the columns to the table. While they all fit, stretch them across the width (nothing to scroll).
     * Once the window is too narrow for their minimum widths, scroll sideways instead of hiding the last
     * column - that is what used to cut off the action icons.
     */
    private static void fitColumns(TableView<?> t) {
        if (t.getColumns().isEmpty() || t.getWidth() <= 0) return;
        double need = 0;
        for (TableColumn<?, ?> c : t.getColumns()) need += c.getMinWidth();
        boolean tooNarrow = need > t.getWidth() - 2;
        Callback<TableView.ResizeFeatures, Boolean> policy = tooNarrow
                ? TableView.UNCONSTRAINED_RESIZE_POLICY
                : TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN;
        if (t.getColumnResizePolicy() != policy) t.setColumnResizePolicy(policy);
    }

    // ---------- background work, toast, print ----------
    public static <T> void async(Callable<T> job, Consumer<T> ok, Consumer<Throwable> fail) {
        Task<T> t = new Task<>() {
            @Override protected T call() throws Exception { return job.call(); }
        };
        t.setOnSucceeded(e -> ok.accept(t.getValue()));
        t.setOnFailed(e -> {
            if (fail != null) fail.accept(t.getException());
            else toast(I18n.tr("Error: ", "خطأ: ") + t.getException().getMessage(), true);
        });
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    /**
     * Live sync between devices: every few seconds read a cheap "fingerprint" of the data from MySQL (off the UI thread)
     * and call reload only when it changed (someone on another computer added / edited / deleted something).
     * Stops by itself when the screen is closed. Errors are ignored (the next tick tries again).
     */
    public static void autoRefresh(Node screen, Callable<Object> fingerprint, Runnable reload, int seconds) {
        final Object[] last = {null};
        final boolean[] busy = {false};
        javafx.animation.Timeline t = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
            javafx.util.Duration.seconds(seconds), e -> {
                if (busy[0]) return;
                busy[0] = true;
                async(fingerprint, fp -> {
                    busy[0] = false;
                    if (last[0] != null && !last[0].equals(fp)) reload.run();
                    last[0] = fp;
                }, err -> busy[0] = false);
            }));
        t.setCycleCount(javafx.animation.Animation.INDEFINITE);
        screen.sceneProperty().addListener((o, a, sc) -> { if (sc == null) t.stop(); else t.play(); });
        if (screen.getScene() != null) t.play();
    }

    public static void toast(String msg, boolean error) {
        if (stage == null) return;
        Label l = new Label(msg);
        l.getStyleClass().addAll("toast2", error ? "toast-bad" : "toast-ok");
        l.getStylesheets().add(css());
        l.setNodeOrientation(I18n.orientation());
        Popup p = new Popup();
        p.getContent().add(l);
        p.show(stage, stage.getX() + stage.getWidth() / 2 - 170, stage.getY() + stage.getHeight() - 120);
        PauseTransition d = new PauseTransition(Duration.seconds(2.6));
        d.setOnFinished(e -> p.hide());
        d.play();
    }

    public static void print(Node node) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) { toast(I18n.tr("No printer available.", "لا توجد طابعة متاحة."), true); return; }
        if (job.showPrintDialog(stage) && job.printPage(node)) {
            job.endJob();
            toast(I18n.tr("Sent to printer.", "تم الإرسال للطباعة."), false);
        }
    }

    // ---------- dialogs ----------
    private static Dialog<ButtonType> base(String title, String sub, Node content) {
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(stage);
        d.setTitle(title);
        DialogPane p = d.getDialogPane();
        p.getStylesheets().add(css());
        p.getStyleClass().add(I18n.isArabic() ? "ar" : "en");
        p.setNodeOrientation(I18n.orientation());
        if (title != null && !title.isEmpty()) {
            VBox head = new VBox(2, lbl(title, "dlg-title"));
            if (sub != null && !sub.isEmpty()) head.getChildren().add(lbl(sub, "dlg-sub"));
            head.getStyleClass().add("dlg-head");
            p.setHeader(head);
        }
        p.setContent(content);
        return d;
    }

    /** Form dialog: returns true when the primary button was pressed and the validator accepted. */
    public static boolean form(String title, String sub, Node content, String okText, String okStyle, BooleanSupplier validator) {
        Dialog<ButtonType> d = base(title, sub, content);
        ButtonType cancel = new ButtonType(I18n.tr("Cancel", "إلغاء"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(cancel, ok);
        Button b = (Button) d.getDialogPane().lookupButton(ok);
        b.getStyleClass().add(okStyle);
        ((Button) d.getDialogPane().lookupButton(cancel)).getStyleClass().add("btn-outline");
        b.addEventFilter(ActionEvent.ACTION, e -> { if (validator != null && !validator.getAsBoolean()) e.consume(); });
        return d.showAndWait().filter(x -> x == ok).isPresent();
    }

    /** Read-only dialog with a Close button and an optional second action. */
    public static void info(String title, String sub, Node content, String actionText, Runnable action) {
        Dialog<ButtonType> d = base(title, sub, content);
        ButtonType close = new ButtonType(I18n.tr("Close", "إغلاق"), ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().add(close);
        ((Button) d.getDialogPane().lookupButton(close)).getStyleClass().add("btn-outline");
        ButtonType act = null;
        if (actionText != null) {
            act = new ButtonType(actionText, ButtonBar.ButtonData.OK_DONE);
            d.getDialogPane().getButtonTypes().add(act);
            ((Button) d.getDialogPane().lookupButton(act)).getStyleClass().add("btn-navy");
        }
        ButtonType res = d.showAndWait().orElse(close);
        if (act != null && res == act && action != null) action.run();
    }

    public static boolean confirm(String title, String message, String okText) {
        Label m = lbl(message, "dlg-msg");
        m.setWrapText(true);
        m.setPrefWidth(380);
        return form(title, null, new VBox(10, m), okText, "btn-red", null);
    }

    public static String dbError(Throwable t) {
        return I18n.tr("Database error: ", "خطأ في قاعدة البيانات: ") + t.getMessage();
    }
}
