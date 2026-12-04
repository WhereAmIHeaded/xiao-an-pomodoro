package com.wzc.xiaoan.contactus.controller;

import com.wzc.xiaoan.contactus.dto.ContactRequestDto;
import com.wzc.xiaoan.contactus.service.IContactService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/contacts/public", version = "1")
@RequiredArgsConstructor
public class ContactController {

    private final IContactService contactService;

    @PostMapping
    public ResponseEntity<String> addContactMessage(
            @RequestBody @Valid ContactRequestDto contactRequest) {
        boolean isSaved = contactService.saveContactMessage(contactRequest);
        if (isSaved) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("success to save contactUsMessage");
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("failed to save contactUsMessage");
    }

    @GetMapping(version = "1.0")
    public ResponseEntity<String> fetchOpenContacts(@RequestParam
                                                    @Validated @NotBlank(message = "Status can not be blank")
                                                    @Size(min = 4,message = "Status lenght should be of minimum 4 chars") String status) {
        return ResponseEntity.ok("These are the contacts with the given status: " + status);
    }
}
