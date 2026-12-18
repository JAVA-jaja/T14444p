package th.ac.ipm.auth.plant.security;

public interface PlantAuthResolver {
    PlantOfficerPrincipal requireVerifier(String authorizationHeader);
}
