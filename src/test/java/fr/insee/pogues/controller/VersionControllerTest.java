package fr.insee.pogues.controller;

import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig.WriteCase;
import fr.insee.pogues.configuration.log.LogInterceptor;
import fr.insee.pogues.persistence.service.VersionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnableMethodSecurity
@Import(SerieSecurityTestConfig.class)
@WebMvcTest(VersionController.class)
class VersionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VersionService versionService;

    @MockitoBean
    private LogInterceptor logInterceptor;

    @BeforeEach
    void resetMocks() {
        Mockito.reset(versionService, logInterceptor);
        Mockito.when(logInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    @Nested
    @DisplayName("Write rights by serie")
    class SerieWriteRights {

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void restoreVersionByVersionId(WriteCase writeCase) throws Exception {
            mockMvc.perform(post("/api/persistence/questionnaire/restore/{versionId}", writeCase.versionId())
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isOk()));
            verify(versionService, writeCase.expectedServiceCalls())
                    .restoreVersion(writeCase.versionId());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource(SerieSecurityTestConfig.WRITE_CASES)
        void deleteVersionsByQuestionnaireId(WriteCase writeCase) throws Exception {
            mockMvc.perform(delete("/api/persistence/questionnaire/{id}/versions", writeCase.questionnaireId())
                            .with(writeCase.user()).with(csrf()))
                    .andExpect(writeCase.expectedStatus(status().isOk()));
            verify(versionService, writeCase.expectedServiceCalls())
                    .deleteVersionsByQuestionnaireId(writeCase.questionnaireId());
        }
    }
}
