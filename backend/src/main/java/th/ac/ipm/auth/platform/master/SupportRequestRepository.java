package th.ac.ipm.auth.platform.master;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, String> {
    List<SupportRequest> findAllByOrderByCreatedAtDesc();
}
