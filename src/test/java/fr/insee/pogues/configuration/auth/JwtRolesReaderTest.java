package fr.insee.pogues.configuration.auth;

import fr.insee.pogues.configuration.properties.OidcProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtRolesReaderTest {

    private static JwtRolesReader reader(String roleClaim) {
        return new JwtRolesReader(new OidcProperties(true, null, null, null, roleClaim, null, null, null, null));
    }

    private static Jwt.Builder jwt() {
        return Jwt.withTokenValue("token").header("alg", "none").claim("sub", "user");
    }

    @Test
    void readsRealmAccessRolesWhenRoleClaimIsNullOrBlank() {
        Jwt token = jwt().claim("realm_access", Map.of("roles", List.of("a", "b"))).build();
        assertEquals(List.of("a", "b"), reader(null).getUserRoles(token));
        assertEquals(List.of("a", "b"), reader("").getUserRoles(token));
        assertEquals(List.of("a", "b"), reader("  ").getUserRoles(token));
    }

    @Test
    void readsSimpleRoleClaim() {
        Jwt token = jwt().claim("myRoles", List.of("a")).build();
        assertEquals(List.of("a"), reader("myRoles").getUserRoles(token));
    }

    @Test
    void readsDeepRoleClaim() {
        Jwt token = jwt().claim("deep", Map.of("value", Map.of("roles", List.of("a")))).build();
        assertEquals(List.of("a"), reader("deep.value.roles").getUserRoles(token));
    }

    @Test
    void missingRoleClaimGivesNull() {
        Jwt token = jwt().build();
        assertNull(reader("myRoles").getUserRoles(token));
    }
}
