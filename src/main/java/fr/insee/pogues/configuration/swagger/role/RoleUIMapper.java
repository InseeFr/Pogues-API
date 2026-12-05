package fr.insee.pogues.configuration.swagger.role;

import fr.insee.pogues.configuration.auth.AuthorityPrivileges;
import fr.insee.pogues.configuration.auth.AuthorityRoleEnum;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Action;
import fr.insee.pogues.configuration.auth.security.AccessRequest.DefaultAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.QuestionnaireAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import lombok.Getter;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Profiles displayed in Swagger, found from the {@code @PreAuthorize} expression of each endpoint
 * (see {@link fr.insee.pogues.configuration.auth.security.AccessSecurity}).
 */
@Getter
public enum RoleUIMapper {
    ADMIN(expression -> requires(expression, RequiredProfile.ADMIN),
            AuthorityPrivileges.ADMIN_PROFILES),
    USER(expression -> requires(expression, RequiredProfile.USER) && !isSerieWrite(expression),
            AuthorityPrivileges.USER_PROFILES),
    /** Write on a resource: a profile, then the role of the serie of the resource (except for admins). */
    USER_WITH_SERIE_ROLE(RoleUIMapper::isSerieWrite,
            AuthorityPrivileges.USER_PROFILES);

    private final Predicate<String> expressionMatcher;

    private final Set<AuthorityRoleEnum> roles;

    RoleUIMapper(Predicate<String> expressionMatcher, Set<AuthorityRoleEnum> roles) {
        this.expressionMatcher = expressionMatcher;
        this.roles = roles;
    }

    /** @return true if the expression requires the given profile */
    private static boolean requires(String expression, RequiredProfile requiredProfile) {
        return expression.contains("'" + requiredProfile.name() + "'");
    }

    /**
     * @return true for {@code @access.check(authentication, 'USER', 'WRITE', '<resource>', #id)},
     * {@code @access.check(authentication, 'USER', 'DELETE', '<resource>', #id)}
     * or {@code @access.check(authentication, 'USER', 'PUBLISH', 'QUESTIONNAIRE', #id)}
     */
    private static boolean isSerieWrite(String expression) {
        return requiresUserFor(expression, DefaultAction.WRITE)
                || requiresUserFor(expression, DefaultAction.DELETE)
                || requiresUserFor(expression, QuestionnaireAction.PUBLISH);
    }

    private static boolean requiresUserFor(String expression, Action action) {
        return expression.contains("'" + RequiredProfile.USER.name() + "', '" + action.name() + "', '");
    }

    /** @return true if the {@code @PreAuthorize} expression requires this access level */
    public boolean matches(String preAuthorizeExpression) {
        return expressionMatcher.test(preAuthorizeExpression);
    }
}
