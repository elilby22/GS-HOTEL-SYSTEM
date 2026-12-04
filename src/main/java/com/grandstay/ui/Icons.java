package com.grandstay.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Line icons drawn from SVG path data (24x24 grid). Colour comes from the ".icon" CSS class. */
public final class Icons {
    public static final String HOME  = "M3 12l9-8 9 8M5 10v10h14V10";
    public static final String LOGOUT = "M9 4H5v16h4M16 8l4 4-4 4M20 12H9";
    public static final String BELL  = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4";
    public static final String SEARCH = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM21 21l-5-5";
    public static final String GLOBE = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18";

    public static final String EYE = "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z";
    public static final String EYE_OFF = "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM4 4l16 16";
    public static final String PEN = "M4 20h4L19 9l-4-4L4 16zM14 6l4 4";
    public static final String TRASH = "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6";
    public static final String PLUS = "M12 5v14M5 12h14";
    public static final String CHECK = "M5 13l4 4L19 7";
    public static final String CLOCK = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2";
    public static final String WALLET = "M3 7h16a2 2 0 0 1 2 2v9H3zM3 7V5h14M16 13h2";
    public static final String PRINT = "M6 9V3h12v6M6 18H4v-7h16v7h-2M6 14h12v7H6z";
    public static final String DOWNLOAD = "M12 3v12M7 10l5 5 5-5M4 21h16";
    public static final String KEY = "M15 3a5 5 0 1 0 0 10 5 5 0 0 0 0-10zM11 12l-8 8M6 17l2 2";
    public static final String SHIELD = "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6zM9 12l2 2 4-4";
    public static final String UNDO = "M4 12a8 8 0 1 1 3 6M4 12V6M4 12h6";
    public static final String NEXT = "M5 12h14M13 6l6 6-6 6";
    public static final String BACK = "M19 12H5M11 6l-6 6 6 6";
    public static final String LOCK = "M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4";
    public static final String INFO = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v5M12 8h.01";
    public static final String CAL = "M3 5h18v16H3zM3 10h18M8 3v4M16 3v4";
    public static final String CARD = "M2 5h20v14H2zM2 10h20M6 15h4";
    public static final String EXIT = "M9 4H5v16h4M16 8l4 4-4 4M20 12H9";

    public static final String CHAT = "M21 11.5a8 8 0 0 1-11.6 7.1L4 20l1.4-4.3A8 8 0 1 1 21 11.5zM9 11h.01M12.5 11h.01M16 11h.01";

    public static final String GUEST = "M4 21c0-4 4-6 8-6s8 2 8 6M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8z";

    private Icons() { }

    public static Node of(String path, double scale) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        p.setFill(Color.TRANSPARENT);
        p.setStrokeWidth(1.7);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        p.setScaleX(scale);
        p.setScaleY(scale);
        p.getStyleClass().add("icon");
        return new Group(p);
    }
}
