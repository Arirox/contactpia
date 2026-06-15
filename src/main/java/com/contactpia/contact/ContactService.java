package com.contactpia.contact;

import com.contactpia.common.exception.ResourceNotFoundException;
import com.contactpia.contact.dto.ContactMapper;
import com.contactpia.contact.dto.ContactRequest;
import com.contactpia.contact.dto.ContactResponse;
import com.contactpia.user.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Contact CRUD, always scoped to the owning user. Free-text input is sanitized
 * before persistence; ownership checks return 404 (never reveal another user's
 * resource exists).
 */
@Service
@Transactional
public class ContactService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    public ContactService(ContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    /**
     * Maps to {@link ContactResponse} inside the read transaction so lazy
     * collections (tags) load while the session is open (open-in-view is off).
     */
    @Transactional(readOnly = true)
    public Page<ContactResponse> search(UUID userId, ContactSearchCriteria criteria, Pageable pageable) {
        Specification<Contact> spec = Specification.where(ContactSpecifications.ownedBy(userId))
                .and(ContactSpecifications.matchesSearch(criteria.search()))
                .and(ContactSpecifications.fieldContains("name", criteria.name()))
                .and(ContactSpecifications.fieldContains("email", criteria.email()))
                .and(ContactSpecifications.fieldContains("phone", criteria.phone()))
                .and(ContactSpecifications.isFavorite(criteria.favorite()))
                .and(ContactSpecifications.hasAllTags(criteria.tags()));
        return contactRepository.findAll(spec, pageable).map(ContactMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Contact get(UUID userId, UUID id) {
        return contactRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
    }

    /** Cached single-contact read (Redis), keyed per user + contact. */
    @Transactional(readOnly = true)
    @Cacheable(value = "contacts", key = "#userId + ':' + #id")
    public ContactResponse getResponse(UUID userId, UUID id) {
        return ContactMapper.toResponse(get(userId, id));
    }

    public ContactResponse create(UUID userId, ContactRequest req) {
        Contact contact = new Contact();
        contact.setUser(userRepository.getReferenceById(userId));
        apply(contact, req);
        return ContactMapper.toResponse(contactRepository.save(contact));
    }

    @CacheEvict(value = "contacts", key = "#userId + ':' + #id")
    public ContactResponse update(UUID userId, UUID id, ContactRequest req) {
        Contact contact = get(userId, id);
        apply(contact, req);
        return ContactMapper.toResponse(contactRepository.save(contact));
    }

    @CacheEvict(value = "contacts", key = "#userId + ':' + #id")
    public ContactResponse setFavorite(UUID userId, UUID id, boolean favorite) {
        Contact contact = get(userId, id);
        contact.getTags().size(); // initialize lazy tags before mapping
        contact.setFavorite(favorite);
        return ContactMapper.toResponse(contactRepository.save(contact));
    }

    @CacheEvict(value = "contacts", key = "#userId + ':' + #id")
    public void delete(UUID userId, UUID id) {
        Contact contact = get(userId, id);
        contactRepository.delete(contact);
    }

    private void apply(Contact contact, ContactRequest req) {
        contact.setName(sanitize(req.name()));
        contact.setPhone(sanitize(req.phone()));
        contact.setEmail(sanitize(req.email()));
        contact.setCompany(sanitize(req.company()));
        contact.setAddress(sanitize(req.address()));
        contact.setNotes(sanitize(req.notes()));
        if (req.favorite() != null) {
            contact.setFavorite(req.favorite());
        }
        contact.setTags(normalizeTags(req.tags()));
    }

    /** Trims and strips control characters to avoid storing malformed/garbage input. */
    private String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private Set<String> normalizeTags(Set<String> tags) {
        if (tags == null) {
            return new HashSet<>();
        }
        List<String> cleaned = tags.stream()
                .map(this::sanitize)
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.toLowerCase())
                .collect(Collectors.toList());
        return new HashSet<>(cleaned);
    }
}
