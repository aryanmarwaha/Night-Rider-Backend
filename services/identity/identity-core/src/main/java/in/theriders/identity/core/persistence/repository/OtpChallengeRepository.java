package in.theriders.identity.core.persistence.repository;

import in.theriders.identity.core.persistence.entity.OtpChallengeEntity;
import in.theriders.identity.core.persistence.entity.OtpPurpose;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpChallengeRepository extends JpaRepository<OtpChallengeEntity, UUID> {

    /** Row-locks the open challenges of a flow so verification/consumption is serialised across requests. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from OtpChallengeEntity c
            where c.flowId = :flowId and c.purpose = :purpose
              and c.consumedAt is null and c.supersededAt is null
            order by c.createdAt desc
            """)
    List<OtpChallengeEntity> findOpenForUpdate(@Param("flowId") String flowId, @Param("purpose") OtpPurpose purpose);

    Optional<OtpChallengeEntity> findFirstByFlowIdAndPurposeOrderByCreatedAtDesc(String flowId, OtpPurpose purpose);

    long countByFlowIdAndPurpose(String flowId, OtpPurpose purpose);
}
