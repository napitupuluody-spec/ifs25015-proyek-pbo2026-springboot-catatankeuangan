package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.UserUseCase;

import java.util.Map;
import java.util.Optional;

/**
 * Admin-only view listing all registered Catatan Keuangan users.
 */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna | Catatan Keuangan Kos Putri")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final IUserRepository userRepository;
    private final Grid<User> grid = new Grid<>(User.class, false);

    public UsersView(UserUseCase userUseCase, IUserRepository userRepository) {
        this.userUseCase = userUseCase;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 heading = new H1("Daftar Pengguna Kos Putri");
        heading.getStyle().set("margin", "0").set("font-size", "1.5rem");

        GridStyles.apply(grid);
        grid.setHeight("100%");
        grid.addColumn(User::getId).setHeader("ID").setWidth("80px").setFlexGrow(0).setSortable(true);
        grid.addComponentColumn(user -> {
            if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
                Image img = new Image(user.getPhotoPath(), user.getFullName());
                img.addClassName("proof-thumbnail");
                img.addClickListener(e ->
                        new ImagePreviewDialog("Foto: " + user.getFullName(), user.getPhotoPath()).open()
                );
                return img;
            }
            return new Avatar(user.getFullName());
        }).setHeader("Foto").setWidth("85px").setFlexGrow(0);
        grid.addColumn(User::getUsername).setHeader("Username").setAutoWidth(true).setSortable(true);
        grid.addColumn(User::getFullName).setHeader("Nama Lengkap").setAutoWidth(true).setFlexGrow(1).setSortable(true);
        grid.addColumn(user -> user.getRole().name()).setHeader("Role").setAutoWidth(true).setSortable(true);
        grid.addComponentColumn(user -> {
            Button viewBtn = new Button("Lihat Transaksi", e -> UI.getCurrent().navigate(
                    UserTransactionsView.class,
                    QueryParameters.simple(Map.of("userId", String.valueOf(user.getId())))
            ));
            viewBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            return viewBtn;
        }).setHeader("Aksi").setAutoWidth(true);

        PageCard card = new PageCard();
        card.setSizeFull();
        card.add(grid);
        card.expand(grid);

        add(heading, card);
        expand(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.currentUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(DashboardView.class);
            return;
        }
        grid.setItems(userUseCase.listUsers());
    }
}
