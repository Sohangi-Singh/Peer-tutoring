package edu.sst.peertutoringexchange.controller;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// @Validated switches on the rules written on path variables and query parameters.
// @Valid on a request body switches on the rules inside that DTO.
@Validated
@RestController
@RequestMapping(path = "/api/listings", produces = MediaType.APPLICATION_JSON_VALUE)
public class TutoringOfferController {

    private final TutoringOfferService offerService;

    public TutoringOfferController(TutoringOfferService offerService) {
        this.offerService = offerService;
    }

    // Trims the search tag before its rules are checked. It does not affect JSON bodies.
    @InitBinder
    void trimQueryText(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TutoringOfferResponse create(@Valid @RequestBody TutoringOfferCreateRequest request) {
        return offerService.create(request);
    }

    @GetMapping
    public TutoringOfferPageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return offerService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public TutoringOfferResponse findById(@PathVariable @Positive Long id) {
        return offerService.findById(id);
    }

    @PutMapping("/{id}")
    public TutoringOfferResponse replace(
            @PathVariable @Positive Long id, @Valid @RequestBody TutoringOfferReplaceRequest request) {
        return offerService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public TutoringOfferResponse patch(
            @PathVariable @Positive Long id, @Valid @RequestBody TutoringOfferPatchRequest request) {
        return offerService.patch(id, request);
    }

    @GetMapping("/search")
    public TutoringOfferPageResponse searchByTag(
            @RequestParam @NotBlank @Size(max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return offerService.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public TutoringOfferPageResponse findByOwnerId(
            @PathVariable @Positive Long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return offerService.findByOwnerId(ownerId, page, size);
    }
}
