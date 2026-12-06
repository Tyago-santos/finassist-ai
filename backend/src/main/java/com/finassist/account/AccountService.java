package com.finassist.account;

import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUser currentUser;

    public AccountService(AccountRepository accountRepository,
                          TransactionRepository transactionRepository,
                          CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> list() {
        return accountRepository.findByUserIdOrderByArchivedAscNameAsc(currentUser.id())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    public AccountResponse create(AccountRequest request) {
        UUID userId = currentUser.id();
        if (accountRepository.existsByUserIdAndNameIgnoreCaseAndArchivedFalse(userId, request.name())) {
            throw ApiException.conflict("Já existe uma conta ativa com este nome.");
        }
        Account account = new Account();
        account.setUserId(userId);
        apply(account, request);
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public AccountResponse update(UUID id, AccountRequest request) {
        Account account = find(id);
        apply(account, request);
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public void archive(UUID id, boolean archived) {
        Account account = find(id);
        account.setArchived(archived);
        accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public BigDecimal currentBalance(Account account) {
        BigDecimal income = transactionRepository.sumByAccountAndType(
                account.getId(), account.getUserId(), FinancialType.INCOME);
        BigDecimal expense = transactionRepository.sumByAccountAndType(
                account.getId(), account.getUserId(), FinancialType.EXPENSE);
        return account.getInitialBalance().add(income).subtract(expense);
    }

    public Account find(UUID id) {
        return accountRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Conta não encontrada."));
    }

    private void apply(Account account, AccountRequest request) {
        account.setName(request.name().trim());
        account.setType(request.type());
        account.setInitialBalance(request.initialBalance());
        account.setColor(request.color() == null || request.color().isBlank() ? "#48d890" : request.color());
        account.setIcon(request.icon());
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(account.getId(), account.getName(), account.getType(),
                account.getInitialBalance(), currentBalance(account), account.getColor(),
                account.getIcon(), account.isArchived());
    }
}
