package fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire;

import fr.insee.pogues.service.serie.SerieRolesService;
import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnQuestionnaire;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurity;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import fr.insee.pogues.persistence.repository.jpa.QuestionnaireJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.QuestionnaireAction.READ;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.QuestionnaireAction.WRITE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Questionnaire rule alone: the whole chain (profile first) is tested in {@code AccessSecurityTest}.
 */
class QuestionnaireSecurityTest {

    private final QuestionnaireJpaRepository questionnaireJpaRepository = mock(QuestionnaireJpaRepository.class);

    private final QuestionnaireSecurity questionnaireSecurity = new QuestionnaireSecurity(
            new SerieSecurity(new SerieRolesService(
                    new OidcProperties(true, null, null, null, "", null, null, null, null),
                    new RoleProperties(null, null, null, null,
                            new RoleProperties.SerieRoleProperties(List.of("PREA_"), List.of("_SUFA"))),
                    new SerieRightsProperties(true))),
            questionnaireJpaRepository);

    private final Authentication userOnS1001 = user(List.of("PREA_s1001_SUFA"), "ROLE_DESIGNER");

    private static Authentication user(List<String> tokenRoles, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("sub", "user")
                .claim("realm_access", Map.of("roles", tokenRoles))
                .build();
        return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList(authorities));
    }

    private boolean isGranted(Authentication auth, AccessRequest.QuestionnaireAction action, String questionnaireId) {
        return questionnaireSecurity.isGranted(new OnQuestionnaire(auth, USER, action, questionnaireId));
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.QuestionnaireAction.class, names = {"WRITE", "DELETE", "PUBLISH"})
    void usesTheSerieOfTheQuestionnaire(AccessRequest.QuestionnaireAction action) {
        when(questionnaireJpaRepository.findSerieIdById("q1")).thenReturn(Optional.of("s1001"));
        when(questionnaireJpaRepository.findSerieIdById("q2")).thenReturn(Optional.of("s2002"));

        assertTrue(isGranted(userOnS1001, action, "q1"));
        assertFalse(isGranted(userOnS1001, action, "q2"));
    }

    @Test
    void questionnaireWithoutSerieOrUnknown() {
        when(questionnaireJpaRepository.findSerieIdById(any())).thenReturn(Optional.empty());

        assertTrue(isGranted(userOnS1001, WRITE, "unknown"));
        assertTrue(isGranted(user(List.of(), "ROLE_DESIGNER"), WRITE, "unknown"));
    }

    @Test
    void nullQuestionnaireId() {
        assertTrue(isGranted(userOnS1001, WRITE, null));
        verifyNoInteractions(questionnaireJpaRepository);
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.QuestionnaireAction.class, names = {"WRITE", "DELETE", "PUBLISH"})
    void adminIsNotSubjectToTheSerieRights(AccessRequest.QuestionnaireAction action) {
        assertTrue(isGranted(user(List.of(), "ROLE_ADMIN"), action, "q2"));
        verifyNoInteractions(questionnaireJpaRepository);
    }

    @Test
    void canWriteQuestionnaireHasNoAdminBypass() {
        when(questionnaireJpaRepository.findSerieIdById("q2")).thenReturn(Optional.of("s2002"));

        assertFalse(questionnaireSecurity.canWriteQuestionnaire(user(List.of(), "ROLE_ADMIN"), "q2"));
    }

    @Test
    void readIsNotSubjectToThisRule() {
        Authentication noSerie = user(List.of(), "ROLE_DESIGNER");
        assertTrue(isGranted(noSerie, READ, "q2"));
        verifyNoInteractions(questionnaireJpaRepository);
    }
}
