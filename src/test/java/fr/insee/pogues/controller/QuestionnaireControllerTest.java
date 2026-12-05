package fr.insee.pogues.controller;

import fr.insee.pogues.configuration.auth.security.noauth.NoAuthAccessSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.WriteCase;
import fr.insee.pogues.configuration.auth.user.User;
import fr.insee.pogues.configuration.auth.user.UserProvider;
import fr.insee.pogues.configuration.log.LogInterceptor;
import fr.insee.pogues.configuration.properties.ApplicationProperties;
import fr.insee.pogues.exception.validation.QuestionnaireIdentifierException;
import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.model.dto.questionnaires.QuestionnaireSearchResultDTO;
import fr.insee.pogues.persistence.service.IQuestionnaireService;
import fr.insee.pogues.persistence.service.JSONLunaticService;
import fr.insee.pogues.persistence.service.PublicEnemyVariableService;
import fr.insee.pogues.model.DataCollection;
import fr.insee.pogues.model.Questionnaire;
import fr.insee.pogues.model.Serie;
import fr.insee.pogues.exception.questionnaire.QuestionnaireNotFoundException;
import fr.insee.pogues.service.QuestionnairePermissionsService;
import fr.insee.pogues.service.QuestionnaireSearchService;
import fr.insee.pogues.service.SerieRightsService;
import fr.insee.pogues.service.SuggesterVisuService;
import fr.insee.pogues.utils.PoguesSerializer;
import fr.insee.pogues.service.stub.QuestionnaireServiceStub;
import fr.insee.pogues.service.validation.ModelValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuestionnaireControllerTest {

    private QuestionnaireController questionnaireController;
    private QuestionnaireServiceStub questionnaireServiceStub;
    private QuestionnaireSearchService questionnaireSearchService;

    @BeforeEach
    void beforeEach() {
        ApplicationProperties fooProperties = new ApplicationProperties("localhost", "http", null, null, null, "Pogues", "latest",null);
        questionnaireServiceStub = new QuestionnaireServiceStub();
        questionnaireSearchService = mock(QuestionnaireSearchService.class);
        questionnaireController = new QuestionnaireController(
                fooProperties, questionnaireServiceStub, null, null, null, null,
                new ModelValidationService(null, null), questionnaireSearchService,
                new SerieRightsService(new NoAuthAccessSecurity()), null);
    }

    @Test
    void testCreateBadIdQuestionnaire() {
        // Given
        // a questionnaire with a valid id
        ObjectNode fakeQuestionnaire = JsonNodeFactory.instance.objectNode();
        fakeQuestionnaire.put("id","bad-id"); // '-' is not allowed in id

        // When
        // calling the "create questionnaire" controller
        // test if exception is thrown
        QuestionnaireIdentifierException identifierException = assertThrows(
                QuestionnaireIdentifierException.class,
                () -> questionnaireController.createQuestionnaire(fakeQuestionnaire, null));

        // Then
        assertEquals("Invalid questionnaire identifier: bad-id", identifierException.getMessage());

        // test if the method of create questionnaire is never called
        assertEquals(0, questionnaireServiceStub.getGetCreateQuestionnaireCalls());
    }

    @Test
    void testCreateGoodIdQuestionnaire() {
        // Given
        // a questionnaire with a valid id
        ObjectNode fakeQuestionnaire = JsonNodeFactory.instance.objectNode();
        String goodId = "foo12345";
        fakeQuestionnaire.put("id", goodId);
        // When
        // calling the "create questionnaire" controller
        // test that no exception is thrown
        ResponseEntity<Object> responseEntity = assertDoesNotThrow(() ->
                questionnaireController.createQuestionnaire(fakeQuestionnaire, null));

        // Then
        // test if the method of create questionnaire is called
        assertEquals(1, questionnaireServiceStub.getGetCreateQuestionnaireCalls());
        // test content of response
        List<String> location = responseEntity.getHeaders().get("Location");
        assertNotNull(location);
        assertEquals(1, location.size());
        assertEquals("http://localhost/api/persistence/questionnaire/foo12345", location.getFirst());
        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
    }

    @Test
    void testSearchQuestionnairesByOwnerAndSerie() {
        // Given
        // two questionnaires, only the first one matching the owner and the serie id
        QuestionnaireSearchResultDTO q1 = new QuestionnaireSearchResultDTO("q1", "Questionnaire 1", "2026-10-29T10:00:00.000+0100", "own01",
                new SerieDto("s1234", "https://example.fr/serie/s1234", "Serie label", "Serie alt label"));
        when(questionnaireSearchService.searchQuestionnaires("own01", "s1234")).thenReturn(List.of(q1));

        // When
        // calling the "search questionnaires" controller with filters
        ResponseEntity<List<QuestionnaireSearchResultDTO>> responseEntity =
                questionnaireController.searchQuestionnairesByOwnerAndSerie("own01", "s1234");

        // Then
        // only the matching questionnaire is returned
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(List.of(q1), responseEntity.getBody());
    }

    @Test
    void testSearchQuestionnairesWithoutFilter() {
        // Given
        // two questionnaires, the second one without serie
        QuestionnaireSearchResultDTO q1 = new QuestionnaireSearchResultDTO("q1", "Questionnaire 1", "2026-10-29T10:00:00.000+0100", "own01",
                new SerieDto("s1234", "https://example.fr/serie/s1234", "Serie label", "Serie alt label"));
        QuestionnaireSearchResultDTO q2 = new QuestionnaireSearchResultDTO("q2", "Questionnaire 2", "2026-10-29T10:00:00.000+0100", "own02", null);
        when(questionnaireSearchService.searchQuestionnaires(null, null)).thenReturn(List.of(q1, q2));

        // When
        // calling the "search questionnaires" controller without filter
        ResponseEntity<List<QuestionnaireSearchResultDTO>> responseEntity =
                questionnaireController.searchQuestionnairesByOwnerAndSerie(null, null);

        // Then
        // both questionnaires are returned
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(List.of(q1, q2), responseEntity.getBody());
    }

    /**
     * Write rights by serie, through HTTP: the tests above call the controller methods directly, which does not
     * go through the security checks.
     */
    @Nested
    @DisplayName("Write rights by serie")
    @EnableMethodSecurity
    @Import({SerieSecurityTestConfig.class, SerieRightsService.class, QuestionnairePermissionsService.class})
    @WebMvcTest(QuestionnaireController.class)
    class SerieWriteRights {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean private ApplicationProperties applicationProperties;
        @MockitoBean private IQuestionnaireService questionnaireService;
        @MockitoBean private JSONLunaticService jsonLunaticService;
        @MockitoBean private PublicEnemyVariableService publicEnemyVariableService;
        @MockitoBean private SuggesterVisuService suggesterVisuService;
        @MockitoBean private UserProvider userProvider;
        @MockitoBean private ModelValidationService modelValidationService;
        @MockitoBean private QuestionnaireSearchService questionnaireSearchService;
        @MockitoBean private LogInterceptor logInterceptor;

        @BeforeEach
        void resetMocks() {
            Mockito.reset(questionnaireService, jsonLunaticService, userProvider, logInterceptor);
            Mockito.when(logInterceptor.preHandle(any(), any(), any())).thenReturn(true);
            Mockito.when(userProvider.getUser(any())).thenReturn(new User());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void updateQuestionnaire(WriteCase writeCase) throws Exception {
            mockMvc.perform(put("/api/persistence/questionnaire/{id}", writeCase.questionnaireId())
                            .contentType(MediaType.APPLICATION_JSON).content("{}")
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isNoContent()));
            verify(questionnaireService, writeCase.expectedServiceCalls())
                    .updateQuestionnaire(eq(writeCase.questionnaireId()), any(JsonNode.class));
        }

        /** @return a Pogues questionnaire in JSON, with the given serie (none if null) */
        private static String questionnaireJson(String id, String serieId) throws Exception {
            Questionnaire questionnaire = new Questionnaire();
            questionnaire.setId(id);
            if (serieId != null) {
                Serie serie = new Serie();
                serie.setId(serieId);
                DataCollection dataCollection = new DataCollection();
                dataCollection.setSerie(serie);
                questionnaire.setDataCollection(dataCollection);
            }
            return PoguesSerializer.questionnaireJavaToString(questionnaire);
        }

        @Test
        @DisplayName("Update with a serie (in body) on which the user has no write rights: 403")
        void updateQuestionnaire_forbiddenBodySerie() throws Exception {
            mockMvc.perform(put("/api/persistence/questionnaire/{id}", SerieSecurityTestConfig.Q_S1001)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(questionnaireJson(SerieSecurityTestConfig.Q_S1001, "s2002"))
                            .with(SerieSecurityTestConfig.designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Forbidden serie"))
                    .andExpect(jsonPath("$.detail").value(containsString("s2002")));
            verify(questionnaireService, never()).updateQuestionnaire(any(), any(JsonNode.class));
        }

        @Test
        @DisplayName("Update of a questionnaire without serie, with a serie (in body) of the user: allowed")
        void updateQuestionnaire_allowedBodySerie() throws Exception {
            mockMvc.perform(put("/api/persistence/questionnaire/{id}", SerieSecurityTestConfig.Q_WITHOUT_SERIE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(questionnaireJson(SerieSecurityTestConfig.Q_WITHOUT_SERIE, "s1001"))
                            .with(SerieSecurityTestConfig.designer("s1001")).with(csrf()))
                    .andExpect(status().isNoContent());
            verify(questionnaireService).updateQuestionnaire(eq(SerieSecurityTestConfig.Q_WITHOUT_SERIE), any(JsonNode.class));
        }

        @Test
        @DisplayName("Create with a serie on which the user has no write rights: 403")
        void createQuestionnaire_forbiddenSerie() throws Exception {
            mockMvc.perform(post("/api/persistence/questionnaires")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(questionnaireJson("newquestionnaire", "s2002"))
                            .with(SerieSecurityTestConfig.designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.title").value("Forbidden serie"))
                    .andExpect(jsonPath("$.detail").value(containsString("s2002")));
            verify(questionnaireService, never()).createQuestionnaireWithUserStamp(any());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("createCases")
        void createQuestionnaire(String description, RequestPostProcessor user, String serieId, boolean allowed) throws Exception {
            mockMvc.perform(post("/api/persistence/questionnaires")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(questionnaireJson("newquestionnaire", serieId))
                            .with(user).with(csrf()))
                    .andExpect(allowed ? status().isCreated() : status().isForbidden());
            verify(questionnaireService, allowed ? Mockito.times(1) : never()).createQuestionnaireWithUserStamp(any());
        }

        static Stream<Arguments> createCases() {
            return Stream.of(
                    Arguments.of("designer with the role of the serie", SerieSecurityTestConfig.designer("s1001"), "s1001", true),
                    Arguments.of("designer without the role of the serie", SerieSecurityTestConfig.designer("s1001"), "s2002", false),
                    Arguments.of("designer, questionnaire without serie", SerieSecurityTestConfig.designer(), null, true),
                    Arguments.of("admin without serie role", SerieSecurityTestConfig.admin(), "s2002", true));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void deleteQuestionnaire(WriteCase writeCase) throws Exception {
            mockMvc.perform(delete("/api/persistence/questionnaire/{id}", writeCase.questionnaireId())
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isNoContent()));
            verify(questionnaireService, writeCase.expectedServiceCalls())
                    .deleteQuestionnaireByID(writeCase.questionnaireId());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void updateJsonLunatic(WriteCase writeCase) throws Exception {
            mockMvc.perform(put("/api/persistence/questionnaire/json-lunatic/{id}", writeCase.questionnaireId())
                            .contentType(MediaType.APPLICATION_JSON).content("{}")
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isNoContent()));
            verify(jsonLunaticService, writeCase.expectedServiceCalls())
                    .updateJsonLunatic(eq(writeCase.questionnaireId()), any());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void deleteJsonLunatic(WriteCase writeCase) throws Exception {
            mockMvc.perform(delete("/api/persistence/questionnaire/json-lunatic/{id}", writeCase.questionnaireId())
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isNoContent()));
            verify(jsonLunaticService, writeCase.expectedServiceCalls())
                    .deleteJsonLunaticByID(writeCase.questionnaireId());
        }

        /** WRITE permission must match what the write endpoints accept (same cases, for users with a profile). */
        @ParameterizedTest(name = "{0}")
        @MethodSource("permissionsCases")
        void getQuestionnairePermissions(WriteCase writeCase) throws Exception {
            mockMvc.perform(get("/api/questionnaires/{id}/permissions", writeCase.questionnaireId())
                            .with(writeCase.user()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.WRITE").value(writeCase.allowed()));
        }

        static Stream<WriteCase> permissionsCases() {
            return Stream.of(
                    new WriteCase("designer with the role of the serie", SerieSecurityTestConfig.designer("s1001"), SerieSecurityTestConfig.Q_S1001, true),
                    new WriteCase("designer without the role of the serie", SerieSecurityTestConfig.designer("s1001"), SerieSecurityTestConfig.Q_S2002, false),
                    new WriteCase("designer, questionnaire without serie", SerieSecurityTestConfig.designer(), SerieSecurityTestConfig.Q_WITHOUT_SERIE, true),
                    new WriteCase("webclient without the role of the serie", SerieSecurityTestConfig.webclient(), SerieSecurityTestConfig.Q_S1001, false),
                    new WriteCase("admin without serie role", SerieSecurityTestConfig.admin(), SerieSecurityTestConfig.Q_S2002, true));
        }

        @Test
        @DisplayName("Permissions without profile: 403")
        void getQuestionnairePermissions_withoutProfile() throws Exception {
            mockMvc.perform(get("/api/questionnaires/{id}/permissions", SerieSecurityTestConfig.Q_S1001)
                            .with(SerieSecurityTestConfig.withoutProfile("s1001")))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Permissions on an unknown questionnaire: 404")
        void getQuestionnairePermissions_notFound() throws Exception {
            doThrow(new QuestionnaireNotFoundException("not found"))
                    .when(questionnaireService).ensureExistsById("unknown");
            mockMvc.perform(get("/api/questionnaires/{id}/permissions", "unknown")
                            .with(SerieSecurityTestConfig.designer()))
                    .andExpect(status().isNotFound());
        }
    }
}
