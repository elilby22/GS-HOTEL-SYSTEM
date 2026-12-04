package com.grandstay.service;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Opens WhatsApp with a ready message (wa.me click-to-send). Nothing is sent automatically:
 * WhatsApp opens with the text already typed and the admin presses Send.
 */
public final class WhatsAppService {
    private WhatsAppService() { }

    /**
     * Turns what people type into the number wa.me expects.
     * 01012345678 -> 201012345678, +20 101 234 5678 -> 201012345678, 00201012345678 -> 201012345678.
     * Returns null when there is no usable number.
     */
    public static String normalize(String raw) {
        if (raw == null) return null;
        String d = raw.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return null;
        if (d.startsWith("00")) d = d.substring(2);                 // 0020... -> 20...
        if (!d.startsWith("20")) {
            if (d.startsWith("0")) d = "20" + d.substring(1);       // 01x... -> 201x...
            else if (d.length() == 10 && d.startsWith("1")) d = "20" + d;   // 1x... -> 201x...
        }
        return (d.length() < 10 || d.length() > 15) ? null : d;
    }

    /** The click-to-send link with the message already filled in. */
    public static String link(String phone, String text) {
        String t = URLEncoder.encode(text == null ? "" : text, StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + phone + "?text=" + t;
    }

    /**
     * Opens the link in the computer's default browser (which then hands it to WhatsApp Web or the app).
     * Returns false when there is no browser to open it with, or when the system refuses - the caller
     * then shows the number and the message so it can still be sent by hand.
     */
    public static boolean open(String phone, String text) {
        if (phone == null) return false;
        try {
            if (!Desktop.isDesktopSupported()) return false;
            Desktop desktop = Desktop.getDesktop();
            if (!desktop.isSupported(Desktop.Action.BROWSE)) return false;
            desktop.browse(new URI(link(phone, text)));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
