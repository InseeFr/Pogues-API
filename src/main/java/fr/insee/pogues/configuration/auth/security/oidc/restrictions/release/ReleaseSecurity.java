package fr.insee.pogues.configuration.auth.security.oidc.restrictions.release;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnRelease;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.domain.entity.db.ReleaseRequestDB;
import fr.insee.pogues.persistence.repository.jpa.ReleaseRequestRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Release rule, for {@link Resource#RELEASE}: one release (or release request), by its id.
 * <p>
 * For now, only writes (e.g. deletion) are restricted: the user needs the write rights on the questionnaire of the
 * release ({@link QuestionnaireSecurity}). Admins are not subject to it.
 */
@Component
public class ReleaseSecurity {

    private final QuestionnaireSecurity questionnaireSecurity;
    private final ReleaseRequestRepository releaseRequestRepository;

    public ReleaseSecurity(QuestionnaireSecurity questionnaireSecurity,
                           ReleaseRequestRepository releaseRequestRepository) {
        this.questionnaireSecurity = questionnaireSecurity;
        this.releaseRequestRepository = releaseRequestRepository;
    }

    /**
     * <ul>
     *     <li>read: granted;</li>
     *     <li>admin: granted;</li>
     *     <li>otherwise the user needs the write rights on the questionnaire of the release.</li>
     * </ul>
     */
    public boolean isGranted(OnRelease request) {
        return switch (request.action()) {
            case READ -> true;
            case WRITE, DELETE -> isWriteGranted(request);
        };
    }

    private boolean isWriteGranted(OnRelease request) {
        if (AuthorityPrivileges.hasAdminPrivileges(request.authentication())) {
            return true;
        }
        return canWriteRelease(request.authentication(), request.releaseRequestId());
    }

    /**
     * Write rights on a release, without the admin bypass.
     * <p>
     * A release that does not exist is handled as a questionnaire without serie: the access is granted,
     * so that the endpoint returns its usual 404.
     */
    public boolean canWriteRelease(Authentication authentication, Long releaseRequestId) {
        return questionnaireSecurity.canWriteQuestionnaire(authentication, findQuestionnaireId(releaseRequestId));
    }

    /** @return the id of the questionnaire of the release, {@code null} if the release does not exist */
    private String findQuestionnaireId(Long releaseRequestId) {
        if (releaseRequestId == null) {
            return null;
        }
        return releaseRequestRepository.findById(releaseRequestId)
                .map(ReleaseRequestDB::getPoguesId)
                .orElse(null);
    }
}
