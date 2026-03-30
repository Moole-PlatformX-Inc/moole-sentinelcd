ALTER TABLE repository_scan_runs
    ADD COLUMN IF NOT EXISTS total_repos INTEGER,
    ADD COLUMN IF NOT EXISTS processed_repos INTEGER,
    ADD COLUMN IF NOT EXISTS success_repos INTEGER,
    ADD COLUMN IF NOT EXISTS failed_repos INTEGER;
