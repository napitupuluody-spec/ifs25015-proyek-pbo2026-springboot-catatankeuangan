package org.delcom.ifs25015springbootcatatankeuangan.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.AuthUseCase;

/**
 * Public account registration view for Catatan Keuangan.
 */
@Route("register")
@PageTitle("Daftar | Catatan Keuangan Kos Putri")
public class RegisterView extends Main implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final IUserRepository userRepository;

    private final TextField fullNameField = new TextField("Nama Lengkap");
    private final TextField usernameField = new TextField("Username");
    private final PasswordField passwordField = new PasswordField("Password");
    private final PasswordField confirmPasswordField = new PasswordField("Konfirmasi Password");
    private final Button registerButton = new Button("Daftar");
    private final ProgressBar loadingBar = new ProgressBar();

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.authUseCase = authUseCase;
        this.userRepository = userRepository;

        addClassName("auth-page");

        fullNameField.setWidthFull();
        fullNameField.setPlaceholder("Nama lengkap Anda");

        usernameField.setWidthFull();
        usernameField.setPlaceholder("Minimal 3 karakter");

        passwordField.setWidthFull();
        passwordField.setPlaceholder("Minimal 8 karakter");

        confirmPasswordField.setWidthFull();
        confirmPasswordField.setPlaceholder("Ulangi password");

        registerButton.setWidthFull();
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.addClickListener(e -> handleRegister());
        registerButton.addClickShortcut(Key.ENTER);

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);

        H1 heading = new H1("Daftar Akun Kos Putri");
        heading.getStyle().set("margin", "0").set("font-size", "1.5rem");
        Paragraph subtitle = new Paragraph("Buat akun untuk mulai mencatat arus kas Anda.");
        subtitle.getStyle().set("color", "#64748B").set("margin-top", "0.25rem");

        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk di sini", LoginView.class);
        loginLink.addClassName("nav-link");

        VerticalLayout card = new VerticalLayout(
                heading,
                subtitle,
                fullNameField,
                usernameField,
                passwordField,
                confirmPasswordField,
                loadingBar,
                registerButton,
                loginLink
        );
        card.addClassName("auth-card");
        card.setPadding(true);
        card.setSpacing(true);

        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isPresent()) {
            event.forwardTo(DashboardView.class);
        }
    }

    private void handleRegister() {
        loadingBar.setVisible(true);
        registerButton.setEnabled(false);
        try {
            String password = passwordField.getValue();
            String confirm = confirmPasswordField.getValue();
            if (!password.equals(confirm)) {
                throw new ValidationException("Konfirmasi password tidak cocok.");
            }
            authUseCase.register(usernameField.getValue(), password, fullNameField.getValue());
            Notification.show("Registrasi berhasil! Silakan masuk.", 3000, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            UI.getCurrent().navigate(LoginView.class);
        } catch (ValidationException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } finally {
            loadingBar.setVisible(false);
            registerButton.setEnabled(true);
        }
    }
}
