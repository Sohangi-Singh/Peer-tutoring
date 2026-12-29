package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    // DISTINCT: a profile tagged both "Java" and "java" matches twice but must be returned, and counted, once.
    @Query(value = "SELECT DISTINCT p FROM TutorProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)",
            countQuery = "SELECT COUNT(DISTINCT p) FROM TutorProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)")
    Page<TutorProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
