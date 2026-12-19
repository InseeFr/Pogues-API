package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import fr.insee.pogues.service.serie.SerieRolesService;
import fr.insee.pogues.configuration.auth.MethodSecurityConfiguration;
import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.OidcAccessSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.profile.ProfileSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleaseSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleasesSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.version.VersionSecurity;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import fr.insee.pogues.domain.entity.db.ReleaseRequestDB;
import fr.insee.pogues.domain.entity.db.Version;
import fr.insee.pogues.persistence.repository.QuestionnaireVersionRepository;
import fr.insee.pogues.persistence.repository.jpa.QuestionnaireJpaRepository;
import fr.insee.pogues.persistence.repository.jpa.ReleaseRequestRepository;
import org.mockito.Mockito;
import org.mockito.verification.VerificationMode;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test configuration for the write rights by serie in controller tests ({@code @WebMvcTest}).
 * <p>
 * Usage, on the test class:
 * <pre>
 * &#64;EnableMethodSecurity
 * &#64;Import(SerieSecurityTestConfig.class)
 * </pre>
 * It provides the method security, the real {@link OidcAccessSecurity} and its rules, with mocked repositories that know three questionnaires
 * ({@link #Q_S1001}, {@link #Q_S2002}, {@link #Q_WITHOUT_SERIE}) and one version of each.
 * <p>
 * Each write endpoint is tested with {@link #writeCases()}:
 * <pre>
 * &#64;ParameterizedTest(name = "{0}")
 * &#64;MethodSource(SerieSecurityTestConfig.WRITE_CASES)
 * void upsertSomething(WriteCase writeCase) { ... }
 * </pre>
 */
@TestConfiguration
@Import(MethodSecurityConfiguration.class)
public class SerieSecurityTestConfig {

    /** Value for {@code @MethodSource}, to use {@link #writeCases()} from any test class. */
    public static final String WRITE_CASES =
            "fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig#writeCases";

    /** Questionnaire of serie s1001. */
    public static final String Q_S1001 = "qs1001";
    /** Questionnaire of serie s2002. */
    public static final String Q_S2002 = "qs2002";
    /** Questionnaire without serie. */
    public static final String Q_WITHOUT_SERIE = "qwithoutserie";

    private static final Map<String, UUID> VERSIONS = Map.of(
            Q_S1001, UUID.fromString("00000000-0000-0000-0000-000000000001"),
            Q_S2002, UUID.fromString("00000000-0000-0000-0000-000000000002"),
            Q_WITHOUT_SERIE, UUID.fromString("00000000-0000-0000-0000-000000000003"));

    private static final Map<String, Long> RELEASE_REQUESTS = Map.of(
            Q_S1001, 1L,
            Q_S2002, 2L,
            Q_WITHOUT_SERIE, 3L);

    private static final String SERIE_ROLE_PREFIX = "PREA_";
    private static final String SERIE_ROLE_SUFFIX = "_SUFA";

    @Bean
    QuestionnaireJpaRepository questionnaireJpaRepository() {
        QuestionnaireJpaRepository repository = Mockito.mock(QuestionnaireJpaRepository.class);
        Mockito.when(repository.findSerieIdById(Q_S1001)).thenReturn(Optional.of("s1001"));
        Mockito.when(repository.findSerieIdById(Q_S2002)).thenReturn(Optional.of("s2002"));
        Mockito.when(repository.findSerieIdById(Q_WITHOUT_SERIE)).thenReturn(Optional.empty());
        return repository;
    }

    @Bean
    QuestionnaireVersionRepository questionnaireVersionRepository() {
        QuestionnaireVersionRepository repository = Mockito.mock(QuestionnaireVersionRepository.class);
        VERSIONS.forEach((questionnaireId, versionId) ->
                Mockito.when(repository.getVersionByVersionId(eq(versionId), eq(false))).thenReturn(version(questionnaireId)));
        return repository;
    }

    @Bean
    ReleaseRequestRepository releaseRequestRepository() {
        ReleaseRequestRepository repository = Mockito.mock(ReleaseRequestRepository.class);
        RELEASE_REQUESTS.forEach((questionnaireId, releaseRequestId) ->
                Mockito.when(repository.findById(releaseRequestId)).thenReturn(Optional.of(releaseRequest(questionnaireId))));
        return repository;
    }

    @Bean
    SerieRolesService serieRolesService() {
        return new SerieRolesService(
                new OidcProperties(true, null, null, null, "", null, null, null, null),
                new RoleProperties(null, null, null, null,
                        new RoleProperties.SerieRoleProperties(List.of(SERIE_ROLE_PREFIX), List.of(SERIE_ROLE_SUFFIX))),
                new SerieRightsProperties(true));
    }

    @Bean
    SerieSecurity serieSecurity(SerieRolesService serieRolesService) {
        return new SerieSecurity(serieRolesService);
    }

    @Bean
    QuestionnaireSecurity questionnaireSecurity(SerieSecurity serieSecurity,
                                                QuestionnaireJpaRepository questionnaireJpaRepository) {
        return new QuestionnaireSecurity(serieSecurity, questionnaireJpaRepository);
    }

    @Bean
    VersionSecurity versionSecurity(QuestionnaireSecurity questionnaireSecurity,
                                    QuestionnaireVersionRepository questionnaireVersionRepository) {
        return new VersionSecurity(questionnaireSecurity, questionnaireVersionRepository);
    }

    @Bean
    ReleaseSecurity releaseSecurity(QuestionnaireSecurity questionnaireSecurity,
                                    ReleaseRequestRepository releaseRequestRepository) {
        return new ReleaseSecurity(questionnaireSecurity, releaseRequestRepository);
    }

    @Bean
    ReleasesSecurity releasesSecurity(QuestionnaireSecurity questionnaireSecurity) {
        return new ReleasesSecurity(questionnaireSecurity);
    }

    /** Bean used by every {@code @PreAuthorize} of the controllers. */
    @Bean(AccessSecurity.BEAN_NAME)
    AccessSecurity accessSecurity(SerieSecurity serieSecurity, QuestionnaireSecurity questionnaireSecurity,
                                  VersionSecurity versionSecurity, ReleaseSecurity releaseSecurity,
                                  ReleasesSecurity releasesSecurity) {
        return new OidcAccessSecurity(new ProfileSecurity(), serieSecurity, questionnaireSecurity,
                versionSecurity, releaseSecurity, releasesSecurity);
    }

    private static Version version(String poguesId) {
        Version version = new Version();
        version.setPoguesId(poguesId);
        return version;
    }

    private static ReleaseRequestDB releaseRequest(String poguesId) {
        ReleaseRequestDB releaseRequest = new ReleaseRequestDB();
        releaseRequest.setPoguesId(poguesId);
        return releaseRequest;
    }

    /** @return the id of the version of the given questionnaire */
    public static UUID versionOf(String questionnaireId) {
        return VERSIONS.get(questionnaireId);
    }

    /** @return the id of the release request of the given questionnaire */
    public static Long releaseRequestOf(String questionnaireId) {
        return RELEASE_REQUESTS.get(questionnaireId);
    }

    // ---- Users ----

    private static RequestPostProcessor user(String profile, String... serieIds) {
        List<String> serieRoles = Arrays.stream(serieIds)
                .map(serieId -> SERIE_ROLE_PREFIX + serieId + SERIE_ROLE_SUFFIX)
                .toList();
        return jwt()
                .jwt(j -> j.claim("realm_access", Map.of("roles", serieRoles)))
                .authorities(profile == null
                        ? AuthorityUtils.NO_AUTHORITIES
                        : AuthorityUtils.createAuthorityList(profile));
    }

    /** Admin, without any serie role. */
    public static RequestPostProcessor admin() {
        return user("ROLE_ADMIN");
    }

    /** Designer, with the roles of the given series. */
    public static RequestPostProcessor designer(String... serieIds) {
        return user("ROLE_DESIGNER", serieIds);
    }

    /** Web client, with the roles of the given series. */
    public static RequestPostProcessor webclient(String... serieIds) {
        return user("ROLE_WEBCLIENT", serieIds);
    }

    /** No profile, only the roles of the given series. */
    public static RequestPostProcessor withoutProfile(String... serieIds) {
        return user(null, serieIds);
    }

    // ---- Cases ----

    /**
     * A user writing on a questionnaire, and whether it is allowed.
     *
     * @param description     name of the case, displayed in the test report
     * @param user            the user
     * @param questionnaireId the questionnaire written ({@link #Q_S1001}, {@link #Q_S2002} or {@link #Q_WITHOUT_SERIE})
     * @param allowed         whether the write is allowed
     */
    public record WriteCase(String description, RequestPostProcessor user, String questionnaireId, boolean allowed) {

        /** @return the version of the questionnaire, for endpoints working on a version */
        public UUID versionId() {
            return versionOf(questionnaireId);
        }

        /** @return the release request of the questionnaire, for endpoints working on a release */
        public Long releaseRequestId() {
            return releaseRequestOf(questionnaireId);
        }

        /** @return the expected status: the given one if allowed, 403 otherwise */
        public ResultMatcher expectedStatus(ResultMatcher statusIfAllowed) {
            return allowed ? statusIfAllowed : status().isForbidden();
        }

        /** @return how many times the service must be called: once if allowed, never otherwise */
        public VerificationMode expectedServiceCalls() {
            return allowed ? Mockito.times(1) : Mockito.never();
        }

        @Override
        public String toString() {
            return description;
        }
    }

    /** Cases to test on every write endpoint of a questionnaire. */
    public static Stream<WriteCase> writeCases() {
        return Stream.of(
                new WriteCase("designer with the role of the serie", designer("s1001"), Q_S1001, true),
                new WriteCase("designer without the role of the serie", designer("s1001"), Q_S2002, false),
                new WriteCase("designer, questionnaire without serie", designer(), Q_WITHOUT_SERIE, true),
                new WriteCase("webclient with the role of the serie", webclient("s1001"), Q_S1001, true),
                new WriteCase("webclient without the role of the serie", webclient(), Q_S1001, false),
                new WriteCase("admin without serie role", admin(), Q_S2002, true),
                new WriteCase("role of the serie without profile", withoutProfile("s1001"), Q_S1001, false),
                new WriteCase("no profile, questionnaire without serie", withoutProfile(), Q_WITHOUT_SERIE, false));
    }
}
