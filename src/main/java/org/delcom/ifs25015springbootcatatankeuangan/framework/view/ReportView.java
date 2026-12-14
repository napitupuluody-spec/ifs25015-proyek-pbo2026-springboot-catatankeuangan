package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.MonthlyFigure;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Laporan page: income and expense per month for a chosen year, with yearly totals.
 */
@Route(value = "reports", layout = MainLayout.class)
@PageTitle("Laporan | Catatan Keuangan Kos Putri")
public class ReportView extends VerticalLayout implements BeforeEnterObserver {

    private final DashboardUseCase dashboardUseCase;
    private final KosPresenter kos;
    private final IUserRepository userRepository;

    private User currentUser;

    private final ComboBox<Integer> yearBox = new ComboBox<>("Tahun");
    private final Grid<MonthlyFigure> grid = new Grid<>();
    private final Span totalIncomeValue = new Span("Rp 0");
    private final Span totalExpenseValue = new Span("Rp 0");
    private final Span netValue = new Span("Rp 0");

    public ReportView(DashboardUseCase dashboardUseCase, KosPresenter kos, IUserRepository userRepository) {
        this.dashboardUseCase = dashboardUseCase;
        this.kos = kos;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Laporan Keuangan");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");

        Div cards = new Div();
        cards.addClassName("summary-grid");
        cards.add(
                SummaryCards.create("Total Pemasukan", totalIncomeValue, "income"),
                SummaryCards.create("Total Pengeluaran", totalExpenseValue, "expense"),
                SummaryCards.create("Selisih (Laba)", netValue, "balance")
        );

        yearBox.setWidth("160px");
        yearBox.addValueChangeListener(e -> refreshTable());
        Button reloadButton = new Button("Muat Ulang", e -> refreshData());
        HorizontalLayout toolbar = new HorizontalLayout(yearBox, reloadButton);
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.END);

        configureGrid();

        PageCard tableCard = new PageCard();
        tableCard.setSizeFull();
        tableCard.add(toolbar, grid);
        tableCard.expand(grid);

        add(title, cards, tableCard);
        expand(tableCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession.currentUser(userRepository).ifPresent(user -> {
            this.currentUser = user;
            refreshData();
        });
    }

    private void configureGrid() {
        GridStyles.apply(grid);
        grid.setHeight("100%");

        grid.addColumn(figure -> kos.monthYear(YearMonth.of(yearBox.getValue(), figure.month())))
                .setHeader("Bulan")
                .setAutoWidth(true)
                .setFlexGrow(1);
        grid.addColumn(figure -> kos.formatRupiah(figure.income()))
                .setHeader("Pemasukan")
                .setAutoWidth(true);
        grid.addColumn(figure -> kos.formatRupiah(figure.expense()))
                .setHeader("Pengeluaran")
                .setAutoWidth(true);
        grid.addColumn(figure -> kos.formatRupiah(figure.net()))
                .setHeader("Selisih")
                .setAutoWidth(true);
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            List<Integer> years = dashboardUseCase.availableYears(currentUser.getId(), LocalDate.now());
            yearBox.setItems(years);
            if (yearBox.getValue() == null || !years.contains(yearBox.getValue())) {
                yearBox.setValue(years.getFirst());
            }
            refreshTable();
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
        }
    }

    private void refreshTable() {
        Integer year = yearBox.getValue();
        if (year == null || currentUser == null) {
            return;
        }
        try {
            List<MonthlyFigure> figures = dashboardUseCase.yearReport(currentUser.getId(), year);
            long income = figures.stream().mapToLong(MonthlyFigure::income).sum();
            long expense = figures.stream().mapToLong(MonthlyFigure::expense).sum();
            totalIncomeValue.setText(kos.formatRupiah(income));
            totalExpenseValue.setText(kos.formatRupiah(expense));
            netValue.setText(kos.formatRupiah(income - expense));
            grid.setItems(figures);
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
        }
    }
}
