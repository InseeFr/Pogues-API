package fr.insee.pogues.service;

import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import fr.insee.pogues.exception.questionnaire.QuestionnaireSerieForbiddenException;
import fr.insee.pogues.model.DataCollection;
import fr.insee.pogues.model.Serie;
import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Check of the write rights on the serie sent in a request body (questionnaire or questionnaire details).
 * <p>
 * The {@code @PreAuthorize} of the endpoints only checks the existing questionnaire (its serie in database),
 * not the serie sent in the body: without this check, a user could assign a serie on which they have no rights.
 */
@Service
@AllArgsConstructor
public class SerieRightsService {

    private final AccessSecurity accessSecurity;

    /**
     * Check that the user can write on the serie of the given data collection.
     * Same rule as write on a serie: admins are granted, and a data collection without serie is granted.
     * @param dataCollection data collection sent in the body (can be null)
     * @param authentication current user
     * @throws QuestionnaireSerieForbiddenException if the user has no write rights on the serie
     */
    public void checkWriteRights(DataCollection dataCollection, Authentication authentication) {
        String serieId = Optional.ofNullable(dataCollection)
                .map(DataCollection::getSerie)
                .map(Serie::getId)
                .orElse(null);
        // Reuse the same check as PreAuthorize, for handling every auth rules (no auth, ADMIN full rights...)
        if (!accessSecurity.check(authentication, RequiredProfile.USER, "WRITE", Resource.SERIE, serieId)) {
            throw new QuestionnaireSerieForbiddenException(serieId);
        }
    }
}
