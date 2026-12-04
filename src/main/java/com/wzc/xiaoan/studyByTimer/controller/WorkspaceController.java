package com.wzc.xiaoan.studyByTimer.controller;

import com.wzc.xiaoan.dto.SessionResponse;
import com.wzc.xiaoan.dto.WorkspaceDtos.*;
import com.wzc.xiaoan.studyByTimer.service.impl.CurrentStudyUser;
import com.wzc.xiaoan.studyByTimer.service.impl.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(value = "/study", version = "1")
public class WorkspaceController {
    private final WorkspaceService service;
    private final CurrentStudyUser identity;
    public WorkspaceController(WorkspaceService service, CurrentStudyUser identity) { this.service = service; this.identity = identity; }
    @GetMapping("/tasks")
    public List<TaskInfo> tasks(Authentication auth) { return service.tasks(identity.id(auth)); }
    @PostMapping("/tasks") @ResponseStatus(HttpStatus.CREATED)
    public TaskInfo create(Authentication auth, @Valid @RequestBody CreateTask body) { return service.create(identity.id(auth), body); }
    @PatchMapping("/tasks/{id}/status")
    public TaskInfo status(Authentication auth, @PathVariable Long id, @Valid @RequestBody ChangeTaskStatus body) { return service.status(identity.id(auth), id, body); }
    @PatchMapping("/tasks/{id}")
    public TaskInfo rename(Authentication auth, @PathVariable Long id, @Valid @RequestBody CreateTask body) { return service.rename(identity.id(auth), id, body); }
    @DeleteMapping("/tasks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) { service.delete(identity.id(auth), id); }
    @GetMapping("/tasks/{id}")
    public TaskDetails task(Authentication auth, @PathVariable Long id) { return service.details(identity.id(auth), id); }
    @GetMapping("/calendar")
    public CalendarInfo calendar(Authentication auth, @RequestParam(defaultValue = "America/New_York") String timezone) { return service.calendar(identity.id(auth), timezone); }
    @GetMapping("/days/{date}/sessions")
    public List<SessionResponse> day(Authentication auth, @PathVariable LocalDate date) { return service.day(identity.id(auth), date); }
}
