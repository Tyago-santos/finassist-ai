package com.finassist.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "Moeda deve ter 3 letras maiúsculas, ex: BRL") String currency,
        @NotBlank @Size(max = 10) String locale,
        @NotBlank @Pattern(regexp = "dark|light", message = "Tema deve ser dark ou light") String theme,
        @Min(1) @Max(24) int emergencyFundMonths
) {
}
