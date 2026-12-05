package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Extracts serie ids from token roles of the form {@code <prefix><serieId><suffix>}
 * <p>
 * Prefixes and suffixes can be configured: a role is retained if it matches at least one
 * prefix x suffix combination.
 * <p>
 * Prefixes and suffixes are optional: an undefined (null or empty) list means "no prefix" (resp. "no suffix").
 * With neither prefixes nor suffixes, every role of the token is retained as a serie id.
 * <p>
 * Matching is case-sensitive: prefixes and suffixes must match with their exact case, and serie ids are kept
 * as they appear in the role (e.g. {@code PREFIX_s1001_SUFFIX} → {@code s1001}), to be compared with the
 * exact case of the serie ids in the database.
 */
public final class SerieRoleExtractor {

    private final List<String> prefixes;
    private final List<String> suffixes;

    public SerieRoleExtractor(Collection<String> prefixes, Collection<String> suffixes) {
        this.prefixes = prefixes == null ? List.of() : List.copyOf(prefixes);
        this.suffixes = suffixes == null ? List.of() : List.copyOf(suffixes);
    }

    /**
     * @param roles roles of the token (may be null or contain null values)
     * @return ids of the series on which the roles grant write access
     */
    public Set<String> extractSerieIdsFromRoles(Collection<String> roles) {
        if (roles == null) {
            return Set.of();
        }
        return roles.stream()
                .filter(Objects::nonNull)
                .flatMap(role -> extractSerieIdFromRole(role).stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @param role a role of the token
     * @return serie id found in the role with the first matching prefix x suffix combination,
     * empty if the role matches none (configured prefixes and suffixes are not expected to overlap)
     */
    Optional<String> extractSerieIdFromRole(String role) {
        for (String prefix : prefixes.isEmpty() ? List.of("") : prefixes) {
            for (String suffix : suffixes.isEmpty() ? List.of("") : suffixes) {
                // the length check guarantees a non-empty id, and that prefix and suffix do not overlap
                if (role.length() > prefix.length() + suffix.length()
                        && role.startsWith(prefix)
                        && role.endsWith(suffix)) {
                    return Optional.of(role.substring(prefix.length(), role.length() - suffix.length()));
                }
            }
        }
        return Optional.empty();
    }
}
