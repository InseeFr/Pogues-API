package fr.insee.pogues.exception.questionnaire;

import fr.insee.pogues.controller.QuestionnaireController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice(assignableTypes = QuestionnaireController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class QuestionnaireControllerAdvice {

    @ExceptionHandler(QuestionnaireSerieForbiddenException.class)
    public ProblemDetail handleQuestionnaireSerieForbidden(QuestionnaireSerieForbiddenException ex, HttpServletRequest request) {

        ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problemDetail.setTitle("Forbidden serie");
        problemDetail.setDetail(ex.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        return problemDetail;
    }
}
