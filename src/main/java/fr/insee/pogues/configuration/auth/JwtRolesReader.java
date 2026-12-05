package fr.insee.pogues.configuration.auth;

import fr.insee.pogues.configuration.properties.OidcProperties;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

/**
 * Reads the raw roles of a JWT (before any mapping to application roles).
 * <ul>
 *     <li>if {@code feature.oidc.role-claim} is null or blank, roles are read from {@code realm_access.roles};</li>
 *     <li>otherwise from the configured claim, which can be a path like {@code deep.value.to.roles}.</li>
 * </ul>
 * Used both for application roles ({@link GrantedAuthorityConverter}) and for serie roles.
 */
public class JwtRolesReader {
    public static final String REALM_ACCESS_ROLE = "roles";
    public static final String REALM_ACCESS = "realm_access";

    private final OidcProperties oidcProperties;

    public JwtRolesReader(OidcProperties oidcProperties) {
        this.oidcProperties = oidcProperties;
    }

    /**
     * @param jwt token of the user
     * @return raw roles of the token
     */
    @SuppressWarnings("unchecked")
    public List<String> getUserRoles(Jwt jwt) {
        Map<String, Object> claims = jwt.getClaims();

        if(oidcProperties.roleClaim() == null || oidcProperties.roleClaim().isBlank()) {
            Map<String, Object> realmAccess = jwt.getClaim(REALM_ACCESS);
            return (List<String>) realmAccess.get(REALM_ACCESS_ROLE);
        }
        return (List<String>) getDeepPropsOfMapForRoles(claims, oidcProperties.roleClaim());
    }

    /**
     *
     * @param map: Map that represent JWT token
     * @param keyPath : jsonPath to wanted value, ex: realm_access.roles
     * @return the value of keyPath inside Map
     * @param <T>
     */
    @SuppressWarnings("unchecked")
    public <T> T getDeepPropsOfMapForRoles(Map<String, Object> map, String keyPath) {
        Map<String, Object> subMap = map;
        String[] propertyPath = keyPath.split("\\.");
        for (int i = 0; i < propertyPath.length - 1; i++) {
            subMap = (Map<String, Object>) subMap.get(propertyPath[i]);
        }
        return (T) subMap.get(propertyPath[propertyPath.length - 1]);
    }
}
