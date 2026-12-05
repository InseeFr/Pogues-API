package fr.insee.pogues.configuration.auth;

import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Enables the {@code @PreAuthorize} annotations, whatever the authentication mode: the decision is delegated to
 * the {@link AccessSecurity} implementation of the mode.
 */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfiguration {
}
