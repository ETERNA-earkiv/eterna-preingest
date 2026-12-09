package se.eterna.commons.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.fasterxml.jackson.databind.ObjectMapper;
import se.eterna.commons.ingest.IngestOptions;
import se.eterna.commons.ingest.IngestResult;
import se.eterna.commons.ingest.IngestService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.io.TempDir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private EternaClient mockClient;

    private IngestService ingestService;

    @BeforeEach
    void setUp() {
        ingestService = new IngestService(mockClient);
    }

    @Test
    void ingest_successfulFlow_returnsSuccess() throws Exception {
        var transfer = new TransferResource("id1", "test.zip", "/path", "uuid-1");
        var pendingJob = new IngestJob("job-1", "Test", "CREATED", new IngestJob.JobStats(0.0));
        var completedJob = new IngestJob("job-1", "Test", "COMPLETED", new IngestJob.JobStats(100.0));
        var options = IngestOptions.defaults("parent-aip-id");

        when(mockClient.uploadZip(eq("test.zip"), any(), any())).thenReturn(transfer);
        when(mockClient.createJob(List.of("uuid-1"), options)).thenReturn(pendingJob);
        when(mockClient.getJob("job-1"))
            .thenReturn(pendingJob)
            .thenReturn(completedJob);

        Path zip = Files.createTempFile(tempDir, "test", ".zip");
        IngestResult result = ingestService.ingest("test.zip", zip, options, null);

        assertThat(result).isInstanceOf(IngestResult.Success.class);
        assertThat(((IngestResult.Success) result).jobId()).isEqualTo("job-1");
        verify(mockClient).uploadZip(eq("test.zip"), any(), any());
        verify(mockClient).createJob(List.of("uuid-1"), options);
    }

    @Test
    void ingest_failedJob_returnsFailure() throws Exception {
        var transfer = new TransferResource("id1", "test.zip", "/path", "uuid-1");
        var failedJob = new IngestJob("job-2", "Test", "FAILED_DURING_INGEST", new IngestJob.JobStats(50.0));
        var options = IngestOptions.defaults("parent-aip-id");

        when(mockClient.uploadZip(any(), any(), any())).thenReturn(transfer);
        when(mockClient.createJob(any(), any())).thenReturn(
            new IngestJob("job-2", "Test", "STARTED", new IngestJob.JobStats(0.0))
        );
        when(mockClient.getJob("job-2")).thenReturn(failedJob);

        Path zip = Files.createTempFile(tempDir, "test", ".zip");
        IngestResult result = ingestService.ingest("test.zip", zip, options, null);

        assertThat(result).isInstanceOf(IngestResult.Failure.class);
        assertThat(((IngestResult.Failure) result).jobId()).isEqualTo("job-2");
    }

    @Test
    void ingestOptions_toPluginParameters_containsRequiredKeys() {
        var opts = IngestOptions.defaults("parent-123");
        var params = opts.toPluginParameters();

        assertThat(params).containsKey("parameter.parent_id");
        assertThat(params.get("parameter.parent_id")).isEqualTo("parent-123");
        assertThat(params).containsKey("parameter.do_file_format_identification");
        assertThat(params).containsKey("parameter.sip_to_aip_class");
        assertThat(params).containsEntry("parameter.do_auto_accept", "true");
        assertThat(params).doesNotContainKeys("parameter.accept", "parameter.reporting_class");
    }

    @Test
    void ingestJob_terminalStates_identifiedCorrectly() {
        assertThat(new IngestJob("j", "n", "COMPLETED", new IngestJob.JobStats(100.0)).isTerminal()).isTrue();
        assertThat(new IngestJob("j", "n", "FAILED", new IngestJob.JobStats(0.0)).isTerminal()).isTrue();
        assertThat(new IngestJob("j", "n", "FAILED_TO_COMPLETE", new IngestJob.JobStats(0.0)).isTerminal()).isTrue();
        assertThat(new IngestJob("j", "n", "FAILED_DURING_CREATION", new IngestJob.JobStats(0.0)).isTerminal()).isTrue();
        assertThat(new IngestJob("j", "n", "FAILED_DURING_INGEST", new IngestJob.JobStats(0.0)).isTerminal()).isTrue();
        assertThat(new IngestJob("j", "n", "STARTED", new IngestJob.JobStats(50.0)).isTerminal()).isFalse();
        assertThat(new IngestJob("j", "n", "CREATED", new IngestJob.JobStats(0.0)).isTerminal()).isFalse();
    }

    @Test
    void ingestJob_deserializesEternaJobStatsCompletionPercentage() throws Exception {
        String json = """
            {
              "id": "job-4",
              "name": "Ingest",
              "state": "STARTED",
              "jobStats": {
                "completionPercentage": 75
              }
            }
            """;

        IngestJob job = new ObjectMapper().readValue(json, IngestJob.class);

        assertThat(job.id()).isEqualTo("job-4");
        assertThat(job.percentageCompleted()).isEqualTo(75);
    }

    @Test
    void awaitCompletion_timeout_returnsFailure() {
        when(mockClient.getJob("job-3"))
            .thenReturn(new IngestJob("job-3", "Test", "STARTED", new IngestJob.JobStats(50.0)));

        IngestResult result = ingestService.awaitCompletion(
            "job-3", Duration.ofMillis(10), Duration.ofMillis(50)
        );

        assertThat(result).isInstanceOf(IngestResult.Failure.class);
        assertThat(((IngestResult.Failure) result).errorMessage()).contains("Timeout");
    }
}
