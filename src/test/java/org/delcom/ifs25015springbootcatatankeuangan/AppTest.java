package org.delcom.ifs25015springbootcatatankeuangan;

import com.vaadin.flow.server.AppShellSettings;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.storage.FileStorage;
import org.delcom.ifs25015springbootcatatankeuangan.config.AppConfig;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IFinanceAiService;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.AuthUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceAiUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    @Autowired
    private IUserRepository userRepository;
    @Autowired
    private ITransactionRepository transactionRepository;
    @Autowired
    private IFinanceAiService financeAiService;
    @Autowired
    private AuthUseCase authUseCase;
    @Autowired
    private UserUseCase userUseCase;
    @Autowired
    private FinanceUseCase financeUseCase;
    @Autowired
    private FinanceAiUseCase financeAiUseCase;
    @Autowired
    private FinancePresenter financePresenter;
    @Autowired
    private FileStorage fileStorage;

    @Test
    void contextLoadsAndSeedsRootAdmin() {
        assertNotNull(userRepository);
        assertNotNull(transactionRepository);
        assertNotNull(financeAiService);
        assertNotNull(authUseCase);
        assertNotNull(userUseCase);
        assertNotNull(financeUseCase);
        assertNotNull(financeAiUseCase);
        assertNotNull(financePresenter);
        assertNotNull(fileStorage);
        assertTrue(userRepository.findByUsername("admin").isPresent());
    }

    @Test
    void coversAppMainAndUploadResourceHandlerBranches(@TempDir Path tempDir) {
        new App();
        App.main(new String[]{
                "--spring.main.web-application-type=none",
                "--spring.profiles.active=test",
                "--spring.main.register-shutdown-hook=false",
                "--spring.autoconfigure.exclude="
                        + "com.vaadin.flow.spring.SpringBootAutoConfiguration,"
                        + "com.vaadin.flow.spring.SpringSecurityAutoConfiguration,"
                        + "com.vaadin.flow.spring.VaadinApplicationConfiguration,"
                        + "com.vaadin.flow.spring.VaadinScopesConfig,"
                        + "com.vaadin.flow.spring.VaadinServletConfiguration"
        });

        AppConfig config = new AppConfig();
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler("/uploads/**")).thenReturn(registration);
        when(registration.addResourceLocations(any(String[].class))).thenReturn(registration);

        config.uploadsResourceConfigurer(new FileStorage(tempDir.toString())).addResourceHandlers(registry);
        config.uploadsResourceConfigurer(new FileStorage(tempDir.resolve("nonexistent-dir").toString()))
                .addResourceHandlers(registry);
        verify(registry, org.mockito.Mockito.times(2)).addResourceHandler(anyString());

        AppShellSettings shellSettings = mock(AppShellSettings.class);
        new App().configurePage(shellSettings);
        verify(shellSettings).setPageTitle("Catatan Keuangan Kos Putri");
        verify(shellSettings).addMetaTag(anyString(), anyString());
    }
}
