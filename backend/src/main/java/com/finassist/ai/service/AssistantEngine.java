package com.finassist.ai.service;

import com.finassist.ai.dto.AssistantReply;

public interface AssistantEngine {
    AssistantReply answer(String question);
}
