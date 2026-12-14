package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.UnpaidRent;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;

import java.time.LocalDate;

/**
 * Dashboard: occupancy and money cards, yearly income/expense chart, and tenants who have not paid this month.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | Catatan Keuangan Kos Putri")
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {

    private final DashboardUseCase dashboardUseCase;
    private final KosPresenter kos;
    private final IUserRepository userRepository;

    private User currentUser;

    private final Span occupiedValue = new Span("0");
    private final Span occupiedSub = new Span("Jumlah penghuni 0");
    private final Span vacantValue = new Span("0");
    private final Span vacantSub = new Span("dari 0 kamar");
    private final Span incomeValue = new Span("Rp 0");
    private final Span incomeSub = new Span("-");
    private final Span expenseValue = new Span("Rp 0");
    private final Span expenseSub = new Span("-");

    private final Span chartTitle = new Span("Keuangan");
    private final KosBarChart chart;

    private final Span moveInValue = new Span("0");
    private final Span moveOutValue = new Span("0");
    private final Span incomeYearValue = new Span("Rp 0");
    private final Span incomeYearChange = new Span("-");
    private final Span expenseYearValue = new Span("Rp 0");
    private final Span expenseYearChange = new Span("-");

    private final Span unpaidTitle = new Span("Belum Bayar Sewa");
    private final Grid<UnpaidRent> unpaidGrid = new Grid<>();
    private final Paragraph allPaidMessage = new Paragraph("Semua penghuni sudah membayar sewa bulan ini.");

    public DashboardView(DashboardUseCase dashboardUseCase, KosPresenter kos, IUserRepository userRepository) {
        this.dashboardUseCase = dashboardUseCase;
        this.kos = kos;
        this.userRepository = userRepository;
        this.chart = new KosBarChart(kos);

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Dashboard");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");
        Button reloadButton = new Button("Muat Ulang", e -> refreshData());
        HorizontalLayout head = new HorizontalLayout(title, reloadButton);
        head.setWidthFull();
        head.setJustifyContentMode(com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode.BETWEEN);
        head.setAlignItems(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);

        Div stats = new Div();
        stats.addClassName("kos-stat-grid");
        stats.add(
                createStatCard("purple", "Kamar Terisi", occupiedValue, occupiedSub, "🛏️"),
                createStatCard("orange", "Kamar Kosong", vacantValue, vacantSub, "🚪"),
                createStatCard("green", "Pemasukan", incomeValue, incomeSub, "💵"),
                createStatCard("red", "Pengeluaran", expenseValue, expenseSub, "💸")
        );

        add(head, stats, buildChartCard(), buildUnpaidCard());
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession.currentUser(userRepository).ifPresent(user -> {
            this.currentUser = user;
            refreshData();
        });
    }

    private Div createStatCard(String colorClass, String label, Span value, Span sub, String emoji) {
        Div card = new Div();
        card.addClassName("kos-stat");
        card.addClassName(colorClass);

        Span labelSpan = new Span(label);
        labelSpan.addClassName("kos-stat-label");
        value.addClassName("kos-stat-value");
        sub.addClassName("kos-stat-sub");
        Div text = new Div();
        text.addClassName("kos-stat-text");
        text.add(labelSpan, value, sub);

        Span icon = new Span(emoji);
        icon.addClassName("kos-stat-icon");
        card.add(text, icon);
        return card;
    }

    private PageCard buildChartCard() {
        chartTitle.addClassName("kos-chart-title");
        Span incomeLegend = legend("income", "Pemasukan");
        Span expenseLegend = legend("expense", "Pengeluaran");
        Div legendBox = new Div();
        legendBox.addClassName("kos-legend");
        legendBox.add(incomeLegend, expenseLegend);

        Div head = new Div();
        head.addClassName("kos-chart-card-head");
        head.add(chartTitle, legendBox);

        Div yearGrid = new Div();
        yearGrid.addClassName("kos-year-grid");
        yearGrid.add(
                createYearTile("blue", moveInValue, null, "Penghuni Masuk Tahun Ini"),
                createYearTile("yellow", moveOutValue, null, "Penghuni Keluar Tahun Ini"),
                createYearTile("green", incomeYearValue, incomeYearChange, "Pemasukan Tahun Ini"),
                createYearTile("red", expenseYearValue, expenseYearChange, "Pengeluaran Tahun Ini")
        );

        PageCard card = new PageCard();
        card.add(head, chart, yearGrid);
        return card;
    }

    private Span legend(String kind, String text) {
        Span dot = new Span();
        dot.addClassName("kos-legend-dot");
        dot.addClassName(kind);
        Span item = new Span(dot, new Span(text));
        return item;
    }

    private Div createYearTile(String colorClass, Span value, Span change, String label) {
        Div tile = new Div();
        tile.addClassName("kos-year-tile");
        tile.addClassName(colorClass);
        value.addClassName("kos-year-value");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("kos-year-label");
        tile.add(value, labelSpan);
        if (change != null) {
            change.addClassName("kos-year-label");
            tile.add(change);
        }
        return tile;
    }

    private PageCard buildUnpaidCard() {
        unpaidTitle.addClassName("kos-chart-title");
        unpaidGrid.setAllRowsVisible(true);
        unpaidGrid.addColumn(item -> item.tenant().getFullName()).setHeader("Penghuni").setAutoWidth(true);
        unpaidGrid.addColumn(UnpaidRent::roomName).setHeader("Kamar").setAutoWidth(true);
        unpaidGrid.addColumn(item -> kos.formatRupiah(item.amountDue())).setHeader("Tagihan").setAutoWidth(true);
        unpaidGrid.addColumn(item -> item.tenant().getPhone() == null ? "-" : item.tenant().getPhone())
                .setHeader("Telepon")
                .setAutoWidth(true);
        PageCard card = new PageCard();
        card.add(unpaidTitle, unpaidGrid, allPaidMessage);
        return card;
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            DashboardSummary summary = dashboardUseCase.summarize(currentUser.getId(), LocalDate.now());
            String monthLabel = kos.monthYear(summary.month());

            occupiedValue.setText(String.valueOf(summary.occupiedRooms()));
            occupiedSub.setText("Jumlah penghuni " + summary.activeTenants());
            vacantValue.setText(String.valueOf(summary.vacantRooms()));
            vacantSub.setText("dari " + summary.totalRooms() + " kamar");
            incomeValue.setText(kos.formatRupiah(summary.incomeMonth()));
            incomeSub.setText(monthLabel);
            expenseValue.setText(kos.formatRupiah(summary.expenseMonth()));
            expenseSub.setText(monthLabel);

            chartTitle.setText("Keuangan " + summary.month().getYear());
            chart.update(summary.months());

            moveInValue.setText(String.valueOf(summary.moveInsYear()));
            moveOutValue.setText(String.valueOf(summary.moveOutsYear()));
            incomeYearValue.setText(kos.formatRupiah(summary.incomeYear()));
            incomeYearChange.setText("Dibanding tahun lalu " + kos.formatChange(summary.incomeChange()));
            expenseYearValue.setText(kos.formatRupiah(summary.expenseYear()));
            expenseYearChange.setText("Dibanding tahun lalu " + kos.formatChange(summary.expenseChange()));

            unpaidTitle.setText("Belum Bayar Sewa - " + monthLabel);
            unpaidGrid.setItems(summary.unpaid());
            boolean nobodyOwes = summary.unpaid().isEmpty();
            unpaidGrid.setVisible(!nobodyOwes);
            allPaidMessage.setVisible(nobodyOwes);
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
        }
    }
}
