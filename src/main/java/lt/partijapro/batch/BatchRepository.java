package lt.partijapro.batch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    Optional<Batch> findByIdAndTenantId(Long id, String tenantId);

    List<Batch> findAllByTenantIdOrderByIdDesc(String tenantId);
}
