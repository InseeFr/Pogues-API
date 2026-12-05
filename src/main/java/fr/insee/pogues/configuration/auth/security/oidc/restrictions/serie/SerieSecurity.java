package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.JwtRolesReader;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnSerie;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import fr.insee.pogues.configuration.properties.SerieRightsProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Serie rule, for {@link Resource#SERIE}: write rights by serie, computed from the token roles {@code <prefix><serieId><suffix>}
 * (e.g. {@code PREFIX_s1001_SUFFIX}). Serie ids are compared case-sensitively.
 * <p>
 * Can be disabled ({@code feature.serie-rights.enabled}, disabled by default): every serie right is then granted,
 * so the writes on series, questionnaires, versions and releases only need the profile.
 */
@Component
public class SerieSecurity {

    /** Reads the raw roles of the token, with the same rules as for application roles. */
    private final JwtRolesReader jwtRolesReader;
    private final SerieRoleExtractor extractor;
    private final boolean enabled;

    public SerieSecurity(OidcProperties oidcProperties, RoleProperties roleProperties,
                         SerieRightsProperties serieRightsProperties) {
        this.enabled = serieRightsProperties.enabled();
        this.jwtRolesReader = new JwtRolesReader(oidcProperties);
        this.extractor = new SerieRoleExtractor(
                roleProperties.serie().prefixes(),
                roleProperties.serie().suffixes());
    }

    /**
     * <ul>
     *     <li>read a serie: granted (not subject to this rule);</li>
     *     <li>admin: granted;</li>
     *     <li>otherwise the user needs the role of the serie.</li>
     * </ul>
     */
    public boolean isGranted(OnSerie request) {
        return switch (request.action()) {
            case READ -> true;
            case WRITE, DELETE -> isWriteGranted(request);
        };
    }

    private boolean isWriteGranted(OnSerie request) {
        if (AuthorityPrivileges.hasAdminPrivileges(request.authentication())) {
            return true;
        }
        return hasSerieRights(request.authentication(), request.serieId());
    }

    /**
     * @return ids of the series for which the user has the serie role (admin rights are not taken into account)
     */
    public Set<String> getWritableSerieIds(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return Set.of();
        }
        return extractor.extractSerieIdsFromRoles(jwtRolesReader.getUserRoles(jwt));
    }

    /**
     * Serie rights, without any profile check:
     * <ul>
     *     <li>rights by serie disabled: granted;</li>
     *     <li>a blank serie (e.g. questionnaire without serie) is granted;</li>
     *     <li>otherwise the user needs the serie role.</li>
     * </ul>
     */
    public boolean hasSerieRights(Authentication authentication, String serieId) {
        if (!enabled || serieId == null || serieId.isBlank()) {
            return true;
        }
        return getWritableSerieIds(authentication).contains(serieId);
    }
}
