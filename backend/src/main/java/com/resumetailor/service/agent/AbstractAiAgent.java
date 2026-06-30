package com.resumetailor.service.agent;

import com.resumetailor.repository.PromptTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractAiAgent<I, O> implements ResumeAgent<I, O> {

    protected final ChatModel chatModel;
    protected final PromptTemplateRepository promptTemplateRepository;

    protected ChatClient buildClient() {
        return ChatClient.builder(chatModel).build();
    }

    protected String callAi(String systemPrompt, String userPrompt) {
        log.debug("Calling AI with agent type: {}", getAgentType());
        return buildClient()
                .prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
    }

    protected String getSystemPrompt() {
        return promptTemplateRepository
                .findByAgentTypeAndActiveTrue(getAgentType())
                .map(t -> t.getTemplateContent())
                .orElse(getDefaultSystemPrompt());
    }

    protected abstract String getDefaultSystemPrompt();
}
