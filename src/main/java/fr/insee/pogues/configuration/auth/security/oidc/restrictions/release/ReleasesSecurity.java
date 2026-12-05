package fr.insee.pogues.configuration.auth.security.oidc.restrictions.release;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnReleases;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import org.springframework.stereotype.Component;

/**
 * Releases rule, for {@link Resource#RELEASES}: the releases (or release requests) of a questionnaire, by the questionnaire id.
 * <p>
 * For now, only writes are restricted: the user needs the write rights on the questionnaire
 * ({@link QuestionnaireSecurity}). Admins are not subject to it.
 */
@Component
public class ReleasesSecurity {

    private final QuestionnaireSecurity questionnaireSecurity;

    public ReleasesSecurity(QuestionnaireSecurity questionnaireSecurity) {
        this.questionnaireSecurity = questionnaireSecurity;
    }

    /**
     * <ul>
     *     <li>read: granted;</li>
     *     <li>admin: granted;</li>
     *     <li>otherwise the user needs the write rights on the questionnaire.</li>
     * </ul>
     */
    public boolean isGranted(OnReleases request) {
        return switch (request.action()) {
            case READ -> true;
            case WRITE, DELETE -> isWriteGranted(request);
        };
    }

    private boolean isWriteGranted(OnReleases request) {
        if (AuthorityPrivileges.hasAdminPrivileges(request.authentication())) {
            return true;
        }
        return questionnaireSecurity.canWriteQuestionnaire(request.authentication(), request.questionnaireId());
    }
}
