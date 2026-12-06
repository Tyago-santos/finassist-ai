package com.finassist.planning;

import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.dashboard.DashboardResponse;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import com.finassist.user.User;
import com.finassist.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EmergencyFundService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public EmergencyFundService(TransactionRepository transactionRepository,
                                CategoryRepository categoryRepository,
                                UserRepository userRepository,
                                CurrentUser currentUser) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public EmergencyFundResponse get() {
        User user = userRepository.findById(currentUser.id()).orElseThrow();
        return calculate(user);
    }

    @Transactional
    public EmergencyFundResponse update(EmergencyFundRequest request) {
        User user = userRepository.findById(currentUser.id()).orElseThrow();
        user.setEmergencyFundMonths(request.months());
        user.setEmergencyFundSaved(request.savedAmount());
        userRepository.save(user);
        return calculate(user);
    }

    private EmergencyFundResponse calculate(User user) {
        UUID userId = user.getId();
        LocalDate reference = LocalDate.now().withDayOfMonth(1);
        List<DashboardResponse.CategorySlice> slices = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        List<Category> essential = categoryRepository.findAvailable(userId).stream()
                .filter(c -> c.getType() == FinancialType.EXPENSE && c.isEssential()).toList();
        Map<UUID, Category> byId = essential.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        BigDecimal threeMonths = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++) {
            LocalDate start = reference.minusMonths(i);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            List<TransactionRepository.CategoryTotal> totals =
                    transactionRepository.sumByCategory(userId, FinancialType.EXPENSE, start, end);
            for (TransactionRepository.CategoryTotal item : totals) {
                if (item.getCategoryId() != null && byId.containsKey(item.getCategoryId())) {
                    threeMonths = threeMonths.add(item.getTotal());
                    total = total.add(item.getTotal());
                }
            }
        }
        BigDecimal monthlyAverage = threeMonths.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);

        for (Category category : essential) {
            BigDecimal categoryTotal = BigDecimal.ZERO;
            for (int i = 0; i < 3; i++) {
                LocalDate start = reference.minusMonths(i);
                LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
                categoryTotal = categoryTotal.add(transactionRepository.sumExpenseByCategoryAndPeriod(
                        userId, category.getId(), start, end));
            }
            BigDecimal average = categoryTotal.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
            if (average.signum() > 0) {
                slices.add(new DashboardResponse.CategorySlice(category.getId().toString(), category.getName(),
                        category.getColor(), category.getIcon(), average,
                        total.signum() == 0 ? BigDecimal.ZERO : average.multiply(BigDecimal.valueOf(100))
                                .divide(total, 1, RoundingMode.HALF_UP)));
            }
        }

        BigDecimal target = monthlyAverage.multiply(BigDecimal.valueOf(user.getEmergencyFundMonths()));
        BigDecimal saved = user.getEmergencyFundSaved();
        BigDecimal remaining = target.subtract(saved).max(BigDecimal.ZERO);
        BigDecimal progress = target.signum() == 0 ? BigDecimal.ZERO
                : saved.multiply(BigDecimal.valueOf(100)).divide(target, 1, RoundingMode.HALF_UP);
        BigDecimal monthsCovered = monthlyAverage.signum() == 0 ? BigDecimal.ZERO
                : saved.divide(monthlyAverage, 1, RoundingMode.HALF_UP);

        return new EmergencyFundResponse(monthlyAverage, user.getEmergencyFundMonths(), target, saved,
                remaining, progress.min(BigDecimal.valueOf(100)), monthsCovered, slices);
    }
}
