package fr.insee.pogues.configuration.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Privileges given by the user profiles (application roles).
 * <p>
 * Used by {@link fr.insee.pogues.configuration.auth.security.AccessSecurity}, the single entry point of the
 * {@code @PreAuthorize} checks.
 */
public class AuthorityPrivileges {
    private AuthorityPrivileges() {
        throw new IllegalArgumentException("Constant class");
    }

    /** Profiles giving access to the application. */
    public static final Set<AuthorityRoleEnum> USER_PROFILES = Set.of(
            AuthorityRoleEnum.DESIGNER,
            AuthorityRoleEnum.DESIGNER_ALTERNATIVE,
            AuthorityRoleEnum.ADMIN,
            AuthorityRoleEnum.WEBCLIENT);

    /** Profiles giving admin access. */
    public static final Set<AuthorityRoleEnum> ADMIN_PROFILES = Set.of(AuthorityRoleEnum.ADMIN);

    /** @return true if the user has one of the {@link #USER_PROFILES} */
    public static boolean hasUserPrivileges(Authentication authentication) {
        return hasAnyProfile(authentication, USER_PROFILES);
    }

    /** @return true if the user has one of the {@link #ADMIN_PROFILES} */
    public static boolean hasAdminPrivileges(Authentication authentication) {
        return hasAnyProfile(authentication, ADMIN_PROFILES);
    }

    private static boolean hasAnyProfile(Authentication authentication, Set<AuthorityRoleEnum> profiles) {
        if (authentication == null) {
            return false;
        }
        Set<String> securityRoles = profiles.stream()
                .map(AuthorityRoleEnum::securityRole)
                .collect(Collectors.toUnmodifiableSet());
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(securityRoles::contains);
    }
}
