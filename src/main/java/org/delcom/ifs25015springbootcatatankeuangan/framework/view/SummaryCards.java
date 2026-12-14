package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/**
 * Small factory for the statistic cards used across pages (same look as the dashboard cards).
 */
final class SummaryCards {

    private SummaryCards() {
    }

    /**
     * Creates a card with a label and a value span.
     *
     * @param labelText  small caption
     * @param valueSpan  span whose text is updated by the caller
     * @param extraClass optional extra CSS class for the value ({@code income}, {@code expense}, {@code balance})
     * @return card component
     */
    static Div create(String labelText, Span valueSpan, String extraClass) {
        Div card = new Div();
        card.addClassName("summary-card");
        Span label = new Span(labelText);
        label.addClassName("summary-card-label");
        valueSpan.addClassName("summary-card-value");
        if (!extraClass.isEmpty()) {
            valueSpan.addClassName(extraClass);
        }
        card.add(label, valueSpan);
        return card;
    }
}
