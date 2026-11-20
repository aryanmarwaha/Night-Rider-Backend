package in.theriders.pushnotification.core.persistence.repository;

import in.theriders.pushnotification.core.persistence.entity.UserDeviceEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserDeviceRepository extends JpaRepository<UserDeviceEntity, UUID> {

    Optional<UserDeviceEntity> findByPushToken(String pushToken);

    List<UserDeviceEntity> findByUserIdIn(Collection<UUID> userIds);

    @Modifying
    @Query("delete from UserDeviceEntity d where d.userId = :userId and d.pushToken = :token")
    int deleteForUser(@Param("userId") UUID userId, @Param("token") String token);

    @Modifying
    @Query("delete from UserDeviceEntity d where d.userId = :userId")
    int deleteAllForUser(@Param("userId") UUID userId);

    @Modifying
    @Query("delete from UserDeviceEntity d where d.pushToken in :tokens")
    int deleteByPushTokens(@Param("tokens") Collection<String> tokens);
}
