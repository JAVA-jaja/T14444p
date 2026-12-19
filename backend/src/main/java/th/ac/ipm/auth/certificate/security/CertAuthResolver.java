package th.ac.ipm.auth.certificate.security;

public interface CertAuthResolver {
    CertUserPrincipal requireAuthenticated(String authorizationHeader);
    CertUserPrincipal requireFarmer(String authorizationHeader);
    CertUserPrincipal requireVerifier(String authorizationHeader);
    CertUserPrincipal requireFarmerOrVerifier(String authorizationHeader);
}
