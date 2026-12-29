package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

// Checks shared by both services. Controllers validate first; these protect the services
// from bad values that reach them another way.
final class ServiceRules {

    private ServiceRules() {
    }

    static Pageable pageSortedById(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("Page must be at least 0 and size must be from 1 to 100");
        }
        // JPA stores the number of skipped rows in an int. This cap stops page * size from overflowing it;
        // a page that far out is empty either way.
        int safePage = Math.min(page, Integer.MAX_VALUE / size);
        return PageRequest.of(safePage, size, Sort.by("id").ascending());
    }

    static void checkSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("Search tag must not be blank");
        }
        checkStorable(tag);
    }

    // PostgreSQL text cannot contain the NUL character, so catch it here instead of failing in the database.
    static void checkStorable(String text) {
        if (text.indexOf('\0') >= 0) {
            throw new InvalidRequestException("Text must not contain the NUL character");
        }
    }
}
