package com.finassist.subscription;

import com.finassist.account.Account;
import com.finassist.account.AccountRepository;
import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final CategoryRepository categoryRepository;
    private final AccountRepository accountRepository;
    private final CurrentUser currentUser;

    public SubscriptionService(SubscriptionRepository subscriptionRepository,
                               CategoryRepository categoryRepository,
                               AccountRepository accountRepository,
                               CurrentUser currentUser) {
        this.subscriptionRepository = subscriptionRepository;
        this.categoryRepository = categoryRepository;
        this.accountRepository = accountRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> list() {
        return subscriptionRepository.findByUserIdOrderByStatusAscNameAsc(currentUser.id())
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public SubscriptionResponse create(SubscriptionRequest request) {
        Subscription subscription = new Subscription();
        subscription.setUserId(currentUser.id());
        apply(subscription, request);
        return toResponse(subscriptionRepository.save(subscription));
    }

    @Transactional
    public SubscriptionResponse update(UUID id, SubscriptionRequest request) {
        Subscription subscription = find(id);
        apply(subscription, request);
        return toResponse(subscriptionRepository.save(subscription));
    }

    @Transactional
    public void cancel(UUID id) {
        Subscription subscription = find(id);
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscriptionRepository.save(subscription);
    }

    @Transactional
    public void delete(UUID id) {
        subscriptionRepository.delete(find(id));
    }

    private void apply(Subscription subscription, SubscriptionRequest request) {
        if (request.categoryId() != null) {
            Category category = categoryRepository.findAvailableById(request.categoryId(), currentUser.id())
                    .orElseThrow(() -> ApiException.badRequest("Categoria não encontrada."));
            subscription.setCategoryId(category.getId());
        } else {
            subscription.setCategoryId(null);
        }
        if (request.accountId() != null) {
            Account account = accountRepository.findByIdAndUserId(request.accountId(), currentUser.id())
                    .orElseThrow(() -> ApiException.badRequest("Conta não encontrada."));
            subscription.setAccountId(account.getId());
        } else {
            subscription.setAccountId(null);
        }
        subscription.setName(request.name().trim());
        subscription.setAmount(request.amount());
        subscription.setFrequency(request.frequency());
        subscription.setBillingDay(request.billingDay());
        subscription.setStatus(request.status() == null ? SubscriptionStatus.ACTIVE : request.status());
    }

    private Subscription find(UUID id) {
        return subscriptionRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Assinatura não encontrada."));
    }

    private SubscriptionResponse toResponse(Subscription subscription) {
        BigDecimal monthly = switch (subscription.getFrequency()) {
            case MONTHLY -> subscription.getAmount();
            case YEARLY -> subscription.getAmount().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
            case WEEKLY -> subscription.getAmount().multiply(BigDecimal.valueOf(52))
                    .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        };
        Category category = subscription.getCategoryId() == null ? null
                : categoryRepository.findById(subscription.getCategoryId()).orElse(null);
        Account account = subscription.getAccountId() == null ? null
                : accountRepository.findById(subscription.getAccountId()).orElse(null);
        return new SubscriptionResponse(subscription.getId(), subscription.getName(), subscription.getAmount(),
                subscription.getFrequency(), subscription.getBillingDay(), subscription.getCategoryId(),
                category == null ? null : category.getName(), subscription.getAccountId(),
                account == null ? null : account.getName(), subscription.getStatus(), monthly,
                monthly.multiply(BigDecimal.valueOf(12)), nextBillingDate(subscription.getBillingDay()));
    }

    private LocalDate nextBillingDate(int billingDay) {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        int day = Math.min(billingDay, month.lengthOfMonth());
        LocalDate candidate = month.atDay(day);
        if (candidate.isBefore(today)) {
            month = month.plusMonths(1);
            candidate = month.atDay(Math.min(billingDay, month.lengthOfMonth()));
        }
        return candidate;
    }
}
