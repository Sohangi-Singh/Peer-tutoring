package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

// Null means "not supplied". See TutorProfilePatchRequest for why @Pattern is used here.
public record TutoringOfferPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 255) String title,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,
        @Size(min = 1, message = "must not be empty") Set<@NotBlank @Size(max = 255) String> tags,
        Long ownerId) {
}
