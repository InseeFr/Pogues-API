package fr.insee.pogues.configuration.auth.security.oidc;

import fr.insee.pogues.service.serie.SerieRolesService;
import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.profile.ProfileSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleaseSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleasesSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.version.VersionSecurity;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import fr.insee.pogues.domain.entity.db.Version;
import fr.insee.pogues.exception.variables.VersionNotFoundException;
import fr.insee.pogues.persistence.repository.QuestionnaireVersionRepository;
import fr.insee.pogues.persistence.repository.jpa.QuestionnaireJpaRepository;
import fr.insee.pogues.persistence.repository.jpa.ReleaseRequestRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.ADMIN;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.QUESTIONNAIRE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.RELEASE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.RELEASES;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.SERIE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.VERSION;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The whole chain, with the real rules: profile, serie, questionnaire, version.
 */
class OidcAccessSecurityTest {

    // actions as written in the @PreAuthorize
    private static final String READ = "READ";
    private static final String WRITE = "WRITE";
    private static final String TRANSFORM = "TRANSFORM";
    private static final String VISUALIZE = "VISUALIZE";

    private final QuestionnaireJpaRepository questionnaireJpaRepository = mock(QuestionnaireJpaRepository.class);
    private final QuestionnaireVersionRepository questionnaireVersionRepository = mock(QuestionnaireVersionRepository.class);

    private final SerieSecurity serieSecurity = new SerieSecurity(new SerieRolesService(
            new OidcProperties(true, null, null, null, "", null, null, null, null),
            new RoleProperties(null, null, null, null,
                    new RoleProperties.SerieRoleProperties(List.of("PREA_"), List.of("_SUFA"))),
            new SerieRightsProperties(true)));

    private final QuestionnaireSecurity questionnaireSecurity =
            new QuestionnaireSecurity(serieSecurity, questionnaireJpaRepository);

    private final VersionSecurity versionSecurity =
            new VersionSecurity(questionnaireSecurity, questionnaireVersionRepository);

    private final OidcAccessSecurity access = new OidcAccessSecurity(new ProfileSecurity(), serieSecurity,
            questionnaireSecurity, versionSecurity,
            new ReleaseSecurity(questionnaireSecurity, mock(ReleaseRequestRepository.class)),
            new ReleasesSecurity(questionnaireSecurity));

    private static Authentication user(List<String> tokenRoles, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("sub", "user")
                .claim("realm_access", Map.of("roles", tokenRoles))
                .build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList(authorities));
    }

    /** Order and short-circuit of the chain, with mocked rules. */
    @Nested
    class Chain {

        private final ProfileSecurity profile = mock(ProfileSecurity.class);
        private final SerieSecurity serie = mock(SerieSecurity.class);
        private final QuestionnaireSecurity questionnaire = mock(QuestionnaireSecurity.class);
        private final VersionSecurity version = mock(VersionSecurity.class);
        private final ReleaseSecurity release = mock(ReleaseSecurity.class);
        private final ReleasesSecurity releases = mock(ReleasesSecurity.class);
        private final OidcAccessSecurity chain =
                new OidcAccessSecurity(profile, serie, questionnaire, version, release, releases);

        @Test
        void withoutResourceOnlyTheProfileIsChecked() {
            when(profile.isGranted(any())).thenReturn(true);

            assertTrue(chain.check(null, USER, READ, null, null));

            verifyNoInteractions(serie, questionnaire, version, release, releases);
        }

        @Test
        void profileRefusalStopsBeforeTheResourceRule() {
            when(profile.isGranted(any())).thenReturn(false);

            assertFalse(chain.check(null, USER, WRITE, SERIE, "s1001"));

            verifyNoInteractions(serie, questionnaire, version, release, releases);
        }

        @Test
        void releaseResourceOnlyCallsTheReleaseRule() {
            when(profile.isGranted(any())).thenReturn(true);
            when(release.isGranted(any())).thenReturn(true);

            assertTrue(chain.check(null, USER, WRITE, RELEASE, 1L));

            verify(release).isGranted(new AccessRequest.OnRelease(null, USER, AccessRequest.ReleaseAction.WRITE, 1L));
            verifyNoInteractions(serie, questionnaire, version, releases);
        }

        @Test
        void releasesResourceOnlyCallsTheReleasesRule() {
            when(profile.isGranted(any())).thenReturn(true);
            when(releases.isGranted(any())).thenReturn(true);

            assertTrue(chain.check(null, USER, READ, RELEASES, "q1"));

            verify(releases).isGranted(new AccessRequest.OnReleases(null, USER, AccessRequest.ReleasesAction.READ, "q1"));
            verifyNoInteractions(serie, questionnaire, version, release);
        }

        @Test
        void serieResourceOnlyCallsTheSerieRule() {
            when(profile.isGranted(any())).thenReturn(true);
            when(serie.isGranted(any())).thenReturn(false);

            assertFalse(chain.check(null, USER, WRITE, SERIE, "s1001"));

            InOrder inOrder = inOrder(profile, serie);
            inOrder.verify(profile).isGranted(any());
            inOrder.verify(serie).isGranted(any());
            verifyNoInteractions(questionnaire, version);
        }

        @Test
        void questionnaireResourceOnlyCallsTheQuestionnaireRule() {
            when(profile.isGranted(any())).thenReturn(true);
            when(questionnaire.isGranted(any())).thenReturn(true);

            assertTrue(chain.check(null, USER, WRITE, QUESTIONNAIRE, "q1"));

            verifyNoInteractions(serie, version);
        }

        @Test
        void versionResourceOnlyCallsTheVersionRule() {
            when(profile.isGranted(any())).thenReturn(true);
            when(version.isGranted(any())).thenReturn(true);

            assertTrue(chain.check(null, USER, WRITE, VERSION, UUID.randomUUID()));

            verifyNoInteractions(serie, questionnaire);
        }

        @Test
        void givesTheWholeRequestToTheRules() {
            when(profile.isGranted(any())).thenReturn(false);
            Authentication auth = user(List.of(), "ROLE_DESIGNER");

            chain.check(auth, USER, WRITE, QUESTIONNAIRE, "q1");

            verify(profile).isGranted(new AccessRequest.OnQuestionnaire(auth, USER, AccessRequest.QuestionnaireAction.WRITE, "q1"));
        }
    }

    @Nested
    class Profile {

        @Test
        void userProfile() {
            assertTrue(access.check(user(List.of(), "ROLE_ADMIN"), USER, READ, null, null));
            assertTrue(access.check(user(List.of(), "ROLE_DESIGNER"), USER, READ, null, null));
            assertTrue(access.check(user(List.of(), "ROLE_DESIGNER_ALTERNATIVE"), USER, READ, null, null));
            assertTrue(access.check(user(List.of(), "ROLE_WEBCLIENT"), USER, READ, null, null));
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, READ, null, null));
            assertFalse(access.check(null, USER, READ, null, null));
        }

        @Test
        void adminProfile() {
            assertTrue(access.check(user(List.of(), "ROLE_ADMIN"), ADMIN, WRITE, null, null));
            assertFalse(access.check(user(List.of(), "ROLE_DESIGNER"), ADMIN, WRITE, null, null));
            assertFalse(access.check(null, ADMIN, WRITE, null, null));
        }

        @Test
        void requiredProfileIsCheckedBeforeTheSerie() {
            // a designer with the serie role is denied when the admin profile is required
            Authentication auth = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");
            assertFalse(access.check(auth, ADMIN, WRITE, SERIE, "s1001"));
        }

        @Test
        void noAuthModeAnonymousAdmin() {
            Authentication anonymous = new AnonymousAuthenticationToken("key", "anonymous",
                    AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
            assertTrue(access.check(anonymous, ADMIN, WRITE, null, null));
            assertTrue(access.check(anonymous, USER, WRITE, SERIE, "s1001"));
        }
    }

    @Nested
    class Read {

        @Test
        void readIsNotSubjectToTheSerieRights() {
            Authentication designer = user(List.of(), "ROLE_DESIGNER");
            assertTrue(access.check(designer, USER, READ, SERIE, "s1001"));
            assertTrue(access.check(designer, USER, READ, QUESTIONNAIRE, "q1"));
            assertTrue(access.check(designer, USER, READ, VERSION, UUID.randomUUID()));
            verifyNoInteractions(questionnaireJpaRepository, questionnaireVersionRepository);
        }

        @Test
        void readStillRequiresAProfile() {
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, READ, QUESTIONNAIRE, "q1"));
        }
    }

    @Nested
    class TransformAndVisualize {

        @Test
        void anyUserWithAProfile() {
            for (String profile : List.of("ROLE_ADMIN", "ROLE_DESIGNER", "ROLE_DESIGNER_ALTERNATIVE", "ROLE_WEBCLIENT")) {
                assertTrue(access.check(user(List.of(), profile), USER, TRANSFORM, QUESTIONNAIRE, null));
                assertTrue(access.check(user(List.of(), profile), USER, VISUALIZE, QUESTIONNAIRE, null));
            }
        }

        @Test
        void deniedWithoutProfile() {
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, TRANSFORM, QUESTIONNAIRE, null));
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, VISUALIZE, QUESTIONNAIRE, null));
            assertFalse(access.check(null, USER, TRANSFORM, QUESTIONNAIRE, null));
        }

        @Test
        void notSubjectToTheSerieRights() {
            assertTrue(access.check(user(List.of(), "ROLE_DESIGNER"), USER, TRANSFORM, QUESTIONNAIRE, null));
            verifyNoInteractions(questionnaireJpaRepository, questionnaireVersionRepository);
        }
    }

    @Nested
    class WriteOnSerie {

        @Test
        void userNeedsTheSerieRole() {
            Authentication auth = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");
            assertTrue(access.check(auth, USER, WRITE, SERIE, "s1001"));
            assertFalse(access.check(auth, USER, WRITE, SERIE, "S1001"));
            assertFalse(access.check(auth, USER, WRITE, SERIE, "s2002"));
        }

        @Test
        void userWithoutSerie() {
            Authentication auth = user(List.of(), "ROLE_DESIGNER");
            assertTrue(access.check(auth, USER, WRITE, SERIE, null));
            assertTrue(access.check(auth, USER, WRITE, SERIE, " "));
        }

        @Test
        void writeWithoutResourceOnlyChecksTheProfile() {
            assertTrue(access.check(user(List.of(), "ROLE_DESIGNER"), USER, WRITE, null, null));
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, WRITE, null, null));
        }

        @Test
        void adminCanWriteEverything() {
            assertTrue(access.check(user(List.of(), "ROLE_ADMIN"), USER, WRITE, SERIE, "s9999"));
        }

        @Test
        void webclientIsAStandardUser() {
            assertFalse(access.check(user(List.of(), "ROLE_WEBCLIENT"), USER, WRITE, SERIE, "s1234"));
        }

        @Test
        void serieRoleWithoutProfileIsDenied() {
            Authentication auth = user(List.of("PREA_s1001_SUFA"));
            assertFalse(access.check(auth, USER, WRITE, SERIE, "s1001"));
            assertFalse(access.check(auth, USER, WRITE, SERIE, null));
        }
    }

    @Nested
    class WriteOnQuestionnaire {

        private final Authentication designerOnS1001 = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");

        @Test
        void usesTheSerieOfTheQuestionnaire() {
            when(questionnaireJpaRepository.findSerieIdById("q1")).thenReturn(Optional.of("s1001"));
            when(questionnaireJpaRepository.findSerieIdById("q2")).thenReturn(Optional.of("s2002"));

            assertTrue(access.check(designerOnS1001, USER, WRITE, QUESTIONNAIRE, "q1"));
            assertFalse(access.check(designerOnS1001, USER, WRITE, QUESTIONNAIRE, "q2"));
        }

        @Test
        void questionnaireWithoutSerie() {
            when(questionnaireJpaRepository.findSerieIdById("q3")).thenReturn(Optional.empty());

            assertTrue(access.check(user(List.of(), "ROLE_DESIGNER"), USER, WRITE, QUESTIONNAIRE, "q3"));
            assertFalse(access.check(user(List.of()), USER, WRITE, QUESTIONNAIRE, "q3"));
        }

        @Test
        void profileIsCheckedBeforeTheSerie() {
            // no profile: denied without looking for the serie in database
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, WRITE, QUESTIONNAIRE, "q1"));
            // admin: granted without looking for the serie in database
            assertTrue(access.check(user(List.of(), "ROLE_ADMIN"), USER, WRITE, QUESTIONNAIRE, "q2"));
            verifyNoInteractions(questionnaireJpaRepository);
        }
    }

    @Nested
    class WriteOnVersion {

        private final Authentication designerOnS1001 = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");

        private Version version(String poguesId) {
            Version version = new Version();
            version.setPoguesId(poguesId);
            return version;
        }

        @Test
        void usesTheSerieOfTheQuestionnaireOfTheVersion() {
            UUID v1 = UUID.randomUUID();
            UUID v2 = UUID.randomUUID();
            when(questionnaireVersionRepository.getVersionByVersionId(v1, false)).thenReturn(version("q1"));
            when(questionnaireVersionRepository.getVersionByVersionId(v2, false)).thenReturn(version("q2"));
            when(questionnaireJpaRepository.findSerieIdById("q1")).thenReturn(Optional.of("s1001"));
            when(questionnaireJpaRepository.findSerieIdById("q2")).thenReturn(Optional.of("s2002"));

            assertTrue(access.check(designerOnS1001, USER, WRITE, VERSION, v1));
            assertFalse(access.check(designerOnS1001, USER, WRITE, VERSION, v2));
        }

        @Test
        void unknownVersion() {
            UUID unknown = UUID.randomUUID();
            when(questionnaireVersionRepository.getVersionByVersionId(unknown, false))
                    .thenThrow(new VersionNotFoundException("not found"));

            assertTrue(access.check(designerOnS1001, USER, WRITE, VERSION, unknown));
            assertFalse(access.check(user(List.of()), USER, WRITE, VERSION, unknown));
        }

        @Test
        void profileIsCheckedBeforeTheSerie() {
            assertFalse(access.check(user(List.of("PREA_s1001_SUFA")), USER, WRITE, VERSION, UUID.randomUUID()));
            assertTrue(access.check(user(List.of(), "ROLE_ADMIN"), USER, WRITE, VERSION, UUID.randomUUID()));
            verifyNoInteractions(questionnaireVersionRepository, questionnaireJpaRepository);
        }
    }
}
