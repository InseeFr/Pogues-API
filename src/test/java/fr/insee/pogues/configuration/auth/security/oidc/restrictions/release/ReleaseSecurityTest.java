package fr.insee.pogues.configuration.auth.security.oidc.restrictions.release;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnRelease;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.domain.entity.db.ReleaseRequestDB;
import fr.insee.pogues.persistence.repository.jpa.ReleaseRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.Optional;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.ReleaseAction.READ;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.ReleaseAction.WRITE;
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
 * Release rule alone, with a mocked {@link QuestionnaireSecurity}: the whole chain is tested in
 * {@code OidcAccessSecurityTest}.
 */
class ReleaseSecurityTest {

    private final QuestionnaireSecurity questionnaireSecurity = mock(QuestionnaireSecurity.class);
    private final ReleaseRequestRepository releaseRequestRepository = mock(ReleaseRequestRepository.class);

    private final ReleaseSecurity releaseSecurity = new ReleaseSecurity(questionnaireSecurity, releaseRequestRepository);

    private final Authentication designer = user("ROLE_DESIGNER");

    private static Authentication user(String... authorities) {
        return new TestingAuthenticationToken("user", null, AuthorityUtils.createAuthorityList(authorities));
    }

    private boolean isGranted(Authentication auth, AccessRequest.ReleaseAction action, Long releaseRequestId) {
        return releaseSecurity.isGranted(new OnRelease(auth, USER, action, releaseRequestId));
    }

    private static ReleaseRequestDB releaseRequest(String poguesId) {
        ReleaseRequestDB releaseRequest = new ReleaseRequestDB();
        releaseRequest.setPoguesId(poguesId);
        return releaseRequest;
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.ReleaseAction.class, names = {"WRITE", "DELETE"})
    void delegatesToTheQuestionnaireOfTheRelease(AccessRequest.ReleaseAction action) {
        when(releaseRequestRepository.findById(1L)).thenReturn(Optional.of(releaseRequest("q1")));
        when(releaseRequestRepository.findById(2L)).thenReturn(Optional.of(releaseRequest("q2")));
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q1")).thenReturn(true);
        when(questionnaireSecurity.canWriteQuestionnaire(designer, "q2")).thenReturn(false);

        assertTrue(isGranted(designer, action, 1L));
        assertFalse(isGranted(designer, action, 2L));
    }

    @Test
    void unknownReleaseIsHandledAsAQuestionnaireWithoutId() {
        when(releaseRequestRepository.findById(9L)).thenReturn(Optional.empty());
        when(questionnaireSecurity.canWriteQuestionnaire(any(), isNull())).thenReturn(true);

        assertTrue(isGranted(designer, WRITE, 9L));
        verify(questionnaireSecurity).canWriteQuestionnaire(designer, null);
    }

    @Test
    void nullReleaseId() {
        when(questionnaireSecurity.canWriteQuestionnaire(any(), isNull())).thenReturn(true);

        assertTrue(isGranted(designer, WRITE, null));
        verifyNoInteractions(releaseRequestRepository);
    }

    @ParameterizedTest
    @EnumSource(value = AccessRequest.ReleaseAction.class, names = {"WRITE", "DELETE"})
    void adminIsNotSubjectToThisRule(AccessRequest.ReleaseAction action) {
        assertTrue(isGranted(user("ROLE_ADMIN"), action, 1L));
        verifyNoInteractions(releaseRequestRepository, questionnaireSecurity);
    }

    @Test
    void readIsNotSubjectToThisRule() {
        assertTrue(isGranted(designer, READ, 1L));
        verifyNoInteractions(releaseRequestRepository, questionnaireSecurity);
    }
}
