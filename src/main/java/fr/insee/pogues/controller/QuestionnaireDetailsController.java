package fr.insee.pogues.controller;


import fr.insee.pogues.configuration.properties.ApplicationProperties;
import fr.insee.pogues.model.dto.details.QuestionnaireDetailsDto;
import fr.insee.pogues.service.QuestionnaireDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/persistence")
@Tag(name = "05. Questionnaire details Controller")
@Slf4j
@AllArgsConstructor
public class QuestionnaireDetailsController {

    private final QuestionnaireDetailsService questionnaireDetailsService;
    private final ApplicationProperties applicationProperties;


    @GetMapping("/questionnaire/{poguesId}/details")
    @Operation(operationId = "getQuestionnaireDetails", summary = "Get details of Questionnaire", description = "This will give all details of Questionnaire", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = QuestionnaireDetailsDto.class))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', 'QUESTIONNAIRE', #poguesId)")
    public ResponseEntity<QuestionnaireDetailsDto> getQuestionnaireDetails(
            @PathVariable(value = "poguesId") String poguesId) throws Exception {
        QuestionnaireDetailsDto questionnaireDetails = questionnaireDetailsService.getQuestionnaireDetailsById(poguesId);
        return ResponseEntity.status(HttpStatus.OK).body(questionnaireDetails);
    }


    @GetMapping("/questionnaire/{poguesId}/version/{versionId}/details")
    @Operation(operationId = "getQuestionnaireVersionDetails", summary = "Get details from a questionnaire's backup", description = "This will give all details of questionnaire's backup", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = QuestionnaireDetailsDto.class))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', 'VERSION', #versionId)")
    public ResponseEntity<QuestionnaireDetailsDto> getQuestionnaireVersionDetails(
            @PathVariable(value = "poguesId") String ignoredQuestionnaireId,
            @PathVariable(value = "versionId") UUID versionId) throws Exception {
        QuestionnaireDetailsDto questionnaireDetails = questionnaireDetailsService.getQuestionnaireDetailsByVersionId(versionId);
        return ResponseEntity.status(HttpStatus.OK).body(questionnaireDetails);
    }

    @PostMapping("/questionnaires/details")
    @Operation(operationId = "createQuestionnaireFromDetails", summary = "Create a questionnaire from its details",
            description = "Creates a new empty `Questionnaire` from its details only.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Created",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = QuestionnaireDetailsDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid"),
            @ApiResponse(responseCode = "403", description = "Permission denied"),
            @ApiResponse(responseCode = "409", description = "Entity already exists"),
    })
    @PreAuthorize("@access.check(authentication, 'USER', 'WRITE', null, null)")
    public ResponseEntity<QuestionnaireDetailsDto> createQuestionnaireFromDetails(
            @Valid @RequestBody QuestionnaireDetailsDto questionnaireDetailsDto,
            Authentication authentication) throws Exception {
        QuestionnaireDetailsDto createdQuestionnaire = questionnaireDetailsService.createQuestionnaireFromDetails(questionnaireDetailsDto, authentication);
        String questionnaireUri = String.format("%s://%s/api/persistence/questionnaire/%s",
                applicationProperties.scheme(),
                applicationProperties.host(),
                createdQuestionnaire.id());
        log.info("New questionnaire created from details, uri: {}", questionnaireUri);
        return ResponseEntity.status(HttpStatus.CREATED).header("Location", questionnaireUri).body(createdQuestionnaire);
    }

    @PutMapping("/questionnaire/{poguesId}/details")
    @Operation(operationId = "updateQuestionnaireDetails", summary = "Update details of a questionnaire", description = "This will update all details of questionnaire")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Updated"),
            @ApiResponse(responseCode = "400", description = "Invalid"),
            @ApiResponse(responseCode = "403", description = "Permission denied"),
    })
    @PreAuthorize("@access.check(authentication, 'USER', 'WRITE', 'QUESTIONNAIRE', #poguesId)")
    public void updateQuestionnaireDetails(
            @PathVariable(value = "poguesId") String poguesId,
            @Valid @RequestBody QuestionnaireDetailsDto questionnaireDetailsDto,
            Authentication authentication) throws Exception {
        questionnaireDetailsService.updateQuestionnaireDetailsById(poguesId, questionnaireDetailsDto, authentication);
    }

}
