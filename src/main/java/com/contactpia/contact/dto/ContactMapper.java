package com.contactpia.contact.dto;

import com.contactpia.contact.Contact;

import java.util.TreeSet;

public final class ContactMapper {

    private ContactMapper() {
    }

    public static ContactResponse toResponse(Contact c) {
        return new ContactResponse(
                c.getId(),
                c.getName(),
                c.getPhone(),
                c.getEmail(),
                c.getCompany(),
                c.getAddress(),
                c.getNotes(),
                c.isFavorite(),
                new TreeSet<>(c.getTags()),
                c.getCreatedAt(),
                c.getUpdatedAt());
    }
}
