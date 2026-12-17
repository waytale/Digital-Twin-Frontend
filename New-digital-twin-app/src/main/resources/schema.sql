CREATE TABLE IF NOT EXISTS request_data (
                                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                                            request_type TEXT,
                                            timestamp TEXT,
                                            vms_count INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS vm_data (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       core_processing_power REAL NOT NULL,
                                       cpu INTEGER NOT NULL,
                                       data_since_last_save INTEGER NOT NULL,
                                       name TEXT,
                                       network_traffic INTEGER NOT NULL,
                                       price_per_tick REAL NOT NULL,
                                       ram INTEGER NOT NULL,
                                       req_disk INTEGER NOT NULL,
                                       startup_process INTEGER NOT NULL,
                                       status TEXT,
                                       type TEXT,
                                       usage REAL NOT NULL,
                                       request_data_id INTEGER,
                                       FOREIGN KEY (request_data_id) REFERENCES request_data(id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS experiment (
                                       experiment_id TEXT PRIMARY KEY NOT NULL,
                                       status TEXT NOT NULL,
                                       created_at TEXT NOT NULL,
                                       updated_at TEXT,
                                       error_message TEXT,
                                       display_name TEXT,
                                       scenario_duration_seconds INTEGER NOT NULL DEFAULT 60,
                                       prediction_configuration_id INTEGER,
                                       simulation_configuration_id INTEGER
);

CREATE TABLE IF NOT EXISTS experiment_name_sequence (
                                       profile_name TEXT PRIMARY KEY NOT NULL,
                                       last_number INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS experiment_vm (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       name TEXT NOT NULL,
                                       cpu_cores INTEGER NOT NULL,
                                       memory_mb INTEGER NOT NULL,
                                       compute_capacity REAL NOT NULL,
                                       seed INTEGER NOT NULL,
                                       bandwidth_kbps REAL NOT NULL,
                                       latency_ms REAL NOT NULL,
                                       packet_loss_percent REAL NOT NULL,
                                       request_rate_per_second REAL NOT NULL,
                                       load_profile_id TEXT,
                                       experiment_id TEXT,
                                       FOREIGN KEY (experiment_id) REFERENCES experiment(experiment_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS load_profile (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       profile_id TEXT NOT NULL,
                                       name TEXT NOT NULL,
                                       description TEXT,
                                       type TEXT NOT NULL,
                                       duration_seconds INTEGER NOT NULL,
                                       sampling_seconds INTEGER NOT NULL,
                                       start_load REAL NOT NULL,
                                       end_load REAL NOT NULL,
                                       spike_count INTEGER NOT NULL,
                                       spike_duration_seconds INTEGER NOT NULL,
                                       spike_intensity REAL NOT NULL,
                                       randomness REAL NOT NULL,
                                       spike_start_seconds TEXT,
                                       random_min_load REAL NOT NULL DEFAULT 0,
                                       random_max_load REAL NOT NULL DEFAULT 100,
                                       random_seed INTEGER NOT NULL DEFAULT 0,
                                       experiment_id TEXT NOT NULL,
                                       FOREIGN KEY (experiment_id) REFERENCES experiment(experiment_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS load_profile_spike_start (
                                       load_profile_id INTEGER NOT NULL,
                                       start_second REAL NOT NULL,
                                       FOREIGN KEY (load_profile_id) REFERENCES load_profile(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS prediction_configuration (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       based_on_last INTEGER NOT NULL,
                                       prediction_length INTEGER NOT NULL,
                                       model_type TEXT,
                                       threshold REAL NOT NULL,
                                       feature_name TEXT
);

CREATE TABLE IF NOT EXISTS simulation_configuration (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       baseline_enabled INTEGER NOT NULL,
                                       prediction_without_scaling_enabled INTEGER NOT NULL,
                                       prediction_with_scaling_enabled INTEGER NOT NULL,
                                       physical_machine_count INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS simulation_run (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       simulation_type TEXT NOT NULL,
                                       status TEXT NOT NULL,
                                       started_at TEXT NOT NULL,
                                       completed_at TEXT,
                                       error_message TEXT,
                                       runtime_ms REAL,
                                       total_iot_cost_usd REAL,
                                       total_energy_consumption_kwh REAL,
                                       total_moved_data_mb REAL,
                                       total_vm_tasks_simulated INTEGER,
                                       number_of_vms_utilized INTEGER,
                                       average_task_completion_time_ms REAL,
                                       task_completion_time_p95_ms REAL,
                                       overdue_task_count INTEGER,
                                       overdue_task_rate REAL,
                                       task_deadline_ms INTEGER,
                                       task_completion_time_distribution_json TEXT,
                                       experiment_id TEXT,
                                       FOREIGN KEY (experiment_id) REFERENCES experiment(experiment_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS generated_load_sample (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       experiment_id TEXT NOT NULL,
                                       vm_name TEXT NOT NULL,
                                       timestamp TEXT NOT NULL,
                                       elapsed_seconds REAL NOT NULL,
                                       load REAL NOT NULL,
                                       FOREIGN KEY (experiment_id) REFERENCES experiment(experiment_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS prediction_result (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       experiment_id TEXT NOT NULL,
                                       model_type TEXT NOT NULL,
                                       prediction_json TEXT NOT NULL,
                                       created_at TEXT NOT NULL,
                                       FOREIGN KEY (experiment_id) REFERENCES experiment(experiment_id) ON DELETE CASCADE
);
