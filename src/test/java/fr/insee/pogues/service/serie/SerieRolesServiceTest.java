package fr.insee.pogues.service.serie;

import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerieRolesServiceTest {

    private static SerieRolesService service(boolean oidcEnabled, boolean serieRightsEnabled) {
        return new SerieRolesService(
                new OidcProperties(oidcEnabled, null, null, null, "", null, null, null, null),
                new RoleProperties(null, null, null, null,
                        new RoleProperties.SerieRoleProperties(List.of("PREA_", "PREB_"), List.of("_SUFA"))),
                new SerieRightsProperties(serieRightsEnabled));
    }

    private final SerieRolesService serieRolesService = service(true, true);

    private static Authentication user(List<String> tokenRoles, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("sub", "user")
                .claim("realm_access", Map.of("roles", tokenRoles))
                .build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList(authorities));
    }

    @Nested
    class GetSerieIdsFromRoles {

        @Test
        void extractsSerieIds() {
            Authentication auth = user(List.of("PREA_s1001_SUFA", "PREB_pogues_TCM_SUFA", "other"));
            assertEquals(Set.of("s1001", "pogues_TCM"), serieRolesService.getSerieIdsFromRoles(auth));
        }

        @Test
        void withoutJwt() {
            assertEquals(Set.of(), serieRolesService.getSerieIdsFromRoles(null));
            Authentication anonymous = new AnonymousAuthenticationToken("key", "anonymous",
                    AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
            assertEquals(Set.of(), serieRolesService.getSerieIdsFromRoles(anonymous));
        }
    }

    @Nested
    class GetWritableSeries {

        @Test
        void designerOnlyHasTheSeriesOfTheirRoles() {
            WritableSeries writableSeries = serieRolesService.getWritableSeries(
                    user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER"));
            assertEquals(WritableSeries.only(Set.of("s1001")), writableSeries);
            assertTrue(writableSeries.contains("s1001"));
            assertFalse(writableSeries.contains("s2002"));
            assertFalse(writableSeries.contains("S1001"));
        }

        @Test
        void blankSerieIsGranted() {
            WritableSeries writableSeries = serieRolesService.getWritableSeries(user(List.of(), "ROLE_DESIGNER"));
            assertTrue(writableSeries.contains(null));
            assertTrue(writableSeries.contains(" "));
        }

        @Test
        void adminHasEverySerie() {
            assertEquals(WritableSeries.ALL, serieRolesService.getWritableSeries(user(List.of(), "ROLE_ADMIN")));
        }

        @Test
        void serieRightsDisabled() {
            assertEquals(WritableSeries.ALL,
                    service(true, false).getWritableSeries(user(List.of(), "ROLE_DESIGNER")));
        }

        @Test
        void withoutAuthentication() {
            assertEquals(WritableSeries.ALL, service(false, true).getWritableSeries(null));
        }
    }
}
