package fr.insee.pogues.service;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import fr.insee.pogues.exception.questionnaire.QuestionnaireNotFoundException;
import fr.insee.pogues.model.dto.questionnaires.QuestionnairePermissionsDto;
import fr.insee.pogues.persistence.service.IQuestionnaireService;
import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Permissions of the current user for acting on a questionnaire.
 */
@Service
@AllArgsConstructor
public class QuestionnairePermissionsService {

    private final IQuestionnaireService questionnaireService;
    private final AccessSecurity accessSecurity;

    /**
     * Questionnaire permissions: currently only write permission on the questionnaire.
     * Same check as the {@code @PreAuthorize} of the questionnaire write endpoints: a user can write on the
     * questionnaire if they have rights on its serie (admins are granted, and a questionnaire without serie is
     * granted for every user).
     *
     * @throws QuestionnaireNotFoundException if the questionnaire does not exist
     */
    public QuestionnairePermissionsDto getQuestionnairePermissions(Authentication authentication, String questionnaireId) {
        questionnaireService.ensureExistsById(questionnaireId);
        // Write permission: Reuse the same check as PreAuthorize on questionnaire writing, for handling every auth rules (no auth, ADMIN full rights...)
        boolean writePermission = accessSecurity.check(authentication, RequiredProfile.USER, "WRITE", Resource.QUESTIONNAIRE, questionnaireId);
        return new QuestionnairePermissionsDto(writePermission);
    }
}
