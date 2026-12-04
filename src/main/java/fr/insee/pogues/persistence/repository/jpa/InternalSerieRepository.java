package fr.insee.pogues.persistence.repository.jpa;

import fr.insee.pogues.domain.entity.db.InternalSerieDB;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InternalSerieRepository extends JpaRepository<InternalSerieDB, String> {

    /**
     * Find all internal series that are not deprecated
     * @return List of non-deprecated InternalSerieDB
     */
    @Query("SELECT s FROM InternalSerieDB s WHERE s.deprecated = false")
    List<InternalSerieDB> findAllNonDeprecated();

    @Query("SELECT s FROM InternalSerieDB s WHERE (:deprecated IS NULL OR s.deprecated = :deprecated)")
    List<InternalSerieDB> findAllSeries(@Param("deprecated") @Nullable Boolean deprecated);

}