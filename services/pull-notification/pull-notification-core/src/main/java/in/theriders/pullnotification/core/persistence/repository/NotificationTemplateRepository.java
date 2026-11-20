package in.theriders.pullnotification.core.persistence.repository;

import in.theriders.pullnotification.core.persistence.entity.NotificationTemplateEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplateEntity, UUID> {

    Optional<NotificationTemplateEntity> findByTemplateKey(String templateKey);
}
