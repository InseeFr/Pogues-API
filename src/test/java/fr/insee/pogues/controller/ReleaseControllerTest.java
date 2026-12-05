package fr.insee.pogues.controller;

import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.WriteCase;
import fr.insee.pogues.configuration.auth.user.User;
import fr.insee.pogues.configuration.auth.user.UserProvider;
import fr.insee.pogues.configuration.log.LogInterceptor;
import fr.insee.pogues.model.dto.release.ReleaseRequestDto;
import fr.insee.pogues.service.release.ReleasePublicationService;
import fr.insee.pogues.service.release.ReleaseRecoveryService;
import fr.insee.pogues.service.release.ReleaseWorkflowAsyncService;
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
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.Q_S1001;
import static fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.Q_S2002;
import static fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.designer;
import static fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.releaseRequestOf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnableMethodSecurity
@Import(SerieSecurityTestConfig.class)
@WebMvcTest(ReleaseController.class)
class ReleaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReleasePublicationService releasePublicationService;

    @MockitoBean
    private ReleaseRecoveryService releaseRecoveryService;

    @MockitoBean
    private ReleaseWorkflowAsyncService workflowAsyncService;

    @MockitoBean
    private UserProvider userProvider;

    @MockitoBean
    private LogInterceptor logInterceptor;

    @BeforeEach
    void resetMocks() {
        Mockito.reset(releasePublicationService, releaseRecoveryService, workflowAsyncService, userProvider, logInterceptor);
        Mockito.when(logInterceptor.preHandle(any(), any(), any())).thenReturn(true);
        Mockito.when(userProvider.getUser(any())).thenReturn(new User());
    }

    @Nested
    @DisplayName("Write rights by serie")
    class SerieWriteRights {

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void createRelease(WriteCase writeCase) throws Exception {
            Mockito.when(releasePublicationService.initReleaseRequest(any(), any())).thenReturn(new ReleaseRequestDto(
                    1L, null, null, null, null, null, writeCase.questionnaireId(), null, null, null, null));

            mockMvc.perform(post("/api/questionnaire/{id}/releases", writeCase.questionnaireId())
                            .contentType(MediaType.APPLICATION_JSON).content(releaseBody(writeCase.questionnaireId()))
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isCreated()));
            verify(releasePublicationService, writeCase.expectedServiceCalls())
                    .initReleaseRequest(any(), any());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void deleteFailedReleaseRequests(WriteCase writeCase) throws Exception {
            mockMvc.perform(delete("/api/questionnaire/{id}/release-requests/{releaseRequestId}",
                            writeCase.questionnaireId(), writeCase.releaseRequestId())
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isOk()));
            verify(releasePublicationService, writeCase.expectedServiceCalls())
                    .deleteFailedReleaseRequestsById(writeCase.releaseRequestId());
        }

        @Test
        void createReleaseChecksTheQuestionnaireOfTheBody() throws Exception {
            // rights on the questionnaire of the path, not on the one of the body (which is published)
            mockMvc.perform(post("/api/questionnaire/{id}/releases", Q_S1001)
                            .contentType(MediaType.APPLICATION_JSON).content(releaseBody(Q_S2002))
                            .with(designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(releasePublicationService);
        }

        @Test
        void deleteChecksTheQuestionnaireOfTheReleaseRequest() throws Exception {
            // rights on the questionnaire of the path, not on the one of the release request (which is deleted)
            mockMvc.perform(delete("/api/questionnaire/{id}/release-requests/{releaseRequestId}",
                            Q_S1001, releaseRequestOf(Q_S2002))
                            .with(designer("s1001")).with(csrf()))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(releasePublicationService);
        }
    }

    private static String releaseBody(String poguesId) {
        return "{\"poguesId\": \"" + poguesId + "\"}";
    }
}
