package th.ac.ipm.auth.certificate.security;

public record CertUserPrincipal(String userId, String name, String role) {
    public boolean isFarmer() {
        return "Farmer".equalsIgnoreCase(role);
    }

    public boolean isVerifier() {
        return "Verifier".equalsIgnoreCase(role);
    }
}
