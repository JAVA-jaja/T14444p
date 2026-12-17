package th.ac.ipm.auth.platform.master;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAuditRepository extends JpaRepository<UserAuditEntry, String> {
    List<UserAuditEntry> findTop1000ByOrderByAtDesc();
}
