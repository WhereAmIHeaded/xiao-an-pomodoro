package com.wzc.xiaoan.contactusinternal.dto;

import com.wzc.xiaoan.contactusinternal.entity.InternalContactMessage;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


/**
 * DTO for {@link InternalContactMessage}
 */
public record InternalContactRequestDto(

    @NotBlank(message = "Email can not be empty")
    @Email(message = "Invalid email address")
    @Size(max = 255, message = "Email must be at most 255 characters")
    String email,

    @NotBlank(message = "Message can not be empty")
    @Size(min = 5, max = 500, message = "Message must be between 5 and 500 characters")
    String message,

    @NotBlank(message = "Name can not be empty")
    @Size(min = 5, max = 30, message = "Name must be between 5 and 30 characters")
    String name,

    @NotBlank(message = "Subject can not be empty")
    @Size(min = 5, max = 150, message = "Subject must be between 5 and 150 characters")
    String subject,

    @NotBlank(message = "Position can not be empty")
    @Size(max = 100, message = "Position must be at most 100 characters")
    String position

){}
