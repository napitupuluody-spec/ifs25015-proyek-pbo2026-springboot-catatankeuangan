package org.delcom.ifs25015springbootcatatankeuangan;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot and Vaadin application entrypoint for Catatan Keuangan.
 */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PWA(name = "Catatan Keuangan Kos Putri", shortName = "Kos Putri", iconPath = "icons/icon.png")
public class App implements AppShellConfigurator {

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.setPageTitle("Catatan Keuangan Kos Putri");
        settings.addMetaTag(
                "description",
                "Aplikasi manajemen catatan keuangan untuk mengelola pemasukan, pengeluaran, dan saldo."
        );
    }

    /**
     * Loads {@code .env} and starts the Spring Boot application.
     *
     * @param args CLI arguments
     */
    public static void main(String[] args) {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}
