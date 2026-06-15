package com.contactpia.contact;

import java.util.Set;

/** Bundles the optional contact search/filter parameters. */
public record ContactSearchCriteria(
        String search,
        String name,
        String email,
        String phone,
        Boolean favorite,
        Set<String> tags
) {
}
