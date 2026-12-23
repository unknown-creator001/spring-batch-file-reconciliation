# Study guide
1. Read samples/settlement.csv and V1 migration. Predict each result; use BigDecimal.compareTo (scale differs in equals).
2. Trace Job -> Step -> ItemReader -> ItemProcessor -> ItemWriter. Explain each Spring bean and StepScope.
3. Complete reconcile and writeResult in starter; keep missing invoices separate from corrupt inputs.
4. Run mvn verify with PostgreSQL. The test injects a failure in chunk two, checks the rollback and resumes with the same parameters.
5. Inspect BATCH_JOB_INSTANCE, BATCH_JOB_EXECUTION, BATCH_STEP_EXECUTION and BATCH_STEP_EXECUTION_CONTEXT via psql. Compare execution and instance IDs. Why does changing runKey start a different instance?
6. Experiment: create malformed input under a new runKey. Verify failure and inspect logs. Do NOT modify an input file under a previously committed job instance; the checkpoint refers to the original file.
7. Stretch: add input checksum validation, rejection file, controlled skip/retry policy and metrics. Decide business rejection vs non-retryable syntax vs transient infrastructure error; never retry forever.
Exit criteria: demonstrate chunk commit/rollback and restart, explain idempotent writes and transaction boundaries.
