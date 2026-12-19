package fr.insee.pogues.service.serie;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.JwtRolesReader;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Write rights by serie of a user, computed from the token roles {@code <prefix><serieId><suffix>}
 * (e.g. {@code PREFIX_s1001_SUFFIX}). Serie ids are compared case-sensitively.
 * <p>
 * The serie rights can be disabled ({@code feature.serie-rights.enabled}, disabled by default): every serie is then
 * writable. No profile is checked here: it is done by the security rules ({@code @PreAuthorize}).
 * <p>
 * Used by the serie security rule, and by the services which need the series of the user for many series at once
 * (the token is parsed only once).
 */
@Service
public class SerieRolesService {

    /** Reads the raw roles of the token, with the same rules as for application roles. */
    private final JwtRolesReader jwtRolesReader;
    private final SerieRoleExtractor extractor;
    private final boolean oidcEnabled;
    private final boolean serieRightsEnabled;

    public SerieRolesService(OidcProperties oidcProperties, RoleProperties roleProperties,
                             SerieRightsProperties serieRightsProperties) {
        this.oidcEnabled = oidcProperties.enabled();
        this.serieRightsEnabled = serieRightsProperties.enabled();
        this.jwtRolesReader = new JwtRolesReader(oidcProperties);
        this.extractor = new SerieRoleExtractor(
                roleProperties.serie().prefixes(),
                roleProperties.serie().suffixes());
    }

    /**
     * @return ids of the series for which the user has the serie role (admin rights are not taken into account)
     */
    public Set<String> getSerieIdsFromRoles(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return Set.of();
        }
        return extractor.extractSerieIdsFromRoles(jwtRolesReader.getUserRoles(jwt));
    }

    /**
     * Series on which the user can write:
     * <ul>
     *     <li>without authentication, rights by serie disabled, or admin: every serie;</li>
     *     <li>otherwise the series of the user roles.</li>
     * </ul>
     */
    public WritableSeries getWritableSeries(Authentication authentication) {
        if (!oidcEnabled || !serieRightsEnabled || AuthorityPrivileges.hasAdminPrivileges(authentication)) {
            return WritableSeries.ALL;
        }
        return WritableSeries.only(getSerieIdsFromRoles(authentication));
    }

    /**
     * Serie rights, without any profile check (so without the admin bypass):
     * <ul>
     *     <li>rights by serie disabled: granted;</li>
     *     <li>a blank serie (e.g. questionnaire without serie) is granted;</li>
     *     <li>otherwise the user needs the serie role.</li>
     * </ul>
     */
    public boolean hasSerieRights(Authentication authentication, String serieId) {
        if (!serieRightsEnabled || serieId == null || serieId.isBlank()) {
            return true;
        }
        return getSerieIdsFromRoles(authentication).contains(serieId);
    }
}
