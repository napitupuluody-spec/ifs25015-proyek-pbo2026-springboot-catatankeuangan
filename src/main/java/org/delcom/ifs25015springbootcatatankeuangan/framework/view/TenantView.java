package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RoomStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TenantInfo;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RentUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.TenantUseCase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Penghuni page: tenants with room, move-in / move-out, monthly rent payments, and payment history.
 */
@Route(value = "tenants", layout = MainLayout.class)
@PageTitle("Penghuni | Catatan Keuangan Kos Putri")
public class TenantView extends VerticalLayout implements BeforeEnterObserver {

    private final TenantUseCase tenantUseCase;
    private final RoomUseCase roomUseCase;
    private final RentUseCase rentUseCase;
    private final KosPresenter kos;
    private final IUserRepository userRepository;

    private User currentUser;

    private final Span activeValue = new Span("0");
    private final Span formerValue = new Span("0");
    private final Span unpaidValue = new Span("0");
    private final Grid<TenantInfo> grid = new Grid<>();
    private final Grid<RentPayment> paymentGrid = new Grid<>();
    private final Map<Integer, String> tenantNames = new HashMap<>();

    public TenantView(
            TenantUseCase tenantUseCase,
            RoomUseCase roomUseCase,
            RentUseCase rentUseCase,
            KosPresenter kos,
            IUserRepository userRepository
    ) {
        this.tenantUseCase = tenantUseCase;
        this.roomUseCase = roomUseCase;
        this.rentUseCase = rentUseCase;
        this.kos = kos;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Penghuni");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");

        Div cards = new Div();
        cards.addClassName("summary-grid");
        cards.add(
                SummaryCards.create("Penghuni Aktif", activeValue, "income"),
                SummaryCards.create("Penghuni Keluar", formerValue, ""),
                SummaryCards.create("Belum Bayar Bulan Ini", unpaidValue, "expense")
        );

        Button reloadButton = new Button("Muat Ulang", e -> refreshData());
        Button addButton = new Button("+ Penghuni", e -> openMoveInDialog());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout toolbar = new HorizontalLayout(reloadButton, addButton);
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);

        configureTenantGrid();
        configurePaymentGrid();

        PageCard tenantCard = new PageCard();
        tenantCard.add(toolbar, grid);

        Span historyTitle = new Span("Riwayat Pembayaran Sewa");
        historyTitle.addClassName("kos-chart-title");
        PageCard historyCard = new PageCard();
        historyCard.add(historyTitle, paymentGrid);

        add(title, cards, tenantCard, historyCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession.currentUser(userRepository).ifPresent(user -> {
            this.currentUser = user;
            refreshData();
        });
    }

    private void configureTenantGrid() {
        GridStyles.apply(grid);
        grid.setAllRowsVisible(true);

        grid.addColumn(info -> info.tenant().getFullName())
                .setHeader("Nama")
                .setAutoWidth(true)
                .setFlexGrow(1);
        grid.addColumn(info -> info.tenant().getPhone() == null ? "-" : info.tenant().getPhone())
                .setHeader("Telepon")
                .setAutoWidth(true);
        grid.addColumn(TenantInfo::roomName)
                .setHeader("Kamar")
                .setAutoWidth(true);
        grid.addColumn(info -> kos.formatDate(info.tenant().getMoveInDate()))
                .setHeader("Masuk")
                .setAutoWidth(true);
        grid.addColumn(info -> info.tenant().isActive() ? "-" : kos.formatDate(info.tenant().getMoveOutDate()))
                .setHeader("Keluar")
                .setAutoWidth(true);
        grid.addComponentColumn(info -> {
                    Span badge = new Span(info.tenant().isActive() ? "Aktif" : "Sudah Keluar");
                    badge.addClassName("type-badge");
                    if (info.tenant().isActive()) {
                        badge.addClassName("income");
                    }
                    return badge;
                })
                .setHeader("Status")
                .setAutoWidth(true);
        grid.addComponentColumn(info -> {
                    Tenant tenant = info.tenant();
                    HorizontalLayout actions = new HorizontalLayout();
                    Button rentBtn = new Button("Catat Sewa", e -> openRentDialog(tenant));
                    rentBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
                    actions.add(rentBtn);
                    Button editBtn = new Button("Ubah", e -> openEditDialog(tenant));
                    editBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
                    actions.add(editBtn);
                    if (tenant.isActive()) {
                        Button outBtn = new Button("Keluar", e -> openMoveOutDialog(tenant));
                        outBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_CONTRAST);
                        actions.add(outBtn);
                    }
                    Button deleteBtn = new Button("Hapus", e -> openDeleteConfirmation(tenant));
                    deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
                    actions.add(deleteBtn);
                    return actions;
                })
                .setHeader("Tindakan")
                .setAutoWidth(true);
    }

    private void configurePaymentGrid() {
        GridStyles.apply(paymentGrid);
        paymentGrid.setAllRowsVisible(true);

        paymentGrid.addColumn(payment -> kos.monthYear(payment.period()))
                .setHeader("Periode")
                .setAutoWidth(true);
        paymentGrid.addColumn(payment -> tenantNames.getOrDefault(payment.tenantId(), "-"))
                .setHeader("Penghuni")
                .setAutoWidth(true)
                .setFlexGrow(1);
        paymentGrid.addColumn(payment -> kos.formatRupiah(payment.amount()))
                .setHeader("Jumlah")
                .setAutoWidth(true);
        paymentGrid.addColumn(payment -> kos.formatDate(payment.paidAt().toLocalDate()))
                .setHeader("Dibayar")
                .setAutoWidth(true);
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            int userId = currentUser.getId();
            List<TenantInfo> tenants = tenantUseCase.listTenants(userId);
            long active = tenants.stream().filter(info -> info.tenant().isActive()).count();
            activeValue.setText(String.valueOf(active));
            formerValue.setText(String.valueOf(tenants.size() - active));
            unpaidValue.setText(String.valueOf(rentUseCase.unpaidTenants(userId, LocalDate.now()).size()));
            tenantNames.clear();
            for (TenantInfo info : tenants) {
                tenantNames.put(info.tenant().getId(), info.tenant().getFullName());
            }
            grid.setItems(tenants);
            paymentGrid.setItems(rentUseCase.listPayments(userId));
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
        }
    }

    private void openMoveInDialog() {
        List<Room> vacantRooms = new ArrayList<>();
        try {
            for (RoomStatus status : roomUseCase.listRooms(currentUser.getId())) {
                if (!status.isOccupied()) {
                    vacantRooms.add(status.room());
                }
            }
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
            return;
        }

        Dialog dialog = ViewSupport.createDialog("Baru", "Penghuni Baru", "min(520px, 92vw)");

        TextField nameField = new TextField("Nama lengkap");
        nameField.setWidthFull();
        TextField phoneField = new TextField("Nomor telepon (opsional)");
        phoneField.setWidthFull();
        phoneField.setPlaceholder("Contoh: 081234567890");

        ComboBox<Room> roomBox = new ComboBox<>("Kamar kosong");
        roomBox.setItems(vacantRooms);
        roomBox.setItemLabelGenerator(room -> room.getName() + " - " + kos.formatRupiah(room.getMonthlyRate()) + "/bulan");
        roomBox.setWidthFull();
        roomBox.setHelperText(vacantRooms.isEmpty() ? "Belum ada kamar kosong. Tambahkan kamar di menu Kamar." : "");

        DatePicker moveInField = new DatePicker("Tanggal masuk");
        moveInField.setWidthFull();
        moveInField.setValue(LocalDate.now());

        VerticalLayout form = new VerticalLayout(nameField, phoneField, roomBox, moveInField);
        form.setPadding(false);
        form.setSpacing(true);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            Room room = roomBox.getValue();
            if (room == null) {
                ViewSupport.showError("Pilih kamar terlebih dahulu.");
                return;
            }
            try {
                Tenant saved = tenantUseCase.moveIn(
                        currentUser.getId(),
                        nameField.getValue(),
                        phoneField.getValue(),
                        room.getId(),
                        moveInField.getValue()
                );
                ViewSupport.showSuccess(saved.getFullName() + " terdaftar di kamar " + room.getName() + ".");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, saveBtn);
        dialog.open();
    }

    private void openEditDialog(Tenant tenant) {
        Dialog dialog = ViewSupport.createDialog("Ubah", "Ubah Penghuni", "min(520px, 92vw)");

        TextField nameField = new TextField("Nama lengkap");
        nameField.setWidthFull();
        nameField.setValue(tenant.getFullName());
        TextField phoneField = new TextField("Nomor telepon (opsional)");
        phoneField.setWidthFull();
        phoneField.setValue(tenant.getPhone() == null ? "" : tenant.getPhone());

        VerticalLayout form = new VerticalLayout(nameField, phoneField);
        form.setPadding(false);
        form.setSpacing(true);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            try {
                tenantUseCase.updateTenant(currentUser.getId(), tenant.getId(), nameField.getValue(), phoneField.getValue());
                ViewSupport.showSuccess("Data penghuni diperbarui.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, saveBtn);
        dialog.open();
    }

    private void openMoveOutDialog(Tenant tenant) {
        Dialog dialog = ViewSupport.createDialog("Konfirmasi", "Penghuni Keluar", "min(460px, 92vw)");

        DatePicker moveOutField = new DatePicker("Tanggal keluar");
        moveOutField.setWidthFull();
        moveOutField.setValue(LocalDate.now());
        VerticalLayout form = new VerticalLayout(
                new Paragraph(tenant.getFullName() + " akan ditandai sudah keluar dan kamarnya menjadi kosong."),
                moveOutField
        );
        form.setPadding(false);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Ya, Keluar");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        confirmBtn.addClickListener(e -> {
            try {
                tenantUseCase.moveOut(currentUser.getId(), tenant.getId(), moveOutField.getValue());
                ViewSupport.showSuccess(tenant.getFullName() + " sudah keluar.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, confirmBtn);
        dialog.open();
    }

    private void openRentDialog(Tenant tenant) {
        Dialog dialog = ViewSupport.createDialog("Sewa", "Catat Pembayaran Sewa", "min(520px, 92vw)");

        LocalDate thisMonth = LocalDate.now().withDayOfMonth(1);
        List<LocalDate> months = new ArrayList<>();
        for (int i = 11; i >= -1; i--) {
            months.add(thisMonth.minusMonths(i));
        }
        ComboBox<LocalDate> periodBox = new ComboBox<>("Untuk bulan");
        periodBox.setItems(months);
        periodBox.setItemLabelGenerator(kos::monthYear);
        periodBox.setValue(thisMonth);
        periodBox.setWidthFull();

        TextField amountField = new TextField("Jumlah dibayar (Rp)");
        amountField.setWidthFull();
        try {
            amountField.setValue(String.valueOf(rentUseCase.suggestedAmount(currentUser.getId(), tenant.getId())));
        } catch (DomainException ex) {
            ViewSupport.showError(ex.getMessage());
        }

        VerticalLayout form = new VerticalLayout(
                new Paragraph("Penghuni: " + tenant.getFullName() + ". Pembayaran otomatis dicatat sebagai pemasukan."),
                periodBox,
                amountField
        );
        form.setPadding(false);
        form.setSpacing(true);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            try {
                long amount = FinanceUseCase.parseAmountText(amountField.getValue());
                RentPayment payment = rentUseCase.recordPayment(
                        currentUser.getId(), tenant.getId(), periodBox.getValue(), amount);
                ViewSupport.showSuccess("Sewa " + kos.monthYear(payment.period()) + " tercatat sebagai pemasukan.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, saveBtn);
        dialog.open();
    }

    private void openDeleteConfirmation(Tenant tenant) {
        Dialog dialog = ViewSupport.createDialog("Konfirmasi", "Hapus Penghuni", "min(460px, 92vw)");
        dialog.add(new VerticalLayout(new Paragraph(
                "Yakin ingin menghapus " + tenant.getFullName()
                        + "? Penghuni yang sudah memiliki riwayat pembayaran sewa tidak dapat dihapus."
        )));

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Hapus");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmBtn.addClickListener(e -> {
            try {
                tenantUseCase.deleteTenant(currentUser.getId(), tenant.getId());
                ViewSupport.showSuccess("Penghuni berhasil dihapus.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
                dialog.close();
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, confirmBtn);
        dialog.open();
    }
}
