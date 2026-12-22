package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    // DISTINCT: an offer tagged both "Java" and "java" matches twice but must be returned once.
    @Query("SELECT DISTINCT o FROM TutoringOffer o JOIN o.tags t WHERE LOWER(t) = LOWER(:tag)")
    List<TutoringOffer> findDistinctByTag(@Param("tag") String tag);

    // The underscore tells Spring Data to follow owner and then use its id.
    List<TutoringOffer> findByOwner_Id(Long ownerId);
}
