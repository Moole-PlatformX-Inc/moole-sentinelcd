CREATE TABLE deployment_run_steps (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    deployment_run_id UUID NOT NULL REFERENCES deployment_runs(id) ON DELETE CASCADE,
    step_order INT NOT NULL,
    step_type VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    message TEXT,
    started_at TIMESTAMP WITH TIME ZONE,
    finished_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_deployment_run_step_order UNIQUE (deployment_run_id, step_order)
);

CREATE INDEX idx_deployment_run_steps_run_id ON deployment_run_steps(deployment_run_id);
