package fr.insee.pogues.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Write rights by serie (see {@code SerieSecurity}).
 *
 * @param enabled true to restrict the writes to the users having the role of the serie; false (default) to only
 *                check the profile, as before the rights by serie. Environment variable:
 *                {@code FEATURE_SERIERIGHTS_ENABLED}
 */
@ConfigurationProperties(prefix = "feature.serie-rights")
public record SerieRightsProperties(boolean enabled) {
}
