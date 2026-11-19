package in.theriders.identity.core.persistence.repository;

import in.theriders.identity.core.persistence.entity.ExternalIdentityEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalIdentityRepository extends JpaRepository<ExternalIdentityEntity, UUID> {

    Optional<ExternalIdentityEntity> findByProviderAndSubject(String provider, String subject);
}
