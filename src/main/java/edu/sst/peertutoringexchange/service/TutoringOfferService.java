package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.exception.TutoringOfferNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        TutorProfile owner = getOwner(request.ownerId());
        TutoringOffer offer = new TutoringOffer();
        setDetails(offer, request.title(), request.description(), request.tags(), owner);
        return toResponse(offerRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse findAll(int page, int size) {
        return toPageResponse(offerRepository.findAll(ServiceRules.pageSortedById(page, size)), page);
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        TutorProfile owner = getOwner(request.ownerId());
        setDetails(offer, request.title(), request.description(), request.tags(), owner);
        return toResponse(offerRepository.save(offer));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);

        // A null here means the field was left out of the JSON, so the old value stays.
        // Validation has already rejected explicit nulls, so get() always has a value here.
        TutorProfile owner = request.getOwnerId() == null ? offer.getOwner() : getOwner(request.getOwnerId().get());
        String title = request.getTitle() == null ? offer.getTitle() : request.getTitle().get();
        String description = request.getDescription() == null ? offer.getDescription() : request.getDescription().get();
        List<String> tags = request.getTags() == null ? List.copyOf(offer.getTags()) : request.getTags().get();

        setDetails(offer, title, description, tags, owner);
        return toResponse(offerRepository.save(offer));
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse searchByTag(String tag, int page, int size) {
        ServiceRules.checkSearchTag(tag);
        return toPageResponse(
                offerRepository.findDistinctByTag(tag.trim(), ServiceRules.pageSortedById(page, size)), page);
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse findByOwnerId(Long ownerId, int page, int size) {
        // Without this check an unknown tutor would look the same as a tutor with no offers.
        getOwner(ownerId);
        return toPageResponse(offerRepository.findByOwner_Id(ownerId, ServiceRules.pageSortedById(page, size)), page);
    }

    private TutoringOffer getOffer(Long id) {
        return offerRepository.findById(id).orElseThrow(() -> new TutoringOfferNotFoundException(id));
    }

    private TutorProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() -> new TutorProfileNotFoundException(ownerId));
    }

    private void setDetails(
            TutoringOffer offer, String title, String description, List<String> tags, TutorProfile owner) {
        ServiceRules.checkStorable(title);
        ServiceRules.checkStorable(description);
        tags.forEach(ServiceRules::checkStorable);

        offer.setTitle(title);
        offer.setDescription(description);
        offer.setTags(new HashSet<>(tags));
        offer.setOwner(owner);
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

    private TutoringOfferPageResponse toPageResponse(Page<TutoringOffer> result, int requestedPage) {
        return new TutoringOfferPageResponse(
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
