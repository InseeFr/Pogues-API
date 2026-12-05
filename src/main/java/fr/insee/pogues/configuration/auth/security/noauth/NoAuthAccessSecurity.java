package fr.insee.pogues.configuration.auth.security.noauth;

import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Without authentication, everyone is accepted.
 */
@Component(AccessSecurity.BEAN_NAME)
@ConditionalOnProperty(name = "feature.oidc.enabled", havingValue = "false")
public class NoAuthAccessSecurity implements AccessSecurity {

    @Override
    public boolean check(Authentication authentication, RequiredProfile requiredProfile, String action,
                         Resource resource, Object resourceId) {
        return true;
    }
}
