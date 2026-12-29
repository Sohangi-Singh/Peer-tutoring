package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;

// Optional lets PATCH tell three cases apart:
//   field left out of the JSON -> its setter is never called -> stays null       -> keep the old value
//   field sent as null         -> the setter gets Optional.empty()               -> validation rejects it
//   field sent with a value    -> the setter gets Optional.of(value)             -> validated, then saved
// This is a class, not a record, because a record's constructor always receives every field,
// and then "left out" and "sent as null" look the same.
public class TutorProfilePatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> name;

    private Optional<@NotBlank @Email @Size(max = 254) String> email;

    private Optional<@NotBlank @Size(min = 5, max = 1000) String> bio;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> tags;

    public Optional<String> getName() {
        return name;
    }

    public void setName(Optional<String> name) {
        this.name = name.map(Trimmer::trim);
    }

    public Optional<String> getEmail() {
        return email;
    }

    public void setEmail(Optional<String> email) {
        this.email = email.map(Trimmer::trim);
    }

    public Optional<String> getBio() {
        return bio;
    }

    public void setBio(Optional<String> bio) {
        this.bio = bio.map(Trimmer::trim);
    }

    public Optional<List<String>> getTags() {
        return tags;
    }

    public void setTags(Optional<List<String>> tags) {
        this.tags = tags.map(Trimmer::trimAll);
    }
}
