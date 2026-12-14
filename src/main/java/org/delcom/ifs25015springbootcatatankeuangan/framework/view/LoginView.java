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
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.framework.auth.AuthSession;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.AuthUseCase;

/**
 * Public login view exposing native HTML input IDs ({@code login-username}, {@code login-password})
 * and {@code login-submit} for browser automation.
 */
@Route("login")
@PageTitle("Masuk | Catatan Keuangan Kos Putri")
public class LoginView extends Main implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final IUserRepository userRepository;

    private final TextField usernameField = new TextField("Username");
    private final PasswordField passwordField = new PasswordField("Password");
    private final Button loginButton = new Button("Masuk");
    private final ProgressBar loadingBar = new ProgressBar();

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.authUseCase = authUseCase;
        this.userRepository = userRepository;

        addClassName("auth-page");

        usernameField.setWidthFull();
        usernameField.setPlaceholder("Masukkan username");
        usernameField.getElement().executeJs("this.inputElement.id = 'login-username'");

        passwordField.setWidthFull();
        passwordField.setPlaceholder("Masukkan password");
        passwordField.getElement().executeJs("this.inputElement.id = 'login-password'");

        loginButton.setId("login-submit");
        loginButton.setWidthFull();
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.addClickListener(e -> handleLogin());
        loginButton.addClickShortcut(Key.ENTER);

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);

        H1 heading = new H1("Masuk Catatan Keuangan Kos Putri");
        heading.getStyle().set("margin", "0").set("font-size", "1.5rem");
        Paragraph subtitle = new Paragraph("Kelola catatan pemasukan, pengeluaran, dan saldo Anda.");
        subtitle.getStyle().set("color", "#64748B").set("margin-top", "0.25rem");

        RouterLink registerLink = new RouterLink("Belum punya akun? Daftar sekarang", RegisterView.class);
        registerLink.addClassName("nav-link");

        VerticalLayout card = new VerticalLayout(
                heading,
                subtitle,
                usernameField,
                passwordField,
                loadingBar,
                loginButton,
                registerLink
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

    private void handleLogin() {
        loadingBar.setVisible(true);
        loginButton.setEnabled(false);
        try {
            User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
            AuthSession.login(user);
            Notification.show("Selamat datang, " + user.getFullName(), 2500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            UI.getCurrent().navigate(DashboardView.class);
        } catch (ValidationException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } finally {
            loadingBar.setVisible(false);
            loginButton.setEnabled(true);
        }
    }
}
