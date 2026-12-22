package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TutorProfileService {

    private final TutorProfileRepository profileRepository;

    public TutorProfileService(TutorProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String email = cleanEmail(request.email());
        // A new tutor has no ID yet, so any existing owner of this email is a conflict.
        checkEmailIsFree(email, null);

        TutorProfile profile = new TutorProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio().trim());
        profile.setTags(cleanTags(request.tags()));
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> findAll() {
        return profileRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = cleanEmail(request.email());
        // Check before the setters: Hibernate may write pending changes to the database before a query.
        checkEmailIsFree(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio().trim());
        profile.setTags(cleanTags(request.tags()));
        return saveProfile(profile);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);

        // Email goes first so the conflict check runs before anything is modified.
        if (request.email() != null) {
            String email = cleanEmail(request.email());
            checkEmailIsFree(email, id);
            profile.setEmail(email);
        }
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }
        if (request.tags() != null) {
            profile.setTags(cleanTags(request.tags()));
        }
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> searchByTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search tag must not be blank");
        }
        return profileRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private TutorProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor profile not found"));
    }

    private void checkEmailIsFree(String email, Long currentId) {
        Optional<TutorProfile> existing = profileRepository.findByEmailIgnoreCase(email);
        // The same ID means the tutor is keeping their own email, which is allowed.
        if (existing.isPresent() && !existing.get().getId().equals(currentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }
    }

    private TutorProfileResponse saveProfile(TutorProfile profile) {
        try {
            // Flush sends the SQL now, so a unique email error happens inside this try block.
            return toResponse(profileRepository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException exception) {
            // Two requests can pass checkEmailIsFree at the same moment; the database stops the second.
            // Email is the only unique column, so a constraint violation here means a duplicate email.
            if (exception.getCause() instanceof ConstraintViolationException) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
            }
            throw exception;
        }
    }

    private String cleanEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> cleanTags(Set<String> tags) {
        Set<String> cleaned = new HashSet<>();
        for (String tag : tags) {
            cleaned.add(tag.trim());
        }
        return cleaned;
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        // Tags load lazily, so they are copied here while the transaction is still open.
        return new TutorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                new HashSet<>(profile.getTags()));
    }
}
