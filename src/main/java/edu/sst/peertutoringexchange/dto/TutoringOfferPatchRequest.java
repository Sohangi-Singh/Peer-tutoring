package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;

// See TutorProfilePatchRequest for why this is a class with Optional fields.
public class TutoringOfferPatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> title;

    private Optional<@NotBlank @Size(min = 5, max = 1000) String> description;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> tags;

    private Optional<@NotNull @Positive Long> ownerId;

    public Optional<String> getTitle() {
        return title;
    }

    public void setTitle(Optional<String> title) {
        this.title = title.map(Trimmer::trim);
    }

    public Optional<String> getDescription() {
        return description;
    }

    public void setDescription(Optional<String> description) {
        this.description = description.map(Trimmer::trim);
    }

    public Optional<List<String>> getTags() {
        return tags;
    }

    public void setTags(Optional<List<String>> tags) {
        this.tags = tags.map(Trimmer::trimAll);
    }

    public Optional<Long> getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Optional<Long> ownerId) {
        this.ownerId = ownerId;
    }
}
