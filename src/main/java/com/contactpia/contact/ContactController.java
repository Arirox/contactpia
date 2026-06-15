package com.contactpia.contact;

import com.contactpia.common.dto.PagedResponse;
import com.contactpia.contact.dto.ContactRequest;
import com.contactpia.contact.dto.ContactResponse;
import com.contactpia.security.SecurityUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@RestController
@RequestMapping("/api/v1/contacts")
public class ContactController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTABLE =
            Set.of("name", "email", "company", "favorite", "createdAt", "updatedAt");

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public PagedResponse<ContactResponse> list(
            @AuthenticationPrincipal SecurityUser principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Boolean favorite,
            @RequestParam(required = false) List<String> tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {

        ContactSearchCriteria criteria = new ContactSearchCriteria(
                search, name, email, phone, favorite,
                tag == null ? null : Set.copyOf(tag));
        Pageable pageable = buildPageable(page, size, sort);
        Page<ContactResponse> result = contactService.search(principal.getId(), criteria, pageable);
        return PagedResponse.from(result, Function.identity());
    }

    @GetMapping("/{id}")
    public ContactResponse get(@AuthenticationPrincipal SecurityUser principal,
                               @PathVariable UUID id) {
        return contactService.getResponse(principal.getId(), id);
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody ContactRequest request) {
        ContactResponse created = contactService.create(principal.getId(), request);
        URI location = UriComponentsBuilder.fromPath("/api/v1/contacts/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ContactResponse update(@AuthenticationPrincipal SecurityUser principal,
                                  @PathVariable UUID id,
                                  @Valid @RequestBody ContactRequest request) {
        return contactService.update(principal.getId(), id, request);
    }

    @PatchMapping("/{id}/favorite")
    public ContactResponse setFavorite(@AuthenticationPrincipal SecurityUser principal,
                                       @PathVariable UUID id,
                                       @RequestParam boolean value) {
        return contactService.setFavorite(principal.getId(), id, value);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal SecurityUser principal,
                                       @PathVariable UUID id) {
        contactService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    private Pageable buildPageable(int page, int size, String sort) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        String[] parts = sort.split(",");
        String property = parts.length > 0 && SORTABLE.contains(parts[0].trim())
                ? parts[0].trim() : "createdAt";
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(safePage, safeSize, Sort.by(direction, property));
    }
}
