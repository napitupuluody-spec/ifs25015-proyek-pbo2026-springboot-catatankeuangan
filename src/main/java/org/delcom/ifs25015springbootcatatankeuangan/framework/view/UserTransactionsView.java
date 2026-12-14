package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.UserUseCase;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Admin-only read-only view for inspecting another user's cashflow transactions.
 */
@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi Pengguna | Catatan Keuangan Kos Putri")
public class UserTransactionsView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FinanceUseCase financeUseCase;
    private final FinancePresenter presenter;
    private final IUserRepository userRepository;

    private final ComboBox<User> userSelector = new ComboBox<>("Pilih Pengguna (Read-Only)");
    private final Span totalCountValue = new Span("0");
    private final Span totalIncomeValue = new Span("Rp 0.00");
    private final Span totalExpenseValue = new Span("Rp 0.00");
    private final Span balanceValue = new Span("Rp 0.00");
    private final Grid<Transaction> grid = new Grid<>(Transaction.class, false);

    public UserTransactionsView(
            UserUseCase userUseCase,
            FinanceUseCase financeUseCase,
            FinancePresenter presenter,
            IUserRepository userRepository
    ) {
        this.userUseCase = userUseCase;
        this.financeUseCase = financeUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 heading = new H1("Peninjauan Transaksi Pengguna (Read-Only)");
        heading.getStyle().set("margin", "0").set("font-size", "1.5rem");

        userSelector.setWidth("min(380px, 100%)");
        userSelector.setItemLabelGenerator(presenter::formatUserSummary);
        userSelector.addValueChangeListener(e -> loadUserTransactions(e.getValue()));

        Div summaryGrid = new Div(
                createCard("Total Transaksi", totalCountValue, ""),
                createCard("Total Pemasukan", totalIncomeValue, "income"),
                createCard("Total Pengeluaran", totalExpenseValue, "expense"),
                createCard("Saldo", balanceValue, "balance")
        );
        summaryGrid.addClassName("summary-grid");

        configureGrid();

        PageCard card = new PageCard();
        card.setSizeFull();
        card.add(userSelector, grid);
        card.expand(grid);

        add(heading, summaryGrid, card);
        expand(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.currentUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(DashboardView.class);
            return;
        }
        List<User> users = userUseCase.listUsers();
        userSelector.setItems(users);

        Optional<String> requestedId = event.getLocation().getQueryParameters().getSingleParameter("userId");
        User selected = requestedId.flatMap(idText -> parseUserId(idText, users))
                .orElse(users.isEmpty() ? null : users.getFirst());
        userSelector.setValue(selected);
        loadUserTransactions(selected);
    }

    private Optional<User> parseUserId(String text, List<User> users) {
        try {
            int id = Integer.parseInt(text.trim());
            return users.stream().filter(u -> u.getId() == id).findFirst();
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    private void loadUserTransactions(User targetUser) {
        if (targetUser == null) {
            grid.setItems(List.of());
            totalCountValue.setText("0");
            totalIncomeValue.setText(presenter.formatCurrency(0));
            totalExpenseValue.setText(presenter.formatCurrency(0));
            balanceValue.setText(presenter.formatCurrency(0));
            return;
        }
        try {
            int uid = targetUser.getId();
            totalCountValue.setText(String.valueOf(financeUseCase.countTransactions(uid)));
            totalIncomeValue.setText(presenter.formatCurrency(financeUseCase.getTotalIncome(uid)));
            totalExpenseValue.setText(presenter.formatCurrency(financeUseCase.getTotalExpense(uid)));
            balanceValue.setText(presenter.formatCurrency(financeUseCase.getBalance(uid)));
            grid.setItems(financeUseCase.listTransactions(uid, null, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST));
        } catch (ValidationException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void configureGrid() {
        GridStyles.apply(grid);
        grid.setHeight("100%");
        grid.addColumn(Transaction::getId).setHeader("ID").setWidth("80px").setFlexGrow(0).setSortable(true);
        grid.addColumn(Transaction::getDescription).setHeader("Keterangan").setAutoWidth(true).setFlexGrow(2).setSortable(true);
        grid.addColumn(tx -> presenter.formatCurrency(tx.getAmount()))
                .setHeader("Jumlah")
                .setAutoWidth(true)
                .setComparator(Comparator.comparingLong(Transaction::getAmount))
                .setSortable(true);
        grid.addComponentColumn(tx -> {
            Span badge = new Span(presenter.formatType(tx.getType()));
            badge.addClassName("type-badge");
            badge.addClassName(tx.getType() == TransactionType.INCOME ? "income" : "expense");
            return badge;
        }).setHeader("Tipe").setAutoWidth(true);
        grid.addComponentColumn(tx -> {
            if (tx.getProofPath() == null || tx.getProofPath().isBlank()) {
                return new Span("-");
            }
            Image thumb = new Image(tx.getProofPath(), tx.getDescription());
            thumb.addClassName("proof-thumbnail");
            thumb.addClickListener(e ->
                    new ImagePreviewDialog("Bukti: " + tx.getDescription(), tx.getProofPath()).open()
            );
            return thumb;
        }).setHeader("Bukti").setWidth("95px").setFlexGrow(0);
        grid.addColumn(tx -> presenter.formatDateTime(tx.getCreatedAt())).setHeader("Waktu").setAutoWidth(true).setSortable(true);
    }

    private Div createCard(String labelText, Span valueSpan, String extraClass) {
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
