package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.MonthlyFigure;

import java.util.List;

/**
 * Monthly income-versus-expense bar chart built from plain HTML elements (no paid chart component needed).
 * All scale calculations live in {@link KosPresenter}; this class only lays out the elements.
 */
final class KosBarChart extends Div {

    private final KosPresenter presenter;

    KosBarChart(KosPresenter presenter) {
        this.presenter = presenter;
        addClassName("kos-chart");
    }

    /**
     * Redraws the chart.
     *
     * @param months twelve monthly figures
     */
    void update(List<MonthlyFigure> months) {
        removeAll();
        long max = 0;
        for (MonthlyFigure figure : months) {
            max = Math.max(max, Math.max(figure.income(), figure.expense()));
        }
        long ceiling = presenter.chartCeiling(max);

        Div axis = new Div();
        axis.addClassName("kos-chart-axis");
        for (Long tick : presenter.axisTicks(ceiling)) {
            axis.add(new Span(presenter.formatCompact(tick)));
        }

        Div plot = new Div();
        plot.addClassName("kos-chart-plot");
        for (MonthlyFigure figure : months) {
            Div bars = new Div();
            bars.addClassName("kos-chart-bars");
            bars.add(
                    createBar("income", "Pemasukan", figure.income(), ceiling),
                    createBar("expense", "Pengeluaran", figure.expense(), ceiling)
            );
            Span label = new Span(presenter.monthShort(figure.month()));
            label.addClassName("kos-chart-label");
            Div column = new Div();
            column.addClassName("kos-chart-col");
            column.add(bars, label);
            plot.add(column);
        }
        add(axis, plot);
    }

    private Div createBar(String kind, String name, long value, long ceiling) {
        Div bar = new Div();
        bar.addClassName("kos-bar");
        bar.addClassName(kind);
        bar.getStyle().set("height", presenter.barPercent(value, ceiling) + "%");
        bar.getElement().setAttribute("title", name + ": " + presenter.formatRupiah(value));
        return bar;
    }
}
