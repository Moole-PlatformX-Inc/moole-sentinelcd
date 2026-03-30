ALTER TABLE deployment_runs
    ADD COLUMN agent_id UUID,
    ADD COLUMN target_environment VARCHAR(64),
    ADD COLUMN manifest_group_id UUID,
    ADD COLUMN manifest_group_path TEXT,
    ADD COLUMN application_label VARCHAR(64) NOT NULL DEFAULT 'default',
    ADD COLUMN work_item_signature VARCHAR(128);

ALTER TABLE deployment_runs
    ADD CONSTRAINT fk_deployment_runs_agent_id FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE RESTRICT;

ALTER TABLE deployment_runs
    ADD CONSTRAINT fk_deployment_runs_manifest_group_id FOREIGN KEY (manifest_group_id) REFERENCES repository_manifest_groups(id) ON DELETE RESTRICT;

CREATE INDEX idx_deployment_runs_agent_id ON deployment_runs(agent_id);
CREATE INDEX idx_deployment_runs_manifest_group_id ON deployment_runs(manifest_group_id);
