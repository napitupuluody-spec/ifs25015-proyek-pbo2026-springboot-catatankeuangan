package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RoomStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;

import java.util.List;

/**
 * Kamar page: list of rooms with occupancy status, add / edit / delete.
 */
@Route(value = "rooms", layout = MainLayout.class)
@PageTitle("Kamar | Catatan Keuangan Kos Putri")
public class RoomView extends VerticalLayout implements BeforeEnterObserver {

    private final RoomUseCase roomUseCase;
    private final KosPresenter kos;
    private final IUserRepository userRepository;

    private User currentUser;

    private final Span totalValue = new Span("0");
    private final Span occupiedValue = new Span("0");
    private final Span vacantValue = new Span("0");
    private final Grid<RoomStatus> grid = new Grid<>();

    public RoomView(RoomUseCase roomUseCase, KosPresenter kos, IUserRepository userRepository) {
        this.roomUseCase = roomUseCase;
        this.kos = kos;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1("Kamar");
        title.getStyle().set("margin", "0").set("font-size", "1.5rem");

        Div cards = new Div();
        cards.addClassName("summary-grid");
        cards.add(
                SummaryCards.create("Total Kamar", totalValue, ""),
                SummaryCards.create("Terisi", occupiedValue, "income"),
                SummaryCards.create("Kosong", vacantValue, "balance")
        );

        Button reloadButton = new Button("Muat Ulang", e -> refreshData());
        Button addButton = new Button("+ Kamar", e -> openRoomDialog(null));
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout toolbar = new HorizontalLayout(reloadButton, addButton);
        toolbar.setWidthFull();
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

        grid.addColumn(status -> status.room().getName())
                .setHeader("Kamar")
                .setAutoWidth(true)
                .setFlexGrow(1);

        grid.addColumn(status -> kos.formatRupiah(status.room().getMonthlyRate()))
                .setHeader("Tarif / Bulan")
                .setAutoWidth(true);

        grid.addComponentColumn(status -> {
                    Span badge = new Span(status.isOccupied() ? "Terisi" : "Kosong");
                    badge.addClassName("type-badge");
                    if (status.isOccupied()) {
                        badge.addClassName("income");
                    }
                    return badge;
                })
                .setHeader("Status")
                .setAutoWidth(true);

        grid.addColumn(status -> status.isOccupied() ? status.occupant().getFullName() : "-")
                .setHeader("Penghuni")
                .setAutoWidth(true)
                .setFlexGrow(1);

        grid.addColumn(status -> status.room().getNote() == null ? "-" : status.room().getNote())
                .setHeader("Catatan")
                .setAutoWidth(true)
                .setFlexGrow(2);

        grid.addComponentColumn(status -> {
                    Button editBtn = new Button("Ubah", e -> openRoomDialog(status.room()));
                    editBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
                    Button deleteBtn = new Button("Hapus", e -> openDeleteConfirmation(status.room()));
                    deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
                    return new HorizontalLayout(editBtn, deleteBtn);
                })
                .setHeader("Tindakan")
                .setAutoWidth(true);
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        try {
            List<RoomStatus> rooms = roomUseCase.listRooms(currentUser.getId());
            long occupied = rooms.stream().filter(RoomStatus::isOccupied).count();
            totalValue.setText(String.valueOf(rooms.size()));
            occupiedValue.setText(String.valueOf(occupied));
            vacantValue.setText(String.valueOf(rooms.size() - occupied));
            grid.setItems(rooms);
        } catch (ValidationException ex) {
            ViewSupport.showError(ex.getMessage());
        }
    }

    private void openRoomDialog(Room existing) {
        boolean isEdit = existing != null;
        Dialog dialog = ViewSupport.createDialog(
                isEdit ? "Ubah" : "Baru",
                isEdit ? "Ubah Kamar " + existing.getName() : "Tambah Kamar",
                "min(520px, 92vw)"
        );

        TextField nameField = new TextField("Nama / nomor kamar");
        nameField.setWidthFull();
        nameField.setPlaceholder("Contoh: A1");
        nameField.setValue(isEdit ? existing.getName() : "");

        TextField rateField = new TextField("Tarif sewa per bulan (Rp)");
        rateField.setWidthFull();
        rateField.setPlaceholder("Contoh: 900000");
        rateField.setValue(isEdit ? String.valueOf(existing.getMonthlyRate()) : "");

        TextField noteField = new TextField("Catatan (opsional)");
        noteField.setWidthFull();
        noteField.setPlaceholder("Contoh: lantai 2, kamar mandi dalam");
        noteField.setValue(isEdit && existing.getNote() != null ? existing.getNote() : "");

        VerticalLayout form = new VerticalLayout(nameField, rateField, noteField);
        form.setPadding(false);
        form.setSpacing(true);
        dialog.add(form);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button saveBtn = new Button("Simpan");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickListener(e -> {
            try {
                long rate = FinanceUseCase.parseAmountText(rateField.getValue());
                if (isEdit) {
                    roomUseCase.updateRoom(
                            currentUser.getId(), existing.getId(), nameField.getValue(), rate, noteField.getValue());
                } else {
                    roomUseCase.addRoom(currentUser.getId(), nameField.getValue(), rate, noteField.getValue());
                }
                ViewSupport.showSuccess("Kamar berhasil disimpan.");
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewSupport.showError(ex.getMessage());
            }
        });
        ViewSupport.setFooter(dialog, cancelBtn, saveBtn);
        dialog.open();
    }

    private void openDeleteConfirmation(Room room) {
        Dialog dialog = ViewSupport.createDialog("Konfirmasi", "Hapus Kamar", "min(460px, 92vw)");
        dialog.add(new VerticalLayout(new Paragraph(
                "Yakin ingin menghapus kamar " + room.getName() + "? Kamar yang pernah memiliki penghuni tidak dapat dihapus."
        )));

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button("Hapus");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmBtn.addClickListener(e -> {
            try {
                roomUseCase.deleteRoom(currentUser.getId(), room.getId());
                ViewSupport.showSuccess("Kamar berhasil dihapus.");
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
