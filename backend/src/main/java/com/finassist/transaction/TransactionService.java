package com.finassist.transaction;

import com.finassist.account.Account;
import com.finassist.account.AccountRepository;
import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import com.finassist.shared.web.PageResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountRepository accountRepository,
                              CategoryRepository categoryRepository,
                              CurrentUser currentUser) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> search(LocalDate from, LocalDate to, UUID categoryId,
                                                    UUID accountId, FinancialType type,
                                                    TransactionStatus status, String search,
                                                    int page, int size, String sort) {
        UUID userId = currentUser.id();
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), to));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (accountId != null) {
                predicates.add(cb.equal(root.get("accountId"), accountId));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("description")), "%" + search.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), resolveSort(sort));
        Page<Transaction> result = transactionRepository.findAll(spec, pageable);
        Map<UUID, Account> accounts = loadAccounts(result.getContent());
        Map<UUID, Category> categories = loadCategories(result.getContent());
        return PageResponse.from(result, t -> toResponse(t, accounts, categories));
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(UUID id) {
        Transaction transaction = find(id);
        return toResponse(transaction, loadAccounts(List.of(transaction)), loadCategories(List.of(transaction)));
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction();
        transaction.setUserId(currentUser.id());
        apply(transaction, request);
        transaction = transactionRepository.save(transaction);
        return toResponse(transaction, loadAccounts(List.of(transaction)), loadCategories(List.of(transaction)));
    }

    @Transactional
    public TransactionResponse update(UUID id, TransactionRequest request) {
        Transaction transaction = find(id);
        apply(transaction, request);
        transaction = transactionRepository.save(transaction);
        return toResponse(transaction, loadAccounts(List.of(transaction)), loadCategories(List.of(transaction)));
    }

    @Transactional
    public void delete(UUID id) {
        Transaction transaction = find(id);
        transaction.setDeletedAt(Instant.now());
        transactionRepository.save(transaction);
    }

    public Transaction find(UUID id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Transação não encontrada."));
        if (!transaction.getUserId().equals(currentUser.id())) {
            throw ApiException.notFound("Transação não encontrada.");
        }
        return transaction;
    }

    private void apply(Transaction transaction, TransactionRequest request) {
        Account account = accountRepository.findByIdAndUserId(request.accountId(), currentUser.id())
                .orElseThrow(() -> ApiException.badRequest("Conta informada não pertence ao usuário."));
        Category category = categoryRepository.findAvailableById(request.categoryId(), currentUser.id())
                .orElseThrow(() -> ApiException.badRequest("Categoria informada não está disponível."));
        if (category.getType() != request.type()) {
            throw ApiException.badRequest("O tipo da categoria não é compatível com o tipo da transação.");
        }
        transaction.setAccountId(account.getId());
        transaction.setCategoryId(category.getId());
        transaction.setDescription(request.description().trim());
        transaction.setAmount(request.amount());
        transaction.setType(request.type());
        transaction.setDate(request.date());
        transaction.setNotes(request.notes());
        transaction.setStatus(request.status() == null ? TransactionStatus.CONFIRMED : request.status());
    }

    private Map<UUID, Account> loadAccounts(List<Transaction> transactions) {
        Set<UUID> ids = transactions.stream().map(Transaction::getAccountId).collect(Collectors.toSet());
        return accountRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Account::getId, a -> a));
    }

    private Map<UUID, Category> loadCategories(List<Transaction> transactions) {
        Set<UUID> ids = transactions.stream().map(Transaction::getCategoryId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, Category> map = new HashMap<>();
        categoryRepository.findAllById(ids).forEach(c -> map.put(c.getId(), c));
        return map;
    }

    private TransactionResponse toResponse(Transaction t, Map<UUID, Account> accounts, Map<UUID, Category> categories) {
        Account account = accounts.get(t.getAccountId());
        Category category = t.getCategoryId() == null ? null : categories.get(t.getCategoryId());
        return new TransactionResponse(t.getId(), t.getDescription(), t.getAmount(), t.getType(), t.getDate(),
                t.getStatus(), t.getNotes(), t.getAccountId(), account == null ? null : account.getName(),
                t.getCategoryId(), category == null ? null : category.getName(),
                category == null ? null : category.getColor(), category == null ? null : category.getIcon(),
                t.getCreatedAt());
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.desc("date"), Sort.Order.desc("createdAt"));
        }
        String[] parts = sort.split(",");
        String property = switch (parts[0]) {
            case "amount", "description", "createdAt", "type", "status" -> parts[0];
            default -> "date";
        };
        Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("asc")
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(new Sort.Order(direction, property), Sort.Order.desc("createdAt"));
    }
}
