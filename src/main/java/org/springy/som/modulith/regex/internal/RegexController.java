package org.springy.som.modulith.regex.internal;

import org.springy.som.modulith.regex.api.RegexMapper;
import org.springy.som.modulith.regex.api.RegexSnapshotView;
import org.springy.som.modulith.regex.api.RegexSubmissionView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(path = "/api/v1/agent-regex", produces = "application/json")
public class RegexController {
    private final RegexService regexService;

    public RegexController(RegexService regexService) {
        this.regexService = regexService;
    }

    @GetMapping
    public RegexSnapshotView load(@RequestParam(name = "deployment", required = false) String deployment) {
        return RegexMapper.toSnapshotView(regexService.load(deployment));
    }

    @PostMapping(consumes = "application/json")
    public RegexSubmissionView submit(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(name = "If-Match", required = false) String expectedRevision,
            @RequestBody(required = false) Map<String, Object> body) {
        return RegexMapper.toSubmissionView(regexService.submit(idempotencyKey, expectedRevision, body));
    }
}
