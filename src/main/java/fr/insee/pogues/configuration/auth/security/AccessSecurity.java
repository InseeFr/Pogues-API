package fr.insee.pogues.configuration.auth.security;

import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import org.springframework.security.core.Authentication;

/**
 * Single entry point of the endpoint authorizations: every {@code @PreAuthorize} calls {@code check}, giving
 * everything the endpoint knows (required profile, action, targeted resource).
 * <p>
 * One implementation is instantiated, depending on {@code feature.oidc.enabled}:
 * <ul>
 *     <li>{@link fr.insee.pogues.configuration.auth.security.oidc.OidcAccessSecurity}: user role rules;</li>
 *     <li>{@link fr.insee.pogues.configuration.auth.security.noauth.NoAuthAccessSecurity}: everyone is granted.</li>
 * </ul>
 * Both implementations are registered under the same bean name ({@value #BEAN_NAME}), used by the
 * {@code @PreAuthorize} expressions: only one exists at runtime.
 * <p>
 * Usage examples:
 * <pre>
 * &#64;PreAuthorize("@access.check(authentication, 'ADMIN', 'WRITE', null, null)")
 * &#64;PreAuthorize("@access.check(authentication, 'USER', 'READ', 'QUESTIONNAIRE', #questionnaireId)")
 * &#64;PreAuthorize("@access.check(authentication, 'USER', 'WRITE', 'VERSION', #versionId)")
 * &#64;PreAuthorize("@access.check(authentication, 'USER', 'DELETE', 'QUESTIONNAIRE', #questionnaireId)")
 * </pre>
 */
public interface AccessSecurity {

    /** Bean name used in the {@code @PreAuthorize} expressions ({@code @access.check(...)}). */
    String BEAN_NAME = "access";

    /**
     * @param action name of the action (e.g. {@code 'READ'}, {@code 'PUBLISH'}), among the actions of the resource
     *               (see {@link AccessRequest.Action}): each resource has its own action enum, so the name is
     *               only parsed once the resource is known
     * @return true if the access is granted
     */
    boolean check(Authentication authentication, RequiredProfile requiredProfile, String action,
                  Resource resource, Object resourceId);
}
