package com.finassist.user;

import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public UserService(UserRepository userRepository, CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        return UserResponse.from(getCurrent());
    }

    @Transactional
    public UserResponse update(UpdateProfileRequest request) {
        User user = getCurrent();
        if (!user.getEmail().equalsIgnoreCase(request.email())
                && userRepository.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("Este e-mail já está em uso.");
        }
        user.setName(request.name());
        user.setEmail(request.email().trim().toLowerCase());
        user.setCurrency(request.currency());
        user.setLocale(request.locale());
        user.setTheme(request.theme());
        user.setEmergencyFundMonths(request.emergencyFundMonths());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void deleteAccount() {
        User user = getCurrent();
        user.setDeletedAt(Instant.now());
        user.setName("Conta removida");
        user.setEmail("removed-" + UUID.randomUUID() + "@finassist.local");
        user.setPasswordHash("{noop}removed");
        userRepository.save(user);
    }

    public User getCurrent() {
        return userRepository.findByIdAndDeletedAtIsNull(currentUser.id())
                .orElseThrow(() -> ApiException.unauthorized("Usuário não encontrado."));
    }
}
