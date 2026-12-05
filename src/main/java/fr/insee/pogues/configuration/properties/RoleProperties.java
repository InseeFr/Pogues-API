package fr.insee.pogues.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "application.roles")
public record RoleProperties(
        String designer,
        String designerAlternative,
        String admin,
        String webclient,
        @DefaultValue SerieRoleProperties serie
) {
    /**
     * Format of the token roles granting write access on a serie: {@code <prefix><serieId><suffix>},
     * e.g. {@code PREFIX_s1001_SUFFIX}. A role is granted if it matches at least one
     * prefix x suffix combination. Both lists are optional (no default value): an undefined list means
     * "no prefix" (resp. "no suffix"), and with neither of them every role of the token is a serie id.
     */
    public record SerieRoleProperties(
            List<String> prefixes,
            List<String> suffixes
    ) {
    }
}
