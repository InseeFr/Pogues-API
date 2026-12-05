package fr.insee.pogues.configuration.auth.security.oidc.restrictions.release;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnReleases;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.ReleasesAction.READ;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.ReleasesAction.WRITE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Releases rule alone, with a mocked {@link QuestionnaireSecurity}: the whole chain is tested in
 * {@code OidcAccessSecurityTest}.
 */
class ReleasesSecurityTest {

    private final QuestionnaireSecurity questionnaireSecurity = mock(QuestionnaireSecurity.class);

    private final ReleasesSecurity releasesSecurity = new ReleasesSecurity(questionnaireSecurity);

    private final Authentication designer = user("ROLE_DESIGNER");

    private static Authentication user(String... authorities) {
        return new TestingAuthenticationToken("user", null, AuthorityUtils.createAuthorityList(authorities));
    }

    private boolean isGranted(Authentication auth, AccessRequest.ReleasesAction action, String questionnaireId) {
        return releasesSecurity.isGranted(new OnReleases(auth, USER, action, questionnaireId));
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.ReleasesAction.class, names = {"WRITE", "DELETE"})
    void writeDelegatesToTheQuestionnaire(AccessRequest.ReleasesAction action) {
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q1")).thenReturn(true);
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q2")).thenReturn(false);

        assertTrue(isGranted(designer, action, "q1"));
        assertFalse(isGranted(designer, action, "q2"));
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.ReleasesAction.class, names = {"WRITE", "DELETE"})
    void adminIsNotSubjectToThisRule(AccessRequest.ReleasesAction action) {
        assertTrue(isGranted(user("ROLE_ADMIN"), action, "q2"));
        verifyNoInteractions(questionnaireSecurity);
    }

    @Test
    void readIsNotSubjectToThisRule() {
        assertTrue(isGranted(designer, READ, "q2"));
        verifyNoInteractions(questionnaireSecurity);
    }
}
