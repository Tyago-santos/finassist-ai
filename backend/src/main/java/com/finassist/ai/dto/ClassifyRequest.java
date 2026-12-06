package com.finassist.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClassifyRequest(@NotBlank @Size(max = 500) String text) {
}
