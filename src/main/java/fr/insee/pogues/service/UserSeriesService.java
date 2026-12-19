package fr.insee.pogues.service;

import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.service.metadata.MetadataService;
import fr.insee.pogues.service.serie.SerieRolesService;
import fr.insee.pogues.service.serie.WritableSeries;
import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Series of the current user.
 */
@Service
@AllArgsConstructor
public class UserSeriesService {

    private final MetadataService metadataService;
    private final SerieRolesService serieRolesService;

    /**
     * Series (non deprecated, as {@code GET /api/metadata/series}) on which the user has write rights:
     * same rule as writing on a serie (admins are granted on every serie, no auth, serie rights disabled...).
     * The token of the user is read only once.
     *
     * @return series of the user, empty list if the user has rights on no serie
     */
    public List<SerieDto> getUserSeries(Authentication authentication) {
        WritableSeries writableSeries = serieRolesService.getWritableSeries(authentication);
        return metadataService.getAllSeries(false).stream()
                .filter(serie -> serie.id() != null && !serie.id().isBlank())
                .filter(serie -> writableSeries.contains(serie.id()))
                .toList();
    }
}
