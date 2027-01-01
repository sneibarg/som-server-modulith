package org.springy.som.modulith.regex.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springy.som.modulith.regex.api.RegexMapper;
import org.springy.som.modulith.regex.api.RegexSnapshot;
import org.springy.som.modulith.regex.api.RegexSubmission;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegexControllerTest {
    @Mock
    private RegexService regexService;

    @InjectMocks
    private RegexController regexController;

    @Test
    void load_returnsTheSnapshotView() {
        RegexDocument document = new RegexDocument();
        document.setName("experience");
        RegexSnapshot snapshot = new RegexSnapshot("test-world", 1, 1, 4, List.of(document));
        when(regexService.load("test-world")).thenReturn(snapshot);

        assertThat(regexController.load("test-world")).isEqualTo(RegexMapper.toSnapshotView(snapshot));
    }

    @Test
    void submit_returnsTheSubmissionView() {
        RegexDocument document = new RegexDocument();
        document.setName("experience");
        Map<String, Object> body = Map.of("name", "experience");
        RegexSubmission submission = new RegexSubmission(3, document);
        when(regexService.submit("key-1", "2", body)).thenReturn(submission);

        assertThat(regexController.submit("key-1", "2", body)).isEqualTo(RegexMapper.toSubmissionView(submission));
    }
}
