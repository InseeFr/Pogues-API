package fr.insee.pogues.exception.questionnaire;

/**
 * Exception that is thrown when one tries to create or update a questionnaire with a serie
 * on which the user has no write rights.
 */
public class QuestionnaireSerieForbiddenException extends RuntimeException {

    public QuestionnaireSerieForbiddenException(String serieId) {
        super(String.format("You are not allowed to assign the serie \"%s\" to a questionnaire", serieId));
    }
}
