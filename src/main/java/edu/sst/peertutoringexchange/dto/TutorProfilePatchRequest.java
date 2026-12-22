package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

// @NotBlank would reject null, but here null means "not supplied".
// @Pattern skips null and only checks that supplied text has a non-space character (\S).
// (?s) lets the dot match line breaks too, so multi-line text is accepted.
public record TutorProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 255) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 255) String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String bio,
        @Size(min = 1, message = "must not be empty") Set<@NotBlank @Size(max = 255) String> tags) {
}
