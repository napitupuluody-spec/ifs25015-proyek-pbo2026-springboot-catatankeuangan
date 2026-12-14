package org.delcom.ifs25015springbootcatatankeuangan.config;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.DebtPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.KosPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcDebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcTenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.storage.FileStorage;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IDebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IFinanceAiService;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.AuthUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceAiUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinancialHealthUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.TenantUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RentUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.SampleDataSeeder;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.time.LocalDate;

/**
 * Spring Composition Root wiring domain ports, JDBC/AI/storage adapters, and use cases.
 */
@Configuration
public class AppConfig {

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ITransactionRepository transactionRepository(DataSource dataSource) {
        return new JdbcTransactionRepository(dataSource);
    }

    @Bean
    public IDebtRepository debtRepository(DataSource dataSource) {
        return new JdbcDebtRepository(dataSource);
    }

    @Bean
    public IRoomRepository roomRepository(DataSource dataSource) {
        return new JdbcRoomRepository(dataSource);
    }

    @Bean
    public ITenantRepository tenantRepository(DataSource dataSource) {
        return new JdbcTenantRepository(dataSource);
    }

    @Bean
    public IRentPaymentRepository rentPaymentRepository(DataSource dataSource) {
        return new JdbcRentPaymentRepository(dataSource);
    }

    @Bean
    public IFinanceAiService financeAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String apiKey,
            @Value("${app.openai.model:}") String model
    ) {
        return new OpenAiFinanceService(endpoint, apiKey, model);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public FinanceUseCase financeUseCase(ITransactionRepository transactionRepository) {
        return new FinanceUseCase(transactionRepository);
    }

    @Bean
    public DebtUseCase debtUseCase(IDebtRepository debtRepository, FinanceUseCase financeUseCase) {
        return new DebtUseCase(debtRepository, financeUseCase);
    }

    @Bean
    public RoomUseCase roomUseCase(IRoomRepository roomRepository, ITenantRepository tenantRepository) {
        return new RoomUseCase(roomRepository, tenantRepository);
    }

    @Bean
    public TenantUseCase tenantUseCase(
            ITenantRepository tenantRepository,
            IRoomRepository roomRepository,
            IRentPaymentRepository rentPaymentRepository
    ) {
        return new TenantUseCase(tenantRepository, roomRepository, rentPaymentRepository);
    }

    @Bean
    public RentUseCase rentUseCase(
            IRentPaymentRepository rentPaymentRepository,
            ITenantRepository tenantRepository,
            IRoomRepository roomRepository,
            FinanceUseCase financeUseCase
    ) {
        return new RentUseCase(rentPaymentRepository, tenantRepository, roomRepository, financeUseCase);
    }

    @Bean
    public DashboardUseCase dashboardUseCase(
            ITransactionRepository transactionRepository,
            IRoomRepository roomRepository,
            ITenantRepository tenantRepository,
            RentUseCase rentUseCase
    ) {
        return new DashboardUseCase(transactionRepository, roomRepository, tenantRepository, rentUseCase);
    }

    @Bean
    public FinancialHealthUseCase financialHealthUseCase(
            ITransactionRepository transactionRepository,
            DebtUseCase debtUseCase
    ) {
        return new FinancialHealthUseCase(transactionRepository, debtUseCase);
    }

    @Bean
    public FinanceAiUseCase financeAiUseCase(IFinanceAiService financeAiService, FinanceUseCase financeUseCase) {
        return new FinanceAiUseCase(financeAiService, financeUseCase);
    }

    @Bean
    public FinancePresenter financePresenter() {
        return new FinancePresenter();
    }

    @Bean
    public DebtPresenter debtPresenter() {
        return new DebtPresenter();
    }

    @Bean
    public KosPresenter kosPresenter() {
        return new KosPresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public SampleDataSeeder sampleDataSeeder(
            FinanceUseCase financeUseCase,
            DebtUseCase debtUseCase,
            RoomUseCase roomUseCase,
            TenantUseCase tenantUseCase,
            RentUseCase rentUseCase,
            @Value("${app.seed-sample-data:true}") boolean enabled
    ) {
        return new SampleDataSeeder(financeUseCase, debtUseCase, roomUseCase, tenantUseCase, rentUseCase, enabled);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            SampleDataSeeder sampleDataSeeder,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword
    ) {
        return args -> {
            User admin = authUseCase.ensureRootAdmin(rootUsername, rootPassword);
            sampleDataSeeder.seed(admin.getId(), LocalDate.now());
        };
    }

    @Bean
    public WebMvcConfigurer uploadsResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String uri = fileStorage.getRootDir().toUri().toString();
                String location = uri.endsWith("/") ? uri : uri + "/";
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(location);
            }
        };
    }
}
