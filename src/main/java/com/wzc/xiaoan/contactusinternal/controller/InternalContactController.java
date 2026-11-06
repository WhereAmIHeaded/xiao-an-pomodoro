package com.wzc.xiaoan.contactusinternal.controller;

import com.wzc.xiaoan.contactusinternal.dto.InternalContactRequestDto;
import com.wzc.xiaoan.contactusinternal.service.IInternalContactService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/contacts/internal", version = "1")
@RequiredArgsConstructor
public class InternalContactController {

    private final IInternalContactService contactService;

    @PostMapping
    public ResponseEntity<String> addInternalContactMessage(
            @RequestBody @Valid InternalContactRequestDto contactRequest) {
        boolean isSaved = contactService.saveInternalContactMessage(contactRequest);
        if (isSaved) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("success to save internalContactUsMessage");
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("failed to save internalContactUsMessage");
    }

    @GetMapping(version = "1.0")
    public ResponseEntity<String> fetchOpenContacts(@RequestParam
                                                    @Validated @NotBlank(message = "Status can not be blank")
                                                    @Size(min = 4,message = "Status length should be of minimum 4 chars") String status) {
        return ResponseEntity.ok("These are the contacts with the given status: " + status);
    }
}
