package fr.insee.pogues.configuration.auth.security.oidc.restrictions.version;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnVersion;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.exception.variables.VersionNotFoundException;
import fr.insee.pogues.persistence.repository.QuestionnaireVersionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Version rule, for {@link Resource#VERSION}.
 * <p>
 * For now, only writes (e.g. restore) are restricted: the user needs the write rights on the questionnaire of the
 * version ({@link QuestionnaireSecurity}), and admins are not subject to it. This is the place to add other
 * version restrictions.
 */
@Component
public class VersionSecurity {

    private final QuestionnaireSecurity questionnaireSecurity;
    private final QuestionnaireVersionRepository questionnaireVersionRepository;

    public VersionSecurity(QuestionnaireSecurity questionnaireSecurity,
                           QuestionnaireVersionRepository questionnaireVersionRepository) {
        this.questionnaireSecurity = questionnaireSecurity;
        this.questionnaireVersionRepository = questionnaireVersionRepository;
    }

    /**
     * <ul>
     *     <li>not a write or a delete on a version: granted (not subject to this rule);</li>
     *     <li>admin: granted;</li>
     *     <li>otherwise the user needs the write rights on the questionnaire of the version.</li>
     * </ul>
     */
    public boolean isGranted(OnVersion request) {
        return switch (request.action()) {
            case READ -> true;
            case WRITE, DELETE -> isWriteGranted(request);
        };
    }

    private boolean isWriteGranted(OnVersion request) {
        if (AuthorityPrivileges.hasAdminPrivileges(request.authentication())) {
            return true;
        }
        return canWriteVersion(request.authentication(), request.versionId());
    }

    /**
     * Write rights on a version, without the admin bypass.
     * <p>
     * A version that does not exist is handled as a questionnaire without serie: the access is granted,
     * so that the endpoint returns its usual 404.
     */
    public boolean canWriteVersion(Authentication authentication, UUID versionId) {
        return questionnaireSecurity.canWriteQuestionnaire(authentication, findQuestionnaireId(versionId));
    }

    /** @return the id of the questionnaire of the version, {@code null} if the version does not exist */
    private String findQuestionnaireId(UUID versionId) {
        if (versionId == null) {
            return null;
        }
        try {
            return questionnaireVersionRepository.getVersionByVersionId(versionId, false).getPoguesId();
        } catch (VersionNotFoundException e) {
            return null;
        }
    }
}
