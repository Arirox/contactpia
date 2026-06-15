package com.contactpia.contact.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Inbound contact payload. Bean Validation enforces structure; the service layer
 * trims/sanitizes free-text fields before persistence.
 */
public record ContactRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String phone,
        @Email @Size(max = 254) String email,
        @Size(max = 150) String company,
        @Size(max = 255) String address,
        @Size(max = 2000) String notes,
        Boolean favorite,
        Set<@Size(max = 50) String> tags
) {
}
