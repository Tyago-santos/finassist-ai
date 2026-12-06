package com.finassist.config;

import com.finassist.account.Account;
import com.finassist.account.AccountRepository;
import com.finassist.account.AccountType;
import com.finassist.asset.Asset;
import com.finassist.asset.AssetRepository;
import com.finassist.budget.Budget;
import com.finassist.budget.BudgetRepository;
import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.debt.Debt;
import com.finassist.debt.DebtRepository;
import com.finassist.debt.DebtStatus;
import com.finassist.goal.FinancialGoal;
import com.finassist.goal.GoalRepository;
import com.finassist.goal.GoalStatus;
import com.finassist.journal.FinancialJournal;
import com.finassist.journal.JournalRepository;
import com.finassist.shared.domain.FinancialType;
import com.finassist.subscription.Frequency;
import com.finassist.subscription.Subscription;
import com.finassist.subscription.SubscriptionRepository;
import com.finassist.subscription.SubscriptionStatus;
import com.finassist.transaction.Transaction;
import com.finassist.transaction.TransactionRepository;
import com.finassist.transaction.TransactionStatus;
import com.finassist.user.User;
import com.finassist.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "finassist.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    public static final String DEMO_EMAIL = "tiago@finassist.ai";
    public static final String DEMO_PASSWORD = "FinAssist@123";

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final GoalRepository goalRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final DebtRepository debtRepository;
    private final AssetRepository assetRepository;
    private final JournalRepository journalRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository userRepository,
                          AccountRepository accountRepository,
                          CategoryRepository categoryRepository,
                          TransactionRepository transactionRepository,
                          BudgetRepository budgetRepository,
                          GoalRepository goalRepository,
                          SubscriptionRepository subscriptionRepository,
                          DebtRepository debtRepository,
                          AssetRepository assetRepository,
                          JournalRepository journalRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
        this.goalRepository = goalRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.debtRepository = debtRepository;
        this.assetRepository = assetRepository;
        this.journalRepository = journalRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            return;
        }

        User user = new User();
        user.setName("Tiago Santos");
        user.setEmail(DEMO_EMAIL);
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setEmergencyFundMonths(6);
        user.setEmergencyFundSaved(new BigDecimal("2000.00"));
        user = userRepository.save(user);

        Account checking = account("Conta Corrente", AccountType.CHECKING, "300.00", "#48d890", user.getId());
        account("Poupança", AccountType.SAVINGS, "0.00", "#20b880", user.getId());
        account("Carteira Digital", AccountType.DIGITAL_WALLET, "0.00", "#88d048", user.getId());

        Map<String, Category> categories = categoryRepository.findAll().stream()
                .filter(c -> c.getUserId() == null)
                .collect(Collectors.toMap(c -> c.getType() + ":" + c.getName(), Function.identity()));

        LocalDate reference = LocalDate.now().withDayOfMonth(1);

        // Meses anteriores: receitas de 3.500 e despesas de 2.500 -> resultado de 1.000/mês
        for (int i = 5; i >= 1; i--) {
            LocalDate month = reference.minusMonths(i);
            transaction(user.getId(), checking.getId(), categories, "Salário", FinancialType.INCOME,
                    "3500.00", month.withDayOfMonth(5), "Salário mensal");
            seedExpenses(user.getId(), checking.getId(), categories, month,
                    "1000.00", "700.00", "350.00", "250.00", "100.00", "100.00");
        }

        // Mês atual: receitas de 5.500 e despesas de 2.350
        transaction(user.getId(), checking.getId(), categories, "Salário", FinancialType.INCOME,
                "5000.00", reference.withDayOfMonth(5), "Salário mensal");
        transaction(user.getId(), checking.getId(), categories, "Freelance", FinancialType.INCOME,
                "500.00", reference.withDayOfMonth(12), "Projeto de consultoria");

        Transaction aluguel = transaction(user.getId(), checking.getId(), categories, "Moradia", FinancialType.EXPENSE,
                "752.00", reference.withDayOfMonth(10), "Aluguel");
        transaction(user.getId(), checking.getId(), categories, "Alimentação", FinancialType.EXPENSE,
                "400.00", reference.withDayOfMonth(8), "Supermercado");
        Transaction restaurante = transaction(user.getId(), checking.getId(), categories, "Alimentação",
                FinancialType.EXPENSE, "158.00", reference.withDayOfMonth(14), "Jantar com amigos");
        transaction(user.getId(), checking.getId(), categories, "Alimentação", FinancialType.EXPENSE,
                "100.00", reference.withDayOfMonth(18), "Padaria");
        transaction(user.getId(), checking.getId(), categories, "Transporte", FinancialType.EXPENSE,
                "250.00", reference.withDayOfMonth(6), "Combustível");
        transaction(user.getId(), checking.getId(), categories, "Transporte", FinancialType.EXPENSE,
                "173.00", reference.withDayOfMonth(16), "Uber");
        transaction(user.getId(), checking.getId(), categories, "Lazer", FinancialType.EXPENSE,
                "82.00", reference.withDayOfMonth(20), "Cinema");
        transaction(user.getId(), checking.getId(), categories, "Lazer", FinancialType.EXPENSE,
                "200.00", reference.withDayOfMonth(22), "Passeio de fim de semana");
        transaction(user.getId(), checking.getId(), categories, "Saúde", FinancialType.EXPENSE,
                "141.00", reference.withDayOfMonth(11), "Farmácia");
        transaction(user.getId(), checking.getId(), categories, "Outros", FinancialType.EXPENSE,
                "94.00", reference.withDayOfMonth(24), "Presente");

        budget(user.getId(), categories.get("EXPENSE:Alimentação").getId(), reference, "700.00");
        budget(user.getId(), categories.get("EXPENSE:Moradia").getId(), reference, "800.00");
        budget(user.getId(), categories.get("EXPENSE:Transporte").getId(), reference, "500.00");
        budget(user.getId(), categories.get("EXPENSE:Lazer").getId(), reference, "300.00");

        FinancialGoal goal = new FinancialGoal();
        goal.setUserId(user.getId());
        goal.setName("Viagem dos Sonhos");
        goal.setDescription("Uma viagem em família para o litoral.");
        goal.setTargetAmount(new BigDecimal("4000.00"));
        goal.setSavedAmount(new BigDecimal("1200.00"));
        goal.setDeadline(LocalDate.now().plusMonths(6));
        goal.setStatus(GoalStatus.ACTIVE);
        goalRepository.save(goal);

        subscription(user.getId(), checking.getId(), categories.get("EXPENSE:Assinaturas").getId(),
                "Netflix", "39.90", Frequency.MONTHLY, 15);
        subscription(user.getId(), checking.getId(), categories.get("EXPENSE:Assinaturas").getId(),
                "Spotify", "21.90", Frequency.MONTHLY, 8);
        subscription(user.getId(), checking.getId(), categories.get("EXPENSE:Assinaturas").getId(),
                "Academia", "119.90", Frequency.MONTHLY, 5);
        subscription(user.getId(), checking.getId(), categories.get("EXPENSE:Assinaturas").getId(),
                "Internet", "99.90", Frequency.MONTHLY, 12);

        Debt debt = new Debt();
        debt.setUserId(user.getId());
        debt.setName("Empréstimo pessoal");
        debt.setCreditor("Banco Digital");
        debt.setOriginalAmount(new BigDecimal("6000.00"));
        debt.setOutstandingAmount(new BigDecimal("4200.00"));
        debt.setInterestRate(new BigDecimal("1.5000"));
        debt.setInstallments(12);
        debt.setInstallmentAmount(new BigDecimal("550.00"));
        debt.setDueDate(LocalDate.now().plusDays(10));
        debt.setStatus(DebtStatus.ACTIVE);
        debtRepository.save(debt);

        Asset notebook = new Asset();
        notebook.setUserId(user.getId());
        notebook.setName("Notebook");
        notebook.setType("PROPERTY");
        notebook.setValue(new BigDecimal("4500.00"));
        notebook.setNotes("Equipamento de trabalho");
        assetRepository.save(notebook);

        journal(user.getId(), aluguel.getId(), "Moradia", true, "Contrato de aluguel mensal.");
        journal(user.getId(), restaurante.getId(), "Saída com amigos", false,
                "Gasto não planejado no meio do mês.");

        log.info("Dados de demonstração criados: {} / {}", DEMO_EMAIL, DEMO_PASSWORD);
    }

    private Account account(String name, AccountType type, String balance, String color, UUID userId) {
        Account account = new Account();
        account.setUserId(userId);
        account.setName(name);
        account.setType(type);
        account.setInitialBalance(new BigDecimal(balance));
        account.setColor(color);
        return accountRepository.save(account);
    }

    private void seedExpenses(UUID userId, UUID accountId, Map<String, Category> categories, LocalDate month,
                              String moradia, String alimentacao, String transporte, String lazer,
                              String saude, String outros) {
        transaction(userId, accountId, categories, "Moradia", FinancialType.EXPENSE, moradia,
                month.withDayOfMonth(10), "Aluguel");
        transaction(userId, accountId, categories, "Alimentação", FinancialType.EXPENSE, alimentacao,
                month.withDayOfMonth(8), "Supermercado");
        transaction(userId, accountId, categories, "Transporte", FinancialType.EXPENSE, transporte,
                month.withDayOfMonth(6), "Combustível");
        transaction(userId, accountId, categories, "Lazer", FinancialType.EXPENSE, lazer,
                month.withDayOfMonth(20), "Lazer");
        transaction(userId, accountId, categories, "Saúde", FinancialType.EXPENSE, saude,
                month.withDayOfMonth(11), "Farmácia");
        transaction(userId, accountId, categories, "Outros", FinancialType.EXPENSE, outros,
                month.withDayOfMonth(24), "Outros gastos");
    }

    private Transaction transaction(UUID userId, UUID accountId, Map<String, Category> categories,
                                    String categoryName, FinancialType type, String amount,
                                    LocalDate date, String description) {
        Category category = categories.get(type + ":" + categoryName);
        Transaction transaction = new Transaction();
        transaction.setUserId(userId);
        transaction.setAccountId(accountId);
        transaction.setCategoryId(category == null ? null : category.getId());
        transaction.setDescription(description);
        transaction.setAmount(new BigDecimal(amount));
        transaction.setType(type);
        transaction.setDate(date);
        transaction.setStatus(TransactionStatus.CONFIRMED);
        return transactionRepository.save(transaction);
    }

    private void budget(UUID userId, UUID categoryId, LocalDate month, String limit) {
        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(categoryId);
        budget.setReferenceMonth(month);
        budget.setLimitAmount(new BigDecimal(limit));
        budgetRepository.save(budget);
    }

    private void subscription(UUID userId, UUID accountId, UUID categoryId, String name,
                              String amount, Frequency frequency, int billingDay) {
        Subscription subscription = new Subscription();
        subscription.setUserId(userId);
        subscription.setAccountId(accountId);
        subscription.setCategoryId(categoryId);
        subscription.setName(name);
        subscription.setAmount(new BigDecimal(amount));
        subscription.setFrequency(frequency);
        subscription.setBillingDay(billingDay);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscriptionRepository.save(subscription);
    }

    private void journal(UUID userId, UUID transactionId, String reason, boolean planned, String notes) {
        FinancialJournal entry = new FinancialJournal();
        entry.setUserId(userId);
        entry.setTransactionId(transactionId);
        entry.setReason(reason);
        entry.setPlanned(planned);
        entry.setNotes(notes);
        journalRepository.save(entry);
    }
}
