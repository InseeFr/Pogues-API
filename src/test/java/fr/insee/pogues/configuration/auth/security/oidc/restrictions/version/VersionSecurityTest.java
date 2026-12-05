package fr.insee.pogues.configuration.auth.security.oidc.restrictions.version;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnVersion;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.domain.entity.db.Version;
import fr.insee.pogues.exception.variables.VersionNotFoundException;
import fr.insee.pogues.persistence.repository.QuestionnaireVersionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.util.UUID;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.VersionAction.READ;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.VersionAction.WRITE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Version rule alone, with a mocked {@link QuestionnaireSecurity}: the whole chain is tested in
 * {@code AccessSecurityTest}.
 */
class VersionSecurityTest {

    private final QuestionnaireSecurity questionnaireSecurity = mock(QuestionnaireSecurity.class);
    private final QuestionnaireVersionRepository questionnaireVersionRepository = mock(QuestionnaireVersionRepository.class);

    private final VersionSecurity versionSecurity = new VersionSecurity(questionnaireSecurity, questionnaireVersionRepository);

    private final Authentication designer = user("ROLE_DESIGNER");

    private static Authentication user(String... authorities) {
        return new TestingAuthenticationToken("user", null, AuthorityUtils.createAuthorityList(authorities));
    }

    private boolean isGranted(Authentication auth, AccessRequest.VersionAction action, UUID versionId) {
        return versionSecurity.isGranted(new OnVersion(auth, USER, action, versionId));
    }

    private static Version version(String poguesId) {
        Version version = new Version();
        version.setPoguesId(poguesId);
        return version;
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.VersionAction.class, names = {"WRITE", "DELETE"})
    void delegatesToTheQuestionnaireOfTheVersion(AccessRequest.VersionAction action) {
        UUID v1 = UUID.randomUUID();
        UUID v2 = UUID.randomUUID();
        when(questionnaireVersionRepository.getVersionByVersionId(v1, false)).thenReturn(version("q1"));
        when(questionnaireVersionRepository.getVersionByVersionId(v2, false)).thenReturn(version("q2"));
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q1")).thenReturn(true);
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q2")).thenReturn(false);

        assertTrue(isGranted(designer, action, v1));
        assertFalse(isGranted(designer, action, v2));
    }

    @Test
    void unknownVersionIsHandledAsAQuestionnaireWithoutId() {
        UUID unknown = UUID.randomUUID();
        when(questionnaireVersionRepository.getVersionByVersionId(unknown, false))
                .thenThrow(new VersionNotFoundException("not found"));
        when(questionnaireSecurity.canWriteQuestionnaire(any(), isNull())).thenReturn(true);

        assertTrue(isGranted(designer, WRITE, unknown));
        verify(questionnaireSecurity).canWriteQuestionnaire(designer, null);
    }

    @Test
    void nullVersionId() {
        when(questionnaireSecurity.canWriteQuestionnaire(any(), isNull())).thenReturn(true);

        assertTrue(isGranted(designer, WRITE, null));
        verifyNoInteractions(questionnaireVersionRepository);
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.VersionAction.class, names = {"WRITE", "DELETE"})
    void adminIsNotSubjectToThisRule(AccessRequest.VersionAction action) {
        assertTrue(isGranted(user("ROLE_ADMIN"), action, UUID.randomUUID()));
        verifyNoInteractions(questionnaireVersionRepository, questionnaireSecurity);
    }

    @Test
    void readIsNotSubjectToThisRule() {
        assertTrue(isGranted(designer, READ, UUID.randomUUID()));
        verifyNoInteractions(questionnaireVersionRepository, questionnaireSecurity);
    }
}
