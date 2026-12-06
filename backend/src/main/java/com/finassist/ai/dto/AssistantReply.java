package com.finassist.ai.dto;

import java.util.List;

public record AssistantReply(String content, List<String> toolsUsed, String periodLabel) {
}
