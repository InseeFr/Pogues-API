package fr.insee.pogues.persistence.repository.jpa;

import fr.insee.pogues.domain.entity.db.QuestionnaireEntity;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionnaireJpaRepository extends JpaRepository<QuestionnaireEntity, String> {

    /**
     * Closed projection on the generated columns: the json data is not loaded.
     * Getter names must match the field names of QuestionnaireEntity.
     */
    interface SearchResultProjection {
        String getId();
        String getLabel();
        String getLastUpdatedDate();
        String getOwner();
        String getSerieId();
        String getSerieUri();
        String getSerieLabel();
        String getSerieAltLabel();
    }

    /**
     * Search questionnaires by owner and/or serie id. A null parameter is not used as a filter.
     */
    @Query("""
            SELECT q.id AS id, q.label AS label, q.lastUpdatedDate AS lastUpdatedDate, q.owner AS owner,
                   q.serieId AS serieId, q.serieUri AS serieUri, q.serieLabel AS serieLabel, q.serieAltLabel AS serieAltLabel
            FROM QuestionnaireEntity q
            WHERE (:owner IS NULL OR q.owner = :owner)
              AND (:serieId IS NULL OR q.serieId = :serieId)
            """)
    List<SearchResultProjection> searchQuestionnaires(
            @Param("owner") @Nullable String owner,
            @Param("serieId") @Nullable String serieId
    );

    @Query("SELECT DISTINCT q.owner FROM QuestionnaireEntity q WHERE q.owner IS NOT NULL")
    List<String> findDistinctOwners();

    @Query("SELECT q.owner FROM QuestionnaireEntity q WHERE q.id = :id")
    Optional<String> findOwnerById(@Param("id") String id);

    /**
     * @return the serie id of the questionnaire; empty if the questionnaire does not exist or has no serie
     */
    @Query("SELECT q.serieId FROM QuestionnaireEntity q WHERE q.id = :id")
    Optional<String> findSerieIdById(@Param("id") String id);
}
