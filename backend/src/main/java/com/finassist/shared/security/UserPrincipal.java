package com.finassist.shared.security;

import java.security.Principal;
import java.util.UUID;

public record UserPrincipal(UUID id, String email, String name) implements Principal {
    @Override
    public String getName() {
        return email;
    }
}
