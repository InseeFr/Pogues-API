package fr.insee.pogues.service.metadata;

import fr.insee.pogues.client.metadata.DDIASClient;
import fr.insee.pogues.client.metadata.MagmaFusionClient;
import fr.insee.pogues.client.metadata.exceptions.MetadataRepositoryException;
import fr.insee.pogues.client.metadata.exceptions.SerieNotFoundException;
import fr.insee.pogues.client.metadata.model.ddias.Unit;
import fr.insee.pogues.configuration.cache.CacheName;
import fr.insee.pogues.domain.entity.db.DDIAgencyDB;
import fr.insee.pogues.domain.entity.db.InternalSerieDB;
import fr.insee.pogues.exception.metadata.*;
import fr.insee.pogues.mapper.SerieMapper;
import fr.insee.pogues.model.dto.metadata.AgencyDto;
import fr.insee.pogues.model.dto.metadata.SerieDto;
import fr.insee.pogues.persistence.repository.jpa.DDIAgencyRepository;
import fr.insee.pogues.persistence.repository.jpa.InternalSerieRepository;
import jakarta.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class MetadataServiceImpl implements MetadataService {

    public MetadataServiceImpl(DDIASClient ddiasClient,
                              MagmaFusionClient magmaFusionClient,
                              DDIAgencyRepository ddiAgencyRepository,
                              InternalSerieRepository internalSerieRepository,
                              SerieMapper serieMapper,
                              @Value("${application.series.internal.prefix}") String internalSeriePrefix) {
        this.ddiasClient = ddiasClient;
        this.magmaFusionClient = magmaFusionClient;
        this.ddiAgencyRepository = ddiAgencyRepository;
        this.internalSerieRepository = internalSerieRepository;
        this.serieMapper = serieMapper;
        this.internalSeriePrefix = internalSeriePrefix;
    }

    /**
     * DDIAS (DDI Access Service) Client is used of units & codeLists (suggester)
     */
    private final DDIASClient ddiasClient;
    private final MagmaFusionClient magmaFusionClient;
    private final DDIAgencyRepository ddiAgencyRepository;
    private final InternalSerieRepository internalSerieRepository;
    private final SerieMapper serieMapper;

    private static final String DEFAULT_INTERNAL_SERIE_PREFIX_ID = "pogues_";

    private final String internalSeriePrefix;

    @Override
    @Cacheable(CacheName.UNITS)
    public List<Unit> getUnits() {
        try {
            return ddiasClient.getUnits();
        } catch (MetadataRepositoryException e) {
            log.error("Error retrieving units from Metadata repository (DDI-AS)", e);
            log.warn("Returning empty list");
            return List.of();
        }

    }

    @Override
    @Cacheable(CacheName.SERIES)
    public List<SerieDto> getAllSeries(@Nullable Boolean deprecated) {
        // if deprecated, we don't recover series from RMeS
        List<SerieDto> seriesResult = Boolean.TRUE.equals(deprecated)
                ? new ArrayList<>()
                : new ArrayList<>(magmaFusionClient.getSeries().stream().map(serieMapper::toDto).toList());

        internalSerieRepository.findAllSeries(deprecated).stream()
                .map(serieMapper::toDto)
                .forEach(seriesResult::add);

        return seriesResult;
    }


    @Override
    @CacheEvict(value = CacheName.SERIES, allEntries = true)
    public void markInternalSerieAsDeprecated(String internalSerieId) {
        InternalSerieDB internalSerie = internalSerieRepository
                .findById(internalSerieId)
                .orElseThrow(() -> new SerieNotFoundException(String.format("Serie (id:%s) not found", internalSerieId)));
        internalSerie.setDeprecated(true);
        internalSerieRepository.save(internalSerie);
    }

    @Override
    @Cacheable(CacheName.SERIE)
    public SerieDto getSerieDetailsById(String serieId) {

        if(serieId != null && startsWithInternalPrefix(serieId)) {
            InternalSerieDB internalSerie = internalSerieRepository
                    .findById(serieId)
                    .orElseThrow(() -> new SerieNotFoundException(String.format("Serie (id:%s) not found", serieId)));

            return serieMapper.toDto(internalSerie);
        }
        return serieMapper.toDto(magmaFusionClient.getSerieById(serieId));
    }

    @Override
    public List<AgencyDto> getAgencies(String countryFilter) {
        // see https://registry.ddialliance.org/Agency

        List<DDIAgencyDB> ddiAgencies = countryFilter == null
                ? ddiAgencyRepository.findAll()
                : ddiAgencyRepository.findByNameStartingWith(countryFilter);

        return ddiAgencies.stream()
                .map(ddiAgencyDB -> new AgencyDto(ddiAgencyDB.getName(), ddiAgencyDB.getLabel()))
                .toList();
    }

    @Override
    public AgencyDto createAgency(AgencyDto agency) {
        String agencyName = agency.id();
        if(ddiAgencyRepository.existsByName(agencyName)){
            throw new DDIAgencyAlreadyExists("DDI agency with id: "+agencyName+" already exists");
        }
        DDIAgencyDB agencyDB = new DDIAgencyDB();
        agencyDB.setName(agencyName);
        agencyDB.setLabel(agency.label());
        DDIAgencyDB ddiAgencyCreated = ddiAgencyRepository.save(agencyDB);
        return new AgencyDto(ddiAgencyCreated.getName(), ddiAgencyCreated.getLabel());
    }

    @Override
    @Transactional
    public Boolean deleteAgencyById(String id) {
        if(!ddiAgencyRepository.existsByName(id)){
            throw new DDIAgencyNotFound("DDI agency with id: "+id+" doesn't exist");
        }
        return ddiAgencyRepository.deleteByName(id) > 0;
    }

    @Override
    public Boolean existAgencyMatchingById(String id) {
        return ddiAgencyRepository.existsMatchingDomain(id);
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheName.SERIES, allEntries = true)
    public SerieDto createInternalSerie(SerieDto serie) {
        validateInternalSerieId(serie.id());
        validateAltLabelShorterThanLabel(serie);

        if (internalSerieRepository.existsById(serie.id())) {
            throw new InternalSerieAlreadyExists("Internal serie with id: " + serie.id() + " already exists");
        }

        InternalSerieDB serieDB = new InternalSerieDB();
        serieDB.setId(serie.id());
        serieDB.setUri(serie.uri());
        serieDB.setLabel(serie.label());
        serieDB.setAltLabel(serie.altLabel());
        serieDB.setDeprecated(false);

        InternalSerieDB created = internalSerieRepository.save(serieDB);
        return serieMapper.toDto(created);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheName.SERIE, key = "#id"),
            @CacheEvict(value = CacheName.SERIES, allEntries = true)
    })
    public Boolean deleteInternalSerieById(String id) {
        if(!internalSerieRepository.existsById(id)){
            throw new InternalSerieNotFound("Internal serie with id: "+id+" doesn't exist");
        }
        internalSerieRepository.deleteById(id);
        return true;
    }

    private void validateInternalSerieId(String serieId) {
        if(serieId == null) {
            throw new InternalSerieInvalid("Internal serie id cannot be null");
        }

        // check if id starts with a valid prefix
        boolean hasValidPrefix = startsWithInternalPrefix(serieId);

        if(!hasValidPrefix) {
            throw new InternalSerieInvalid(
                    "Internal serie id must start with '" + internalSeriePrefix +
                    "' or '" + DEFAULT_INTERNAL_SERIE_PREFIX_ID + "' (deprecated), id: " + serieId);
        }

        String prefix = serieId.startsWith(internalSeriePrefix) ?
                internalSeriePrefix : DEFAULT_INTERNAL_SERIE_PREFIX_ID;
        String idWithoutPrefix = serieId.substring(prefix.length());

        // check the part after prefix only contains letter, digits , '-' or '_'
        if(!idWithoutPrefix.matches("^[a-zA-Z0-9-_]+$")) {
            throw new InternalSerieInvalid(
                    "Internal serie id must contain only letters, digits,'-' or '_' after the prefix, id: " + serieId);
        }
    }

    private void validateAltLabelShorterThanLabel(SerieDto serie) {
        String label = serie.label();
        String altLabel = serie.altLabel();
        if(altLabel == null || altLabel.isEmpty()){
            throw new InternalSerieInvalid(
                    "Internal serie altLabel must be defined, id: "+serie.id());
        }
        if(label != null && altLabel.length() > label.length()){
            throw new InternalSerieInvalid(
                    "Internal serie altLabel must be shorter than label, id: "+serie.id());
        }
    }

    private boolean startsWithInternalPrefix(String serieId){
        return serieId.startsWith(internalSeriePrefix) ||
                serieId.startsWith(DEFAULT_INTERNAL_SERIE_PREFIX_ID);
    }
}
