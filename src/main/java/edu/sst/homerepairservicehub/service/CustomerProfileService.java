package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository profileRepo;

    public CustomerProfileService(CustomerProfileRepository profileRepo) {
        this.profileRepo = profileRepo;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = request.email().trim();
        assertEmailFree(email, null);

        CustomerProfile saved = saveCheckingEmail(
                new CustomerProfile(
                        request.name().trim(),
                        email,
                        request.description().trim(),
                        normalizeTags(request.tags())
                ),
                email
        );
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return profileRepo.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        return mapToResponse(loadProfile(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile current = loadProfile(id);
        String email = request.email().trim();
        assertEmailFree(email, id);

        current.setName(request.name().trim());
        current.setEmail(email);
        current.setDescription(request.description().trim());
        current.setTags(normalizeTags(request.tags()));

        return mapToResponse(saveCheckingEmail(current, email));
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile current = loadProfile(id);
        String emailForConflict = current.getEmail();

        if (request.name() != null) {
            current.setName(notBlankTrimmed(request.name(), "Name"));
        }
        if (request.email() != null) {
            String nextEmail = notBlankTrimmed(request.email(), "Email");
            assertEmailFree(nextEmail, id);
            current.setEmail(nextEmail);
            emailForConflict = nextEmail;
        }
        if (request.description() != null) {
            current.setDescription(notBlankTrimmed(request.description(), "Description"));
        }
        if (request.tags() != null) {
            current.setTags(normalizeTags(request.tags()));
        }

        return mapToResponse(saveCheckingEmail(current, emailForConflict));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag parameter must not be blank");
        }
        return profileRepo.findDistinctByTag(tag.trim()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private CustomerProfile loadProfile(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile ID must be positive");
        }
        return profileRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "CustomerProfile not found: " + id));
    }

    private void assertEmailFree(String email, Long excludeId) {
        profileRepo.findByEmailIgnoreCase(email).ifPresent(match -> {
            if (excludeId == null || !match.getId().equals(excludeId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Email already in use: " + email);
            }
        });
    }

    private CustomerProfile saveCheckingEmail(CustomerProfile entity, String email) {
        try {
            return profileRepo.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already in use: " + email);
        }
    }

    private static String notBlankTrimmed(String raw, String field) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must not be blank");
        }
        return trimmed;
    }

    static Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Map<String, String> deduped = new LinkedHashMap<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not contain blank values");
            }
            String trimmed = tag.trim();
            deduped.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(deduped.values());
    }

    private CustomerProfileResponse mapToResponse(CustomerProfile entity) {
        return new CustomerProfileResponse(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getDescription(),
                List.copyOf(entity.getTags())
        );
    }
}
