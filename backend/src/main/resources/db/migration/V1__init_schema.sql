-- Resume Sessions
CREATE TABLE resume_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_name VARCHAR(255),
    original_filename VARCHAR(255),
    file_path VARCHAR(512),
    file_type VARCHAR(20),
    raw_resume_text TEXT,
    job_description TEXT,
    job_title VARCHAR(255),
    company_name VARCHAR(255),
    custom_prompt TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Resume Versions
CREATE TABLE resume_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id UUID NOT NULL REFERENCES resume_sessions(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    optimized_content TEXT,
    ats_score INTEGER,
    match_score INTEGER,
    reasoning TEXT,
    pdf_path VARCHAR(512),
    docx_path VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (session_id, version_number)
);

-- Agent Results
CREATE TABLE agent_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_id UUID NOT NULL REFERENCES resume_versions(id) ON DELETE CASCADE,
    agent_type VARCHAR(50) NOT NULL,
    input_data TEXT,
    output_data TEXT,
    execution_time_ms BIGINT,
    success BOOLEAN NOT NULL DEFAULT FALSE,
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Prompt Templates
CREATE TABLE prompt_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    agent_type VARCHAR(50) NOT NULL,
    template_content TEXT NOT NULL,
    version VARCHAR(20),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_resume_sessions_status ON resume_sessions(status);
CREATE INDEX idx_resume_sessions_created_at ON resume_sessions(created_at DESC);
CREATE INDEX idx_resume_versions_session_id ON resume_versions(session_id);
CREATE INDEX idx_agent_results_version_id ON agent_results(version_id);
CREATE INDEX idx_prompt_templates_agent_type ON prompt_templates(agent_type);
