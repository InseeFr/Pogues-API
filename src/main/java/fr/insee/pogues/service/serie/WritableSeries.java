package fr.insee.pogues.service.serie;

import java.util.Set;

/**
 * Series on which a user can write: either every serie, or only some of them.
 *
 * @param allSeries true if the user can write on every serie
 * @param serieIds  ids of the series the user can write on (ignored if {@code allSeries})
 */
public record WritableSeries(boolean allSeries, Set<String> serieIds) {

    public static final WritableSeries ALL = new WritableSeries(true, Set.of());

    public WritableSeries {
        serieIds = serieIds == null ? Set.of() : Set.copyOf(serieIds);
    }

    public static WritableSeries only(Set<String> serieIds) {
        return new WritableSeries(false, serieIds);
    }

    /**
     * @return true if the user can write on the serie; a blank serie (e.g. questionnaire without serie) is granted
     */
    public boolean contains(String serieId) {
        return allSeries || serieId == null || serieId.isBlank() || serieIds.contains(serieId);
    }
}
