package fr.insee.pogues.model.dto.questionnaires;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Permissions of the current user on a questionnaire.
 *
 * @param write true if the user can modify the questionnaire
 */
public record QuestionnairePermissionsDto(
        @JsonProperty("WRITE") boolean write
) {
}
