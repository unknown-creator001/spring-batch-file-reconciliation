# Restartable file reconciliation

Reconcile a settlement CSV against invoice amounts using Spring Batch, PostgreSQL, chunk transactions, and durable job metadata.

## Starter branch

Implement the TODOs before consulting the reference. Tests intentionally fail until complete.

## Learning workflow

Use **starter** to implement the commented TODOs independently. **main** is the full reference. Read LEARNING.md and practice each milestone before looking at the solution. The supplied tests compile in starter but intentionally fail until implementation.

Requirements: Java 17+, Maven 3.9 recommended, Git, terminal/IDE. Docker with Compose v2 is also required.

    git clone https://github.com/unknown-creator001/spring-batch-file-reconciliation.git
    cd spring-batch-file-reconciliation
    git switch starter
    git switch -c my-learning

    docker compose up -d --wait
    mvn verify
    mvn spring-boot:run -Dspring-boot.run.arguments="--app.run=true --app.input=samples/settlement.csv --app.run-key=demo-1"
    docker compose exec postgres psql -U learner -d reconciliation -c 'select * from reconciliation_result order by invoice_id'
    docker compose down -v

Use mvn verify to run the automated tests and create a build. GitHub Actions verifies main and compiles starter. Commit each completed milestone on your learning branch.

## Boundaries

The input file is a trusted local immutable snapshot with a unique invoice ID per row. Bad syntax fails the run; legitimate mismatches are business results, not technical failures. No real financial data.

Educational use only, synthetic data only. Never deploy tutorial credentials or unauthenticated services to public networks.
