package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.DebtPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;

import java.time.LocalDate;
import java.util.Comparator;

/**
 * Hutang &amp; Piutang page: summary cards, record grid, add dialogs, and one-click settlement that records
 * the matching cashflow transaction.
 */
@Route(value = "debts", layout = MainLayout.class)
@PageTitle("Hutang & Piutang | Catatan Keuangan")
public class DebtView extends VerticalLayout implements BeforeEnterObserver {

    private final DebtUseCase debtUseCase;
    private final FinancePresenter financePresenter;
    private final DebtPresenter debtPresenter;
    private final IUserRepository userRepository;

    private User currentUser;

    private final Span payableValue = new Span("Rp 0.00");
    private final Span receivableValue = new Span("Rp 0.00");
    private final Span netValue = new Span("Rp 0.00");
    private final Span overdueValue = new Span("0");
    private final Grid<Debt> grid = new Grid<>(Debt.class, false);

    public DebtView(
            DebtUseCase debtUseCase,
            FinancePresenter financePresenter,
            DebtPresenter debtPresenter,
            IUserRepository userRepository
    ) {
        this.debtUseCase = debtUseCase;
        this.financePresenter = financePresenter;
        this.debtPresenter = debtPresenter;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Hutang & Piutang");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");

        Div cards = new Div();
        cards.addClassName("summary-grid");
        cards.add(
                SummaryCards.create("Total Hutang (Anda berhutang)", payableValue, "expense"),
                SummaryCards.create("Total Piutang (orang berhutang)", receivableValue, "income"),
                SummaryCards.create("Posisi Bersih", netValue, "balance"),
                SummaryCards.create("Jatuh Tempo", overdueValue, "")
        );

        Button reloadButton = new Button("Muat Ulang", e -> refreshData());
        Button addPayableButton = new Button("+ Hutang", e -> openAddDialog(DebtType.PAYABLE));
        addPayableButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        Button addReceivableButton = new Button("+ Piutang", e -> openAddDialog(DebtType.RECEIVABLE));
        addReceivableButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);

        HorizontalLayout toolbar = new HorizontalLayout(reloadButton, addReceivableButton, addPayableButton);
        toolbar.setWidthFull();
        toolbar.getStyle().set("flex-wrap", "wrap");
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);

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

        grid.addColumn(Debt::getId)
                .setHeader("ID")
                .setWidth("80px")
                .setFlexGrow(0)
                .setSortable(true);

        grid.addColumn(Debt::getPersonName)
                .setHeader("Pihak")
                .setAutoWidth(true)
                .setFlexGrow(2)
                .setSortable(true);

        grid.addComponentColumn(debt -> {
                    Span badge = new Span(debtPresenter.formatType(debt.getType()));
                    badge.addClassName("type-badge");
                    badge.addClassName(debt.getType() == DebtType.RECEIVABLE ? "income" : "expense");
                    return badge;
                })
                .setHeader("Jenis")
                .setAutoWidth(true)
                .setComparator(Comparator.comparing(debt -> debt.getType().name()))
                .setSortable(true);

        grid.addColumn(debt -> financePresenter.formatCurrency(debt.getAmount()))
                .setHeader("Jumlah")
                .setAutoWidth(true)
                .setComparator(Comparator.comparingLong(Debt::getAmount))
                .setSortable(true);

        grid.addColumn(debt -> debtPresenter.formatDate(debt.getDueDate()))
                .setHeader("Jatuh Tempo")
                .setAutoWidth(true)
                .setComparator(Comparator.comparing(Debt::getDueDate))
                .setSortable(true);

        grid.addColumn(debt -> debtPresenter.formatDueHint(debt, LocalDate.now()))
                .setHeader("Sisa Waktu")
                .setAutoWidth(true);

        grid.addComponentColumn(debt -> {
                    DebtStatus status = debt.statusOn(LocalDate.now());
                    Span badge = new Span(debtPresenter.formatStatus(status));
                    badge.addClassName("type-badge");
                    if (status == DebtStatus.SETTLED) {
                        badge.addClassName("income");
                    } else if (status == DebtStatus.OVERDUE) {
                        badge.addClassName("expense");
                    }
                    return badge;
                })
                .setHeader("Status")
                .setAutoWidth(true);

        grid.addColumn(debt -> debt.getNote() == null ? "-" : debt.getNote())
                .setHeader("Catatan")
                .setAutoWidth(true)
                .setFlexGrow(1);

        grid.addComponentColumn(debt -> {
                    HorizontalLayout actions = new HorizontalLayout();
                    if (!debt.isSettled()) {
                        Button settleBtn = new Button("Lunasi", e -> openSettleConfirmation(debt));
                        settleBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                        actions.add(settleBtn);
                    }
                    Button deleteBtn = new Button("Hapus", e -> openDeleteConfirmation(debt));
                    deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
                    actions.add(deleteBtn);
                    return actions;
                })
                .setHeader("Tindakan")
                .setAutoWidth(true);
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            DebtSummary summary = debtUseCase.summarize(currentUser.getId(), LocalDate.now());
            payableValue.setText(financePresenter.formatCurrency(summary.totalPayable()));
            receivableValue.setText(financePresenter.formatCurrency(summary.totalReceivable()));
            netValue.setText(financePresenter.formatCurrency(summary.netPosition()));
            overdueValue.setText(String.valueOf(summary.overdueCount()));
            grid.setItems(debtUseCase.listDebts(currentUser.getId()));
        } catch (ValidationException ex) {
            showError(ex.getMessage());
        }
    }

    private Dialog createDialog(String badgeText, String titleText) {
        Dialog dialog = new Dialog();
        dialog.addClassName("cashflow-modal");
        dialog.setWidth("min(520px, 92vw)");

        Span badge = new Span(badgeText);
        badge.addClassName("modal-header-badge");
        Span title = new Span(titleText);
        title.addClassName("modal-header-title");
        HorizontalLayout header = new HorizontalLayout(badge, title);
        header.addClassName("cashflow-modal-header");
        dialog.getHeader().add(header);
        return dialog;
    }

    private void openAddDialog(DebtType type) {
        Dialog dialog = createDialog("Baru", "Tambah " + type.label());

        TextField personField = new TextField(
                type == DebtType.PAYABLE ? "Anda berhutang kepada" : "Yang berhutang kepada Anda"
        );
        personField.setWidthFull();
        personField.setPlaceholder("Contoh: Budi");

        TextField amountField = new TextField("Jumlah (Rp)");
        amountField.setWidthFull();
        amountField.setPlaceholder("Contoh: 150000");

        DatePicker dueDateField = new DatePicker("Jatuh tempo");
        dueDateField.setWidthFull();
        dueDateField.setValue(LocalDate.now().plusDays(7));

        TextField noteField = new TextField("Catatan (opsional)");
        noteField.setWidthFull();
        noteField.setPlaceholder("Contoh: patungan makan bersama");

        VerticalLayout form = new VerticalLayout(personField, amountField, dueDateField, noteField);
        form.setPadding(false);
        form.setSpacing(true);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            try {
                long amount = FinanceUseCase.parseAmountText(amountField.getValue());
                Debt saved = debtUseCase.addDebt(
                        currentUser.getId(),
                        personField.getValue(),
                        amount,
                        type,
                        dueDateField.getValue(),
                        noteField.getValue()
                );
                showSuccess(type.label() + " untuk " + saved.getPersonName() + " tersimpan.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });

        HorizontalLayout footer = new HorizontalLayout(cancelBtn, saveBtn);
        footer.addClassName("cashflow-modal-footer");
        dialog.getFooter().add(footer);
        dialog.open();
    }

    private void openSettleConfirmation(Debt debt) {
        Dialog dialog = createDialog("Konfirmasi", "Lunasi " + debt.getType().label());
        dialog.setWidth("min(460px, 92vw)");

        boolean payable = debt.getType() == DebtType.PAYABLE;
        Paragraph message = new Paragraph(
                "Tandai " + debt.getType().label().toLowerCase() + " " + debt.getPersonName() + " sebesar "
                        + financePresenter.formatCurrency(debt.getAmount()) + " sebagai lunas? "
                        + "Sistem akan otomatis mencatat "
                        + (payable ? "pengeluaran" : "pemasukan")
                        + " dengan jumlah yang sama di Catatan Keuangan."
        );
        dialog.add(new VerticalLayout(message));

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Ya, Lunasi");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        confirmBtn.addClickListener(e -> {
            try {
                Transaction tx = debtUseCase.settleDebt(currentUser.getId(), debt.getId());
                showSuccess("Lunas. Transaksi tercatat: " + financePresenter.formatTransactionLine(tx));
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });

        HorizontalLayout footer = new HorizontalLayout(cancelBtn, confirmBtn);
        footer.addClassName("cashflow-modal-footer");
        dialog.getFooter().add(footer);
        dialog.open();
    }

    private void openDeleteConfirmation(Debt debt) {
        Dialog dialog = createDialog("Konfirmasi", "Hapus " + debt.getType().label());
        dialog.setWidth("min(460px, 92vw)");

        Paragraph message = new Paragraph(
                "Yakin ingin menghapus catatan " + debt.getType().label().toLowerCase() + " "
                        + debt.getPersonName() + " (" + financePresenter.formatCurrency(debt.getAmount()) + ")? "
                        + "Transaksi hasil pelunasan sebelumnya tidak ikut terhapus."
        );
        dialog.add(new VerticalLayout(message));

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Hapus");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmBtn.addClickListener(e -> {
            try {
                debtUseCase.deleteDebt(currentUser.getId(), debt.getId());
                showSuccess("Catatan berhasil dihapus.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });

        HorizontalLayout footer = new HorizontalLayout(cancelBtn, confirmBtn);
        footer.addClassName("cashflow-modal-footer");
        dialog.getFooter().add(footer);
        dialog.open();
    }

    private void showSuccess(String msg) {
        Notification.show(msg, 3000, Notification.Position.TOP_END)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String msg) {
        Notification.show(msg, 4000, Notification.Position.TOP_END)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
