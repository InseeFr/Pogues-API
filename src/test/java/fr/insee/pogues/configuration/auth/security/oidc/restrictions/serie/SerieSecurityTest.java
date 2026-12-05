package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnSerie;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.SerieAction.READ;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.SerieAction.WRITE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Serie rule alone: the whole chain (profile first) is tested in {@code AccessSecurityTest}.
 */
class SerieSecurityTest {

    private final SerieSecurity serieSecurity = new SerieSecurity(
            new OidcProperties(true, null, null, null, "", null, null, null, null),
            new RoleProperties(null, null, null, null,
                    new RoleProperties.SerieRoleProperties(List.of("PREA_", "PREB_"), List.of("_SUFA"))),
            new SerieRightsProperties(true));

    private static Authentication user(List<String> tokenRoles, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("sub", "user")
                .claim("realm_access", Map.of("roles", tokenRoles))
                .build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList(authorities));
    }

    @Test
    void getWritableSerieIds() {
        Authentication auth = user(List.of("PREA_s1001_SUFA", "PREB_pogues_TCM_SUFA", "other"));
        assertEquals(Set.of("s1001", "pogues_TCM"), serieSecurity.getWritableSerieIds(auth));
    }

    @Test
    void getWritableSerieIds_withoutJwt() {
        assertEquals(Set.of(), serieSecurity.getWritableSerieIds(null));
        Authentication anonymous = new AnonymousAuthenticationToken("key", "anonymous",
                AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
        assertEquals(Set.of(), serieSecurity.getWritableSerieIds(anonymous));
    }

    @Nested
    class HasSerieRights {

        @Test
        void isCaseSensitiveOnSerieId() {
            Authentication auth = user(List.of("PREA_s1001_SUFA", "PREB_pogues_TCM_SUFA"));
            assertTrue(serieSecurity.hasSerieRights(auth, "s1001"));
            assertTrue(serieSecurity.hasSerieRights(auth, "pogues_TCM"));
            assertFalse(serieSecurity.hasSerieRights(auth, "S1001"));
            assertFalse(serieSecurity.hasSerieRights(auth, "pogues_tcm"));
            assertFalse(serieSecurity.hasSerieRights(auth, "s9999"));
        }

        @Test
        void withoutSerie() {
            Authentication auth = user(List.of());
            assertTrue(serieSecurity.hasSerieRights(auth, null));
            assertTrue(serieSecurity.hasSerieRights(auth, " "));
        }

        @Test
        void ignoresProfiles() {
            // the admin bypass is done by the rule (isGranted), not here
            assertFalse(serieSecurity.hasSerieRights(user(List.of(), "ROLE_ADMIN"), "s1001"));
            assertTrue(serieSecurity.hasSerieRights(user(List.of("PREA_s1001_SUFA")), "s1001"));
        }

        @Test
        void nullAuthentication() {
            assertFalse(serieSecurity.hasSerieRights(null, "s1234"));
            assertTrue(serieSecurity.hasSerieRights(null, null));
        }
    }

    @Nested
    class IsGranted {

        private boolean isGranted(Authentication auth, AccessRequest.SerieAction action, String serieId) {
            return serieSecurity.isGranted(new OnSerie(auth, USER, action, serieId));
        }

        @ParameterizedTest
        @EnumSource(value = AccessRequest.SerieAction.class, names = {"WRITE", "DELETE"})
        void writeOnASerieNeedsTheSerieRole(AccessRequest.SerieAction action) {
            Authentication auth = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");
            assertTrue(isGranted(auth, action, "s1001"));
            assertFalse(isGranted(auth, action, "s2002"));
        }

        @ParameterizedTest
        @EnumSource(value = AccessRequest.SerieAction.class, names = {"WRITE", "DELETE"})
        void adminIsNotSubjectToTheSerieRights(AccessRequest.SerieAction action) {
            assertTrue(isGranted(user(List.of(), "ROLE_ADMIN"), action, "s2002"));
        }

        @Test
        void readIsNotSubjectToThisRule() {
            Authentication auth = user(List.of(), "ROLE_DESIGNER");
            assertTrue(isGranted(auth, READ, "s2002"));
        }
    }

    @Nested
    class Disabled {

        private final SerieSecurity disabledSerieSecurity = new SerieSecurity(
                new OidcProperties(true, null, null, null, "", null, null, null, null),
                new RoleProperties(null, null, null, null,
                        new RoleProperties.SerieRoleProperties(List.of("PREA_"), List.of("_SUFA"))),
                new SerieRightsProperties(false));

        @Test
        void everySerieIsGranted() {
            assertTrue(disabledSerieSecurity.hasSerieRights(user(List.of(), "ROLE_DESIGNER"), "s2002"));
            assertTrue(disabledSerieSecurity.hasSerieRights(null, "s2002"));
        }

        @ParameterizedTest
        @EnumSource(value = AccessRequest.SerieAction.class, names = {"WRITE", "DELETE"})
        void writeOnASerieOnlyNeedsTheProfile(AccessRequest.SerieAction action) {
            Authentication withoutSerieRole = user(List.of(), "ROLE_DESIGNER");
            assertTrue(disabledSerieSecurity.isGranted(new OnSerie(withoutSerieRole, USER, action, "s2002")));
        }
    }
}
