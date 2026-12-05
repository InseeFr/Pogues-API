package fr.insee.pogues.controller;


import fr.insee.pogues.client.metadata.model.ddias.Unit;
import fr.insee.pogues.model.dto.metadata.AgencyDto;
import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.service.metadata.MetadataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "12. Metadata repository")
@Slf4j
public class MetadataController {

    @Autowired
    MetadataService metadataService;

    @GetMapping("metadata/units")
    @Operation(operationId = "getUnits", summary = "Get units measure", description = "This will give a list of objects containing the uri and the label for all units", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Unit.class)))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', null, null)")
    public ResponseEntity<List<Unit>> getUnits() throws Exception {
        List<Unit> units = metadataService.getUnits();
        return ResponseEntity.status(HttpStatus.OK).body(units);
    }

    @GetMapping("metadata/series")
    @Operation(operationId = "getSeries", summary = "Get all series", description = "This will give a list of series via magma fusion and from pogues DB", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = SerieDto.class)))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', null, null)")
    public ResponseEntity<List<SerieDto>> getSeries(
            @Parameter(description = "Only deprecated internal series", schema = @Schema(defaultValue = "false"))
            @RequestParam(name = "deprecated", defaultValue = "false") boolean deprecated) throws Exception {
        List<SerieDto> series = metadataService.getAllSeries(deprecated);
        return ResponseEntity.status(HttpStatus.OK).body(series);
    }


    @GetMapping("metadata/series/{id}")
    @Operation(operationId = "getSerieById", summary = "Get details of serie by id", description = "This will give a list of series via magma fusion", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = SerieDto.class))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', 'SERIE', #id)")
    public ResponseEntity<SerieDto> getSerieById(
            @PathVariable(value = "id") String id) {
        SerieDto serie = metadataService.getSerieDetailsById(id);
        return ResponseEntity.status(HttpStatus.OK).body(serie);
    }

    @GetMapping("agencies")
    @Operation(operationId = "getAgencies", summary = "Get DDI Agencies", description = "This will give a list Agency of DDI Alliance https://registry.ddialliance.org/Agency", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AgencyDto.class)))) })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', null, null)")
    public ResponseEntity<List<AgencyDto>> getAgencies(
            @Parameter(name = "country", in = ParameterIn.QUERY)
            @RequestParam(value = "country", required = false) String countryFilter
    ) {
        List<AgencyDto> agencies = metadataService.getAgencies(countryFilter);
        return ResponseEntity.status(HttpStatus.OK).body(agencies);
    }

    @PostMapping("agencies")
    @Operation(operationId = "postAgencies", summary = "Add DDI Agency", description = "This will add Agency of DDI Alliance to pogues DB", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AgencyDto.class)))) })
    @PreAuthorize("@access.check(authentication, 'ADMIN', 'WRITE', null, null)")
    public ResponseEntity<AgencyDto> postAgencies(@RequestBody AgencyDto agencyDto) {
        AgencyDto createdAgency = metadataService.createAgency(agencyDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdAgency);
    }

    @DeleteMapping("agencies/{id}")
    @Operation(operationId = "deleteAgencies", summary = "Delete DDI Agency", description = "This will delete Agency of DDI Alliance from pogues DB, according to it's id", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AgencyDto.class)))) })
    @PreAuthorize("@access.check(authentication, 'ADMIN', 'DELETE', null, null)")
    public void deleteAgencies(@PathVariable(value = "id") String id) {
        metadataService.deleteAgencyById(id);
    }

    @PostMapping("metadata/series")
    @Operation(operationId = "postInternalSerie", summary = "Add internal serie", description = "This will add an internal serie to pogues DB", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = SerieDto.class))) })
    @PreAuthorize("@access.check(authentication, 'ADMIN', 'WRITE', null, null)")
    public ResponseEntity<SerieDto> postInternalSerie(@RequestBody SerieDto serieDto) {
        SerieDto createdSerie = metadataService.createInternalSerie(serieDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdSerie);
    }

    @DeleteMapping("metadata/series/{id}")
    @Operation(operationId = "deleteInternalSerie", summary = "Delete internal serie", description = "This will delete an internal serie from pogues DB, according to it's id", responses = {
            @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = Boolean.class))) })
    @PreAuthorize("@access.check(authentication, 'ADMIN', 'DELETE', null, null)")
    public void deleteInternalSerie(@PathVariable(value = "id") String id) {
        metadataService.deleteInternalSerieById(id);
    }

    /**
     * PATCH /api/metadata/series/{id}/deprecated : Mark a internal serie as deprecated
     *
     * @param serieId the id of the internal serie to deprecate
     * @return 200 OK with confirmation message, or 404/409 error
     */
    @PatchMapping("metadata/series/{id}/deprecated")
    @Operation(
            operationId = "markInternalSerieAsDeprecated",
            summary = "Mark a InternalSerie as deprecated",
            description = "Sets the `isDeprecated` flag to true. A InternalSerie already deprecated cannot be reactivated.",
            responses = {
                    @ApiResponse(content = @Content(mediaType = "application/json", schema = @Schema(implementation = Boolean.class)))
            }
    )
    @PreAuthorize("@access.check(authentication, 'ADMIN', 'WRITE', null, null)")
    public void markInternalSerieAsDeprecated(
            @Parameter(name = "id", description = "ID of the internal serie to deprecate", required = true, in = ParameterIn.PATH)
            @PathVariable(value = "id") String serieId) {
        metadataService.markInternalSerieAsDeprecated(serieId);
    }
}
