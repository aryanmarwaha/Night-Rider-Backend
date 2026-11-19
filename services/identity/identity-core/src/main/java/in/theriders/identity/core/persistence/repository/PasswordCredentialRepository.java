package in.theriders.identity.core.persistence.repository;

import in.theriders.identity.core.persistence.entity.PasswordCredentialEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordCredentialRepository extends JpaRepository<PasswordCredentialEntity, UUID> {
}
