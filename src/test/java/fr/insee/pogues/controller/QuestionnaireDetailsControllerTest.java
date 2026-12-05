package fr.insee.pogues.controller;

import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.WriteCase;
import fr.insee.pogues.configuration.log.LogInterceptor;
import fr.insee.pogues.configuration.properties.ApplicationProperties;
import fr.insee.pogues.configuration.auth.security.noauth.NoAuthAccessSecurity;
import fr.insee.pogues.exception.PoguesException;
import fr.insee.pogues.exception.details.QuestionnaireDetailsSerieForbiddenException;
import fr.insee.pogues.model.SurveyModeEnum;
import fr.insee.pogues.model.dto.details.QuestionnaireDetailsDto;
import fr.insee.pogues.service.QuestionnaireDetailsService;
import fr.insee.pogues.service.stub.QuestionnaireServiceStub;
import fr.insee.pogues.service.validation.ValidationResult;
import fr.insee.pogues.service.validation.steps.QuestionnaireDDIAgencyCheck;
import fr.insee.pogues.service.validation.steps.QuestionnaireDataCollectionCheck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuestionnaireDetailsControllerTest {

    private QuestionnaireDetailsController questionnaireDetailsController;
    private QuestionnaireServiceStub questionnaireServiceStub;

    @BeforeEach
    void beforeEach() {
        ApplicationProperties fooProperties = new ApplicationProperties("localhost", "http", null, null, null, "Pogues", "latest",null);
        questionnaireServiceStub = new QuestionnaireServiceStub();
        QuestionnaireDDIAgencyCheck ddiAgencyCheck = mock(QuestionnaireDDIAgencyCheck.class);
        QuestionnaireDataCollectionCheck dataCollectionCheck = mock(QuestionnaireDataCollectionCheck.class);
        when(ddiAgencyCheck.validateAgency(any())).thenReturn(ValidationResult.valid());
        when(dataCollectionCheck.validateDataCollection(any())).thenReturn(ValidationResult.valid());
        QuestionnaireDetailsService questionnaireDetailsService = new QuestionnaireDetailsService(
                questionnaireServiceStub, null, ddiAgencyCheck, dataCollectionCheck, new NoAuthAccessSecurity());
        questionnaireDetailsController = new QuestionnaireDetailsController(questionnaireDetailsService, fooProperties);
    }

    private static QuestionnaireDetailsDto buildDetails(String id) {
        return new QuestionnaireDetailsDto(
                id, "ENQLOG2026", "Enquête logement 2026", null,
                List.of(SurveyModeEnum.CAWI, SurveyModeEnum.CAPI), "fr.insee", "DR59-SNDI59");
    }

    @Test
    void testCreateQuestionnaireFromDetails() throws Exception {
        ResponseEntity<QuestionnaireDetailsDto> responseEntity =
                questionnaireDetailsController.createQuestionnaireFromDetails(buildDetails("m5noru0h"), null);

        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertEquals(
                List.of("http://localhost/api/persistence/questionnaire/m5noru0h"),
                responseEntity.getHeaders().get("Location"));
        QuestionnaireDetailsDto body = responseEntity.getBody();
        assertNotNull(body);
        assertEquals("m5noru0h", body.id());
        assertEquals("ENQLOG2026", body.name());
        assertNull(body.dataCollection());
        assertEquals("DR59-SNDI59", body.owner());

        // persisted Pogues model
        assertEquals(1, questionnaireServiceStub.getGetCreateQuestionnaireCalls());
        JsonNode persisted = questionnaireServiceStub.getQuestionnaireByID("m5noru0h");
        assertEquals("QUESTIONNAIRE", persisted.get("genericName").asString());
        assertEquals("FILTER", persisted.get("flowLogic").asString());
        assertEquals("VTL", persisted.get("formulasLanguage").asString());
        assertTrue(persisted.get("CodeLists").get("CodeList").isEmpty());
        assertTrue(persisted.get("Variables").get("Variable").isEmpty());
        assertTrue(persisted.get("childQuestionnaireRef").isEmpty());
        assertTrue(persisted.get("FlowControl").isEmpty());
        assertTrue(persisted.get("ComponentGroup").isEmpty());
        assertEquals(1, persisted.get("Child").size());
        JsonNode endSequence = persisted.get("Child").get(0);
        assertEquals("idendquest", endSequence.get("id").asString());
        assertEquals("QUESTIONNAIRE_END", endSequence.get("Name").asString());
        assertEquals("SequenceType", endSequence.get("type").asString());
        assertEquals(1, endSequence.get("depth").asInt());
        assertEquals("MODULE", endSequence.get("genericName").asString());
    }

    @Test
    void testCreateQuestionnaireFromDetailsConflict() throws Exception {
        questionnaireDetailsController.createQuestionnaireFromDetails(buildDetails("m5noru0h"), null);

        PoguesException exception = assertThrows(PoguesException.class,
                () -> questionnaireDetailsController.createQuestionnaireFromDetails(buildDetails("m5noru0h"), null));
        assertEquals(409, exception.getStatus());
    }

    /**
     * Write rights by serie, through HTTP: the tests above call the controller methods directly, which does not
     * go through the security checks.
     */
    @Nested
    @DisplayName("Write rights by serie")
    @EnableMethodSecurity
    @Import(SerieSecurityTestConfig.class)
    @WebMvcTest(QuestionnaireDetailsController.class)
    class SerieWriteRights {

        /** Valid details: the body is validated before the security check. */
        private static final String DETAILS = """
                {"id":"%s","name":"ENQLOG2026","label":"Enquête logement 2026","targetMode":["CAWI"],
                "agency":"fr.insee","owner":"DR59-SNDI59"}""";

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private QuestionnaireDetailsService questionnaireDetailsService;

        @MockitoBean
        private ApplicationProperties applicationProperties;

        @MockitoBean
        private LogInterceptor logInterceptor;

        @BeforeEach
        void resetMocks() {
            Mockito.reset(questionnaireDetailsService, logInterceptor);
            Mockito.when(logInterceptor.preHandle(any(), any(), any())).thenReturn(true);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void updateQuestionnaireDetails(WriteCase writeCase) throws Exception {
            mockMvc.perform(put("/api/persistence/questionnaire/{id}/details", writeCase.questionnaireId())
                            .contentType(MediaType.APPLICATION_JSON).content(DETAILS.formatted(writeCase.questionnaireId()))
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isOk()));
            verify(questionnaireDetailsService, writeCase.expectedServiceCalls())
                    .updateQuestionnaireDetailsById(eq(writeCase.questionnaireId()), any(), any());
        }

        @Test
        @DisplayName("Update with a serie on which the user has no write rights: 403")
        void updateQuestionnaireDetails_forbiddenSerie() throws Exception {
            Mockito.doThrow(new QuestionnaireDetailsSerieForbiddenException("s2002"))
                    .when(questionnaireDetailsService).updateQuestionnaireDetailsById(any(), any(), any());

            mockMvc.perform(put("/api/persistence/questionnaire/{id}/details", SerieSecurityTestConfig.Q_S1001)
                            .contentType(MediaType.APPLICATION_JSON).content(DETAILS.formatted(SerieSecurityTestConfig.Q_S1001))
                            .with(SerieSecurityTestConfig.designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Forbidden serie"))
                    .andExpect(jsonPath("$.detail").value(containsString("s2002")));
        }

        @Test
        @DisplayName("Create with a serie on which the user has no write rights: 403")
        void createQuestionnaireFromDetails_forbiddenSerie() throws Exception {
            Mockito.when(questionnaireDetailsService.createQuestionnaireFromDetails(any(), any()))
                    .thenThrow(new QuestionnaireDetailsSerieForbiddenException("s2002"));

            mockMvc.perform(post("/api/persistence/questionnaires/details")
                            .contentType(MediaType.APPLICATION_JSON).content(DETAILS.formatted("newquestionnaire"))
                            .with(SerieSecurityTestConfig.designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Forbidden serie"))
                    .andExpect(jsonPath("$.detail").value(containsString("s2002")));
        }
    }
}
