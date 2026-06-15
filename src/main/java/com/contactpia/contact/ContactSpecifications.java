package com.contactpia.contact;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.UUID;

/**
 * Composable JPA specifications for filtering a user's contacts. AND-tag matching
 * uses correlated EXISTS subqueries so pagination counts stay correct (no GROUP BY
 * / HAVING fan-out).
 */
public final class ContactSpecifications {

    private ContactSpecifications() {
    }

    public static Specification<Contact> ownedBy(UUID userId) {
        return (root, query, cb) ->
                cb.equal(root.get("user").get("id"), userId);
    }

    /** Case-insensitive match across name, email, phone and company. */
    public static Specification<Contact> matchesSearch(String search) {
        if (!StringUtils.hasText(search)) {
            return null;
        }
        String like = "%" + search.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), like),
                cb.like(cb.lower(root.get("email")), like),
                cb.like(cb.lower(root.get("phone")), like),
                cb.like(cb.lower(root.get("company")), like));
    }

    public static Specification<Contact> fieldContains(String field, String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String like = "%" + value.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), like);
    }

    public static Specification<Contact> isFavorite(Boolean favorite) {
        if (favorite == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("favorite"), favorite);
    }

    public static Specification<Contact> hasAllTags(Collection<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> {
            Predicate conjunction = cb.conjunction();
            for (String tag : tags) {
                if (!StringUtils.hasText(tag)) {
                    continue;
                }
                Subquery<UUID> sub = query.subquery(UUID.class);
                Root<Contact> subRoot = sub.from(Contact.class);
                sub.select(subRoot.get("id"));
                sub.where(
                        cb.equal(subRoot.get("id"), root.get("id")),
                        cb.equal(cb.lower(subRoot.join("tags")), tag.trim().toLowerCase()));
                conjunction = cb.and(conjunction, cb.exists(sub));
            }
            return conjunction;
        };
    }
}
