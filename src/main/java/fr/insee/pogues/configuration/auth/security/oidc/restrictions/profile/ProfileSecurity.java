package fr.insee.pogues.configuration.auth.security.oidc.restrictions.profile;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Profile rule: the user must have the profile required by the endpoint
 * (application roles {@code ROLE_xxx}, see {@link AuthorityPrivileges}).
 */
@Component
public class ProfileSecurity {

    public boolean isGranted(AccessRequest request) {
        return hasProfile(request.authentication(), request.requiredProfile());
    }

    /** @return true if the user has one of the profiles of the required level */
    public boolean hasProfile(Authentication authentication, RequiredProfile requiredProfile) {
        return switch (requiredProfile) {
            case USER -> AuthorityPrivileges.hasUserPrivileges(authentication);
            case ADMIN -> AuthorityPrivileges.hasAdminPrivileges(authentication);
        };
    }
}
