package edu.sst.peertutoringexchange.dto;

import java.util.List;

// Request DTOs trim their text when they are built, so @Size and @NotBlank check the trimmed value.
// Nulls are passed through untouched, because reporting them is the job of the validation annotations.
final class Trimmer {

    private Trimmer() {
    }

    static String trim(String text) {
        return text == null ? null : text.trim();
    }

    static List<String> trimAll(List<String> tags) {
        return tags == null ? null : tags.stream().map(Trimmer::trim).toList();
    }
}
