package fr.insee.pogues.controller;

import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.service.UserSeriesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "17. User Controller")
@AllArgsConstructor
public class UserController {

    private final UserSeriesService userSeriesService;

    @GetMapping("me/series")
    @Operation(
            operationId = "getMySeries",
            summary = "Get series of the current user",
            description = "Get the series on which the current user has write rights (every serie for an admin), depending on the roles of their token"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Success",
                    content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = SerieDto.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PreAuthorize("@access.check(authentication, 'USER', 'READ', null, null)")
    public ResponseEntity<List<SerieDto>> getMySeries(Authentication auth) {
        return ResponseEntity.status(HttpStatus.OK).body(userSeriesService.getUserSeries(auth));
    }
}
