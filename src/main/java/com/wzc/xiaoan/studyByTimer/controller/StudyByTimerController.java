package com.wzc.xiaoan.studyByTimer.controller;
import com.wzc.xiaoan.dto.*;
import com.wzc.xiaoan.studyByTimer.service.impl.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping(value="/study", version="1")
@RequiredArgsConstructor
public class StudyByTimerController {
    private final StudyByTimerServiceImpl service;
    private final CurrentStudyUser identity;
    @PostMapping("/sessions")
    public SessionResponse save(Authentication auth, @Valid @RequestBody SaveSessionDto body) {
        return service.save(identity.id(auth),body);
    }
    @GetMapping("/sessions/submissions/{submissionId}")
    public SessionResponse submission(Authentication auth,@PathVariable String submissionId) {
        return service.submission(identity.id(auth),submissionId);
    }
    @GetMapping("/sessions/{id}")
    public SessionResponse get(Authentication auth,@PathVariable Long id) { return service.get(identity.id(auth),id); }

    @PatchMapping("/sessions/{id}")
    public SessionResponse update(Authentication auth, @PathVariable Long id,
                                  @Valid @RequestBody UpdateSessionRequestDto body) {
        return service.updateSession(identity.id(auth), id, body);
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) {
        service.deleteSession(identity.id(auth), id);
    }

    @PutMapping("/sessions/{id}/metadata")
    public SessionResponse edit(Authentication auth,@PathVariable Long id,@Valid @RequestBody EditSessionRequestDto body) {
        return service.editSession(identity.id(auth),id,body);
    }
}
