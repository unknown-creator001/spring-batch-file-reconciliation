package learning.reconcile;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.*;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.stereotype.Component;

record Settlement(String invoiceId,BigDecimal amount){}
record Reconciled(String invoiceId,BigDecimal expected,BigDecimal actual,String status){}

/** One-shot failure injection for learning rollback/restart, never enabled by default. */
@Component
class FailureSwitch {
    final AtomicBoolean failOnThirdInvoice = new AtomicBoolean(false);
}

@Configuration
class BatchConfig {
    @Bean
    Job reconcileJob(JobRepository repository,Step reconcileStep) {
        // A Job describes work; a JobInstance identifies a logical run by identifying parameters.
        return new JobBuilder("reconcileJob",repository).start(reconcileStep).build();
    }
    @Bean
    Step reconcileStep(JobRepository repository,PlatformTransactionManager transactionManager,
        FlatFileItemReader<Settlement> settlementReader,ItemProcessor<Settlement,Reconciled> processor,
        ItemWriter<Reconciled> resultWriter) {
        // Two items per transaction. On failure, already committed chunks stay committed.
        return new StepBuilder("reconcileStep",repository).<Settlement,Reconciled>chunk(2)
            .transactionManager(transactionManager).reader(settlementReader).processor(processor)
            .writer(resultWriter).build();
    }
    @Bean @StepScope
    FlatFileItemReader<Settlement> settlementReader(@Value("#{jobParameters['input']}") String file) {
        // Step scope resolves parameters only when a step starts. saveState persists the read position.
        return new FlatFileItemReaderBuilder<Settlement>().name("settlementReader")
            .resource(new FileSystemResource(file)).linesToSkip(1).strict(true).saveState(true)
            .delimited().names("invoice_id","amount").fieldSetMapper(fields -> {
                String id=fields.readString("invoice_id");
                BigDecimal amount=fields.readBigDecimal("amount");
                if(!id.matches("[A-Z0-9]{1,30}") || amount.signum()<0 || amount.scale()>2)
                    throw new IllegalArgumentException("Invalid settlement row");
                return new Settlement(id,amount);
            }).build();
    }
    @Bean
    ItemProcessor<Settlement,Reconciled> processor(JdbcTemplate jdbc) {
        return row -> reconcile(row,jdbc);
    }
    Reconciled reconcile(Settlement row,JdbcTemplate jdbc) {
        // A missing invoice and a mismatch are valid outcomes. Do not throw or silently skip them.
        var amounts=jdbc.query("select amount from invoice where id=?",(rs,n)->rs.getBigDecimal(1),row.invoiceId());
        BigDecimal expected=amounts.isEmpty()?null:amounts.get(0);
        String status=expected==null?"MISSING_INVOICE":expected.compareTo(row.amount())==0?"MATCH":"MISMATCH";
        return new Reconciled(row.invoiceId(),expected,row.amount(),status);
    }
    @Bean @StepScope
    ItemWriter<Reconciled> resultWriter(JdbcTemplate jdbc,FailureSwitch failure,@Value("#{jobParameters['runKey']}") String runKey) {
        return chunk -> {
            for(Reconciled row:chunk.getItems()) {
                writeResult(jdbc,runKey,row);
                // Inject a failure AFTER a write to prove that the transaction rolls back.
                if(row.invoiceId().equals("A3") && failure.failOnThirdInvoice.compareAndSet(true,false))
                    throw new IllegalStateException("Deliberately injected one-shot failure");
            }
        };
    }
    void writeResult(JdbcTemplate jdbc,String key,Reconciled row) {
        // Unique key + upsert make replay of a result idempotent for this immutable input.
        jdbc.update("""
            insert into reconciliation_result(run_key,invoice_id,expected,actual,status) values(?,?,?,?,?)
            on conflict(run_key,invoice_id) do update set expected=excluded.expected,actual=excluded.actual,status=excluded.status
            """,key,row.invoiceId(),row.expected(),row.actual(),row.status());
    }
}
