package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;

/**
 * Shared helpers for the boarding-house pages: modal skeleton and notifications.
 */
final class ViewSupport {

    private ViewSupport() {
    }

    /**
     * Creates an empty modal with the standard header (badge + title).
     *
     * @param badgeText small badge text, e.g. "Baru" or "Konfirmasi"
     * @param titleText modal title
     * @param width     CSS width of the modal
     * @return dialog that is not opened yet
     */
    static Dialog createDialog(String badgeText, String titleText, String width) {
        Dialog dialog = new Dialog();
        dialog.addClassName("cashflow-modal");
        dialog.setWidth(width);

        Span badge = new Span(badgeText);
        badge.addClassName("modal-header-badge");
        Span title = new Span(titleText);
        title.addClassName("modal-header-title");
        HorizontalLayout header = new HorizontalLayout(badge, title);
        header.addClassName("cashflow-modal-header");
        dialog.getHeader().add(header);
        return dialog;
    }

    /**
     * Puts a cancel button and a confirm button into the dialog footer.
     *
     * @param dialog  target dialog
     * @param cancel  cancel button
     * @param confirm confirm button
     */
    static void setFooter(Dialog dialog, Button cancel, Button confirm) {
        HorizontalLayout footer = new HorizontalLayout(cancel, confirm);
        footer.addClassName("cashflow-modal-footer");
        dialog.getFooter().add(footer);
    }

    static void showSuccess(String message) {
        Notification.show(message, 3000, Notification.Position.TOP_END)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    static void showError(String message) {
        Notification.show(message, 4000, Notification.Position.TOP_END)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
