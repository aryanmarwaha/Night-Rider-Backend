package in.theriders.pushnotification.core.persistence.repository;

import in.theriders.pushnotification.core.persistence.entity.NotificationPreferenceEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreferenceEntity, UUID> {

    List<NotificationPreferenceEntity> findByUserIdIn(Collection<UUID> userIds);
}
