package fr.insee.pogues.controller;

import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurityTestConfig;
import fr.insee.pogues.configuration.log.LogInterceptor;
import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.service.UserSeriesService;
import fr.insee.pogues.service.metadata.MetadataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnableMethodSecurity
@Import({SerieSecurityTestConfig.class, UserSeriesService.class})
@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MetadataService metadataService;

    @MockitoBean
    private LogInterceptor logInterceptor;

    @BeforeEach
    void setUp() {
        Mockito.reset(metadataService, logInterceptor);
        when(logInterceptor.preHandle(Mockito.any(), Mockito.any(), Mockito.any())).thenReturn(true);
        when(metadataService.getAllSeries(false)).thenReturn(List.of(
                SerieDto.builder().id("s1001").label("Serie 1001").build(),
                SerieDto.builder().id("s2002").label("Serie 2002").build(),
                SerieDto.builder().id("s3003").label("Serie 3003").build(),
                SerieDto.builder().label("Serie without id").build()));
    }

    @Test
    @DisplayName("Designer: only the series of their roles")
    void designer_withSerieRoles() throws Exception {
        mockMvc.perform(get("/api/users/me/series").with(SerieSecurityTestConfig.designer("s1001", "s3003", "unknown")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder("s1001", "s3003")))
                .andExpect(jsonPath("$[0].label").value("Serie 1001"));
    }

    @Test
    @DisplayName("Webclient: only the series of their roles")
    void webclient_withSerieRoles() throws Exception {
        mockMvc.perform(get("/api/users/me/series").with(SerieSecurityTestConfig.webclient("s2002")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("s2002"));
    }

    @Test
    @DisplayName("Designer without serie role: empty list")
    void designer_withoutSerieRole() throws Exception {
        mockMvc.perform(get("/api/users/me/series").with(SerieSecurityTestConfig.designer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Admin: every serie with an id, even without serie role")
    void admin() throws Exception {
        mockMvc.perform(get("/api/users/me/series").with(SerieSecurityTestConfig.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder("s1001", "s2002", "s3003")));
    }

    @Test
    @DisplayName("Without profile: 403")
    void withoutProfile() throws Exception {
        mockMvc.perform(get("/api/users/me/series").with(SerieSecurityTestConfig.withoutProfile("s1001")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Not authenticated: 401")
    void notAuthenticated() throws Exception {
        mockMvc.perform(get("/api/users/me/series"))
                .andExpect(status().isUnauthorized());
    }
}
