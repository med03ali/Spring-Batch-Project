package ma.ac.emi.demo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.*;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.batch.test.JobRepositoryTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBatchTest
@SpringBootTest
class DemoApplicationTests {

    // This is the bean for your "BillingJob"
    @Autowired
    private Job job;

    // This is the utility to run your job in the test
    @Autowired
    private JobLauncherTestUtils jobLauncherTestUtils;

    // This is the utility to clean up batch metadata
    @Autowired
    private JobRepositoryTestUtils jobRepositoryTestUtils;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void setUp() {
        // Clear batch metadata
        this.jobRepositoryTestUtils.removeJobExecutions();
        // Clear business data
        JdbcTestUtils.deleteFromTables(this.jdbcTemplate, "BILLING_DATA");
    }

    @AfterEach
    public void tearDown() throws Exception {
        // Clean up the business data
        JdbcTestUtils.deleteFromTables(jdbcTemplate, "BILLING_DATA");

        // Clean up the batch job metadata
        jobRepositoryTestUtils.removeJobExecutions();

        // Clean up files created by the test
        Files.deleteIfExists(Paths.get("staging", "billing-2023-01.csv"));
        Files.deleteIfExists(Paths.get("staging", "billing-report-2023-01.csv"));
    }

    @Test
    void testJobExecution() throws Exception {
        // given
        // 1. Set the Job in the launcher
        this.jobLauncherTestUtils.setJob(job);

        // 2. Create the parameters
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("input.file", "input/billing-2023-01.csv") // Make sure this file exists in /input
                .addString("output.file", "staging/billing-report-2023-01.csv")
                .addJobParameter("data.year", 2023, Integer.class)
                .addJobParameter("data.month", 1, Integer.class)
                .toJobParameters();

        // when
        // 3. Launch the job using the test utility
        JobExecution jobExecution = jobLauncherTestUtils.launchJob(jobParameters);

        // then
        // 4. Assert the job completed successfully
        Assertions.assertEquals(BatchStatus.COMPLETED, jobExecution.getStatus());

        // 5. (Optional but recommended) Assert side-effects
        Assertions.assertTrue(Files.exists(Paths.get("staging/billing-report-2023-01.csv")));
        int rowsInDb = JdbcTestUtils.countRowsInTable(jdbcTemplate, "BILLING_DATA");
        // You would check here for the actual number of rows in your test file
        Assertions.assertTrue(rowsInDb > 0);
    }
}