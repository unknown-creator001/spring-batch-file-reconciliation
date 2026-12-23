package learning.reconcile;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ReconciliationTest {
    @Autowired JobLauncher launcher;
    @Autowired Job reconcileJob;
    @Autowired JdbcTemplate jdbc;
    @Autowired FailureSwitch failure;
    @Test void rollsBackFailedChunkAndRestartsFromCheckpoint() throws Exception {
        String key=UUID.randomUUID().toString();
        var params=new JobParametersBuilder().addString("input","samples/settlement.csv").addString("runKey",key).toJobParameters();
        failure.failOnThirdInvoice.set(true);
        var first=launcher.run(reconcileJob,params);
        assertEquals("FAILED",first.getStatus().name());
        assertEquals(2,count(key)); // A3 was inserted but rolled back with the failed transaction.
        var second=launcher.run(reconcileJob,params);
        assertEquals("COMPLETED",second.getStatus().name());
        assertEquals(4,count(key));
        assertEquals("MISMATCH",status(key,"A2"));
        assertEquals("MATCH",status(key,"A3"));
        assertEquals("MISSING_INVOICE",status(key,"A4"));
    }
    int count(String key){return jdbc.queryForObject("select count(*) from reconciliation_result where run_key=?",Integer.class,key);}
    String status(String key,String id){return jdbc.queryForObject("select status from reconciliation_result where run_key=? and invoice_id=?",String.class,key,id);}
}
