package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnSerie;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.service.serie.SerieRolesService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Serie rule, for {@link Resource#SERIE}: write rights by serie, computed from the token roles
 * (see {@link SerieRolesService}).
 * <p>
 * Can be disabled ({@code feature.serie-rights.enabled}, disabled by default): every serie right is then granted,
 * so the writes on series, questionnaires, versions and releases only need the profile.
 */
@Component
public class SerieSecurity {

    private final SerieRolesService serieRolesService;

    public SerieSecurity(SerieRolesService serieRolesService) {
        this.serieRolesService = serieRolesService;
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
     * Serie rights, without any profile check (see {@link SerieRolesService#hasSerieRights}).
     */
    public boolean hasSerieRights(Authentication authentication, String serieId) {
        return serieRolesService.hasSerieRights(authentication, serieId);
    }
}
