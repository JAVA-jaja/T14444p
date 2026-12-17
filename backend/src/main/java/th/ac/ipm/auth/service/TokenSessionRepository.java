package th.ac.ipm.auth.service;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenSessionRepository extends JpaRepository<TokenSession, String> {
}
