package th.ac.ipm.auth.platform.master;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleAccessRepository extends JpaRepository<RoleAccess, String> {
}
