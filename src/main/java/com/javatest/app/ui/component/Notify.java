package com.javatest.app.ui.component;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/**
 * Thin wrapper around Vaadin {@link Notification} for consistent toasts.
 * Uses Lumo's stock variants (clean, well-designed) — no custom card background,
 * which previously fought the variant styling.
 */
public final class Notify {

    private Notify() {}

    public static void success(String message) {
        show(message, 3000, NotificationVariant.LUMO_SUCCESS);
    }

    public static void error(String message) {
        show(message, 4000, NotificationVariant.LUMO_ERROR);
    }

    public static void info(String message) {
        show(message, 3000, NotificationVariant.LUMO_CONTRAST);
    }

    private static void show(String message, int durationMs, NotificationVariant variant) {
        Notification n = new Notification(message);
        n.setDuration(durationMs);
        n.setPosition(Notification.Position.BOTTOM_END);
        n.addThemeVariants(variant);
        n.open();
    }
}
