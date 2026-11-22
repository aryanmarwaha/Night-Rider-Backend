package in.theriders.ratingsandreview.core.persistence.repository;

import in.theriders.ratingsandreview.core.model.FeedbackType;
import in.theriders.ratingsandreview.core.persistence.entity.AppFeedbackEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppFeedbackRepository extends JpaRepository<AppFeedbackEntity, UUID> {

    Optional<AppFeedbackEntity> findFirstByUserIdAndTypeOrderByCreatedAtDesc(UUID userId, FeedbackType type);

    long countByUserIdAndTypeInAndCreatedAtAfter(UUID userId, Collection<FeedbackType> types, Instant after);

    @Modifying
    @Query("delete from AppFeedbackEntity f where f.userId = :userId")
    int deleteAllForUser(@Param("userId") UUID userId);
}
