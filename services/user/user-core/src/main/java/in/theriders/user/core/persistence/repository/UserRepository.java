package in.theriders.user.core.persistence.repository;

import in.theriders.user.api.model.UserStatus;
import in.theriders.user.core.persistence.entity.UserEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByPhoneNumber(String phoneNumber);

    /** {@code username} must already be lower-case. */
    boolean existsByUsernameAndIdNot(String username, UUID excludeId);

    /**
     * Active users whose display / first / last name contains {@code pattern} (already lower-case, LIKE-escaped with
     * {@code \\}, wrapped in %), excluding {@code excludeId}. Shortest display names first (closest matches).
     */
    @Query("""
            select u from UserEntity u
             where u.status = :status and u.id <> :excludeId
               and (lower(u.displayName) like :pattern escape '\\'
                    or lower(u.firstName) like :pattern escape '\\'
                    or lower(u.lastName) like :pattern escape '\\')
             order by length(u.displayName), u.displayName, u.id""")
    List<UserEntity> searchByName(@Param("pattern") String pattern,
                                  @Param("excludeId") UUID excludeId,
                                  @Param("status") UserStatus status,
                                  Pageable pageable);
}
