package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinancialHealthUseCase;

import java.time.LocalDate;

/**
 * Kesehatan Keuangan page: 0-100 score, runway estimate ("uang cukup berapa hari"), key figures and advice.
 */
@Route(value = "health", layout = MainLayout.class)
@PageTitle("Kesehatan Keuangan | Catatan Keuangan")
public class HealthView extends VerticalLayout implements BeforeEnterObserver {

    private final FinancialHealthUseCase healthUseCase;
    private final FinancePresenter presenter;
    private final IUserRepository userRepository;

    private User currentUser;

    private final Span scoreValue = new Span("0");
    private final Span levelValue = new Span("-");
    private final ProgressBar scoreBar = new ProgressBar();
    private final Span savingsValue = new Span("-");
    private final Span runwayValue = new Span("-");
    private final Span incomeValue = new Span("Rp 0.00");
    private final Span expenseValue = new Span("Rp 0.00");
    private final Span payableValue = new Span("Rp 0.00");
    private final Span receivableValue = new Span("Rp 0.00");
    private final Div tipsBox = new Div();

    public HealthView(
            FinancialHealthUseCase healthUseCase,
            FinancePresenter presenter,
            IUserRepository userRepository
    ) {
        this.healthUseCase = healthUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Kesehatan Keuangan");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");

        scoreValue.getStyle().set("font-size", "3rem").set("font-weight", "800");
        Span outOf = new Span("/ 100");
        outOf.getStyle().set("font-size", "1.2rem").set("color", "#64748B");
        levelValue.getStyle().set("font-size", "1.4rem").set("font-weight", "700");
        HorizontalLayout scoreRow = new HorizontalLayout(scoreValue, outOf, levelValue);
        scoreRow.setAlignItems(FlexComponent.Alignment.BASELINE);

        scoreBar.setWidthFull();
        Paragraph explanation = new Paragraph(
                "Skor dihitung dari data 30 hari terakhir: rasio tabungan (40%), estimasi uang bertahan (40%), "
                        + "dan beban hutang (20%)."
        );
        explanation.getStyle().set("color", "#475569").set("font-size", "0.9rem");

        Button reloadButton = new Button("Muat Ulang", e -> refreshData());

        PageCard scoreCard = new PageCard();
        scoreCard.add(scoreRow, scoreBar, explanation, reloadButton);

        Div cards = new Div();
        cards.addClassName("summary-grid");
        cards.add(
                SummaryCards.create("Rasio Tabungan (30 hari)", savingsValue, "balance"),
                SummaryCards.create("Estimasi Uang Bertahan", runwayValue, "balance"),
                SummaryCards.create("Pemasukan (30 hari)", incomeValue, "income"),
                SummaryCards.create("Pengeluaran (30 hari)", expenseValue, "expense"),
                SummaryCards.create("Hutang Belum Lunas", payableValue, "expense"),
                SummaryCards.create("Piutang Belum Lunas", receivableValue, "income")
        );

        Span tipsTitle = new Span("Saran untuk Anda");
        tipsTitle.getStyle().set("font-weight", "700").set("font-size", "1.1rem");
        PageCard tipsCard = new PageCard();
        tipsCard.add(tipsTitle, tipsBox);

        add(title, scoreCard, cards, tipsCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession.currentUser(userRepository).ifPresent(user -> {
            this.currentUser = user;
            refreshData();
        });
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            FinancialHealth health = healthUseCase.evaluate(currentUser.getId(), LocalDate.now());
            scoreValue.setText(String.valueOf(health.score()));
            levelValue.setText(health.level().label());
            String color = switch (health.level()) {
                case SEHAT -> "#16A34A";
                case WASPADA -> "#D97706";
                case BAHAYA -> "#DC2626";
                case BELUM_ADA_DATA -> "#64748B";
            };
            scoreValue.getStyle().set("color", color);
            levelValue.getStyle().set("color", color);
            scoreBar.setValue(health.score() / 100.0);

            savingsValue.setText(presenter.formatPercent(health.savingsRate()));
            runwayValue.setText(presenter.formatRunway(health.runwayDays()));
            incomeValue.setText(presenter.formatCurrency(health.income30()));
            expenseValue.setText(presenter.formatCurrency(health.expense30()));
            payableValue.setText(presenter.formatCurrency(health.outstandingPayable()));
            receivableValue.setText(presenter.formatCurrency(health.outstandingReceivable()));

            tipsBox.removeAll();
            health.tips().forEach(tip -> tipsBox.add(new Paragraph(tip)));
        } catch (ValidationException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
