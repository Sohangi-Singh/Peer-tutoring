package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TutoringOfferService {

    private final TutoringOfferRepository offerRepository;
    private final TutorProfileRepository profileRepository;

    public TutoringOfferService(TutoringOfferRepository offerRepository, TutorProfileRepository profileRepository) {
        this.offerRepository = offerRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutoringOffer offer = new TutoringOffer();
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setTags(cleanTags(request.tags()));
        offer.setOwner(getOwner(request.ownerId()));
        return toResponse(offerRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findAll() {
        return offerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setTags(cleanTags(request.tags()));
        offer.setOwner(getOwner(request.ownerId()));
        return toResponse(offerRepository.save(offer));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.title() != null) {
            offer.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            offer.setTags(cleanTags(request.tags()));
        }
        if (request.ownerId() != null) {
            offer.setOwner(getOwner(request.ownerId()));
        }
        return toResponse(offerRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search tag must not be blank");
        }
        return offerRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        // Without this check an unknown tutor would look the same as a tutor with no offers.
        getOwner(ownerId);
        return offerRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private TutoringOffer getOffer(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutoring offer not found"));
    }

    private TutorProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
    }

    private Set<String> cleanTags(Set<String> tags) {
        Set<String> cleaned = new HashSet<>();
        for (String tag : tags) {
            cleaned.add(tag.trim());
        }
        return cleaned;
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        // Tags load lazily, so they are copied here while the transaction is still open.
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                new HashSet<>(offer.getTags()),
                offer.getOwner().getId());
    }
}
