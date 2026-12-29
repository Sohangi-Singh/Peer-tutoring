package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TutorProfileService {

    private final TutorProfileRepository profileRepository;

    public TutorProfileService(TutorProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String email = lowercase(request.email());
        // A new tutor has no ID yet, so any existing owner of this email is a conflict.
        checkEmailIsFree(email, null);

        TutorProfile profile = new TutorProfile();
        setDetails(profile, request.name(), email, request.bio(), request.tags());
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse findAll(int page, int size) {
        return toPageResponse(profileRepository.findAll(ServiceRules.pageSortedById(page, size)), page);
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = lowercase(request.email());
        // Check before the setters: Hibernate may write pending changes to the database before a query.
        checkEmailIsFree(email, id);

        setDetails(profile, request.name(), email, request.bio(), request.tags());
        return saveProfile(profile);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);

        // A null here means the field was left out of the JSON, so the old value stays.
        // Validation has already rejected explicit nulls, so get() always has a value here.
        String email = profile.getEmail();
        if (request.getEmail() != null) {
            email = lowercase(request.getEmail().get());
            checkEmailIsFree(email, id);
        }
        String name = request.getName() == null ? profile.getName() : request.getName().get();
        String bio = request.getBio() == null ? profile.getBio() : request.getBio().get();
        List<String> tags = request.getTags() == null ? List.copyOf(profile.getTags()) : request.getTags().get();

        setDetails(profile, name, email, bio, tags);
        return saveProfile(profile);
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse searchByTag(String tag, int page, int size) {
        ServiceRules.checkSearchTag(tag);
        return toPageResponse(
                profileRepository.findDistinctByTag(tag.trim(), ServiceRules.pageSortedById(page, size)), page);
    }

    private TutorProfile getProfile(Long id) {
        return profileRepository.findById(id).orElseThrow(() -> new TutorProfileNotFoundException(id));
    }

    private void setDetails(TutorProfile profile, String name, String email, String bio, List<String> tags) {
        ServiceRules.checkStorable(name);
        ServiceRules.checkStorable(bio);
        tags.forEach(ServiceRules::checkStorable);

        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(new HashSet<>(tags));
    }

    private void checkEmailIsFree(String email, Long currentId) {
        ServiceRules.checkStorable(email);
        Optional<TutorProfile> existing = profileRepository.findByEmailIgnoreCase(email);
        // The same ID means the tutor is keeping their own email, which is allowed.
        if (existing.isPresent() && !existing.get().getId().equals(currentId)) {
            throw new DuplicateTutorProfileEmailException(email);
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
                throw new DuplicateTutorProfileEmailException(profile.getEmail());
            }
            throw exception;
        }
    }

    private String lowercase(String email) {
        return email.toLowerCase(Locale.ROOT);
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

    private TutorProfilePageResponse toPageResponse(Page<TutorProfile> result, int requestedPage) {
        return new TutorProfilePageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                requestedPage,
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                // With no matches there are no pages, so whatever was asked for counts as both first and last.
                result.isFirst() || result.getTotalElements() == 0,
                result.isLast());
    }
}
