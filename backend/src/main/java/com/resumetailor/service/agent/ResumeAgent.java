package com.resumetailor.service.agent;

import com.resumetailor.domain.enums.AgentType;

public interface ResumeAgent<I, O> {

    O execute(I input);

    AgentType getAgentType();
}
