package fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnQuestionnaire;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurity;
import fr.insee.pogues.persistence.repository.jpa.QuestionnaireJpaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Questionnaire rule, for {@link Resource#QUESTIONNAIRE}. The parts of a questionnaire (variables, codes lists,
 * loops…) are checked as the questionnaire itself.
 * <p>
 * For now, only writing is restricted: the user needs the rights on the serie of the questionnaire
 * ({@link SerieSecurity}). Admins are not subject to it.
 */
@Component
public class QuestionnaireSecurity {

    private final SerieSecurity serieSecurity;
    private final QuestionnaireJpaRepository questionnaireJpaRepository;

    public QuestionnaireSecurity(SerieSecurity serieSecurity, QuestionnaireJpaRepository questionnaireJpaRepository) {
        this.serieSecurity = serieSecurity;
        this.questionnaireJpaRepository = questionnaireJpaRepository;
    }

    /**
     * <ul>
     *     <li>read/transform/visualize a questionnaire: granted;</li>
     *     <li>admin: granted;</li>
     *     <li>otherwise (write, delete, publish) the user needs the rights on the serie of the questionnaire.</li>
     * </ul>
     */
    public boolean isGranted(OnQuestionnaire request) {
        return switch (request.action()) {
            case READ, TRANSFORM, VISUALIZE -> true;
            case WRITE, DELETE, PUBLISH -> isWriteGranted(request);
        };
    }

    private boolean isWriteGranted(OnQuestionnaire request) {
        if (AuthorityPrivileges.hasAdminPrivileges(request.authentication())) {
            return true;
        }
        return canWriteQuestionnaire(request.authentication(), request.questionnaireId());
    }

    /**
     * Write rights on an existing questionnaire, according to its current serie, without the admin
     * bypass. A questionnaire without serie, or which does not exist, is granted.
     */
    public boolean canWriteQuestionnaire(Authentication authentication, String questionnaireId) {
        String serieId = questionnaireId == null
                ? null
                : questionnaireJpaRepository.findSerieIdById(questionnaireId).orElse(null);
        return serieSecurity.hasSerieRights(authentication, serieId);
    }
}
