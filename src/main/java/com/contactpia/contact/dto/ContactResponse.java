package com.contactpia.contact.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ContactResponse(
        UUID id,
        String name,
        String phone,
        String email,
        String company,
        String address,
        String notes,
        boolean favorite,
        Set<String> tags,
        Instant createdAt,
        Instant updatedAt
) {
}
