# Restartable file reconciliation

Reconcile a settlement CSV against invoice amounts using Spring Batch, PostgreSQL, chunk transactions, and durable job metadata.

**Using IntelliJ IDEA Community Edition?** [Jump to the local setup and run guide](#run-locally-in-intellij-idea-community-edition).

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

## Run locally in IntelliJ IDEA Community Edition

### 1. Open the project and choose a branch

1. Install **IntelliJ IDEA Community Edition**, Git, and a JDK (Java 17 is the tested baseline; use it for the most reproducible experience). In IntelliJ, select **File → Project Structure → Project**, choose a JDK, and set the language level to 17 (or SDK default if it is 17).
2. On the Welcome screen, choose **Get from VCS / Clone Repository** (or **File → New → Project from Version Control**). Paste `https://github.com/unknown-creator001/spring-batch-file-reconciliation.git`, select a local directory, and click **Clone**. If already cloned, open the checked-out folder instead.
3. Start on **main** to run the working example. Use the Git branch widget to select `main`, then pull the latest changes. When ready to solve it yourself, select `starter` (or use the Terminal: `git switch starter`), create your own branch with `git switch -c my-learning`, and keep your changes there. If you already have uncommitted work, commit or stash it before switching. TODO methods and failing behavior/tests on starter are intentional.
4. If IntelliJ has not imported the Maven project, choose **File → Open**, select the repository's root `pom.xml`, and open as a project. Alternatively, right-click `pom.xml` and select **Add as Maven Project** if shown. Wait for indexing and dependency downloads. In the **Maven** tool window, click **Reload All Maven Projects** if dependencies are red. Set Maven importer/runner JDK to Java 17 in **Settings/Preferences → Build, Execution, Deployment → Build Tools → Maven** if necessary. Use bundled Maven from the tool window or install Maven 3.9+ for the `mvn` terminal commands (`mvn -version`).

### 2. Run from IntelliJ

Use a standard **Application** run configuration, not a Spring Boot-specific configuration. Community Edition supports running the Java entry point and debugging it without an Ultimate license. Open the entry point listed below and click the green triangle next to `public static void main(String[] args)` → **Run**. For a reusable configuration, choose **Run → Edit Configurations → + → Application**, select the listed Main class, the Java 17 SDK, and the module containing that class. Set **Working directory** to the repository root (the folder containing this README). If fields are hidden, use **Modify options**. The **Program arguments** field is for application/CLI arguments, not VM options.

Start Docker and PostgreSQL from IntelliJ Terminal:
```bash
docker compose up -d --wait postgres
docker compose ps
```
Database `reconciliation` (5432) and Flyway configuration are already supplied.

- Main class: `learning.reconcile.Application`
- Program arguments: `--app.run=true --app.input=samples/settlement.csv --app.run-key=demo-1`
- Environment variables: leave blank unless specified below.
- Press **Run**. Wait for the Spring Boot startup message in the Run console. This is a batch job rather than an HTTP server.

### 3. Try the application

This is a command-line Spring Batch job. Set the Program arguments shown above and keep the working directory at the repository root (input path is relative). Run and wait for the job completion. Inspect results in Terminal:
```bash
docker compose exec postgres psql -U learner -d reconciliation -c 'select * from reconciliation_result order by invoice_id'
```
Expect four rows: two MATCH, one MISMATCH, and one MISSING_INVOICE. To start a new completed job again, change run key (e.g. demo-2). A completed job cannot be restarted using the same identifying parameters; a failed job can be restarted with the same key/input. Do not modify the original file between restart attempts. Use [LEARNING.md](LEARNING.md) and the integration test to see chunk rollback/restart. No HTTP endpoint is available.

### 4. Test and debug

- In the Project window, expand `src/test/java` (or the listed service modules' test folders). Right-click the test class or test method and choose **Run**. Alternatively open the Maven tool window and run the root **Lifecycle → test**, or run `mvn test` / `mvn verify` in IntelliJ's Terminal from the root.
- Click the gutter beside a line of business logic to place a breakpoint. Run the Application configuration using **Debug** (bug icon). Trigger the same console action or HTTP request; inspect variables, step over/into methods and resume. Use Run/Stop to terminate. Tests on main should pass with any stated infrastructure running; tests on starter intentionally fail until the TODOs are implemented.

### 5. Troubleshooting and cleanup

- **Red imports / unresolved dependencies:** check the JDK, reload Maven and let dependency downloads finish; run `mvn clean test` from the repository root if Maven is installed.
- **Unexpected TODO / UnsupportedOperationException:** verify the branch. To play with the complete app, run `main`; do not delete or overwrite your learning branch.
- **No console output:** check the Run console; click inside it to type if the program is interactive.
- **Docker or database connection error:** launch Docker Desktop (or compatible Docker Engine with Compose v2), check `docker compose ps` and `docker compose logs` from the correct repo, and confirm ports are free. Stop the other projects' containers before starting this stack.
- Stop the Java process(es) with IntelliJ's Stop button, then run `docker compose down` in Terminal. Only use `docker compose down -v` when you explicitly want to delete this lab's local volumes/data; it is destructive. Use synthetic data only.


See also [JetBrains: Run applications](https://www.jetbrains.com/help/idea/running-applications.html) and [Run configuration arguments and environment variables](https://www.jetbrains.com/help/idea/program-arguments-and-environment-variables.html).
