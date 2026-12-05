package fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie;

import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieRoleExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SerieRoleExtractorTest {

    private final SerieRoleExtractor extractor =
            new SerieRoleExtractor(List.of("PREA_"), List.of("_SUFA"));

    private final SerieRoleExtractor multiExtractor =
            new SerieRoleExtractor(List.of("PREA_", "PREB_"), List.of("_SUFA", "_SUFB"));

    static Stream<Arguments> singleCombination() {
        return Stream.of(
                Arguments.of(List.of("PREA_s1001_SUFA", "PREA_s1002_SUFA", "admin"), Set.of("s1001", "s1002")),
                Arguments.of(List.of("PREA_pogues_TCM_SUFA"), Set.of("pogues_TCM")),
                Arguments.of(List.of("PREA_S1001_SUFA"), Set.of("S1001")),
                Arguments.of(List.of("PREA_s1_SUFA_SUFA"), Set.of("s1_SUFA")),
                Arguments.of(List.of("PREA__SUFA"), Set.of()),
                Arguments.of(List.of("PREA_SUFA"), Set.of()),
                Arguments.of(List.of("prea_s1001_sufa"), Set.of()),
                Arguments.of(List.of("PREA_s1001_SUFA_OLD"), Set.of()),
                Arguments.of(List.of("OLD_PREA_s1001_SUFA"), Set.of()),
                Arguments.of(List.of("PREA_s1001"), Set.of()),
                Arguments.of(List.of("s1001_SUFA"), Set.of()),
                Arguments.of(Arrays.asList(null, "PREA_s1001_SUFA"), Set.of("s1001")),
                Arguments.of(List.of(), Set.of())
        );
    }

    @ParameterizedTest
    @MethodSource("singleCombination")
    void extractSerieIds_singleCombination(List<String> roles, Set<String> expected) {
        assertEquals(expected, extractor.extractSerieIdsFromRoles(roles));
    }

    static Stream<Arguments> multipleCombinations() {
        return Stream.of(
                Arguments.of(List.of("PREA_s1_SUFA"), Set.of("s1")),
                Arguments.of(List.of("PREB_pogues_TCM_SUFA"), Set.of("pogues_TCM")),
                Arguments.of(List.of("PREB_s2_SUFB"), Set.of("s2")),
                Arguments.of(List.of("PREA_s3_SUFB", "PREB_s4_SUFA"), Set.of("s3", "s4")),
                Arguments.of(List.of("PREA_s1_SUFA", "PREB_s1_SUFB"), Set.of("s1")),
                Arguments.of(List.of("XXX_s5_SUFB"), Set.of())
        );
    }

    @ParameterizedTest
    @MethodSource("multipleCombinations")
    void extractSerieIds_multipleCombinations(List<String> roles, Set<String> expected) {
        assertEquals(expected, multiExtractor.extractSerieIdsFromRoles(roles));
    }

    @Test
    void extractSerieIds_keepsTheCaseOfTheSerieId() {
        assertEquals(Set.of("s1001", "S1001"),
                extractor.extractSerieIdsFromRoles(List.of("PREA_s1001_SUFA", "PREA_S1001_SUFA")));
    }

    @Test
    void extractSerieIdFromRole() {
        assertEquals(Optional.of("s1001"), multiExtractor.extractSerieIdFromRole("PREB_s1001_SUFB"));
        assertEquals(Optional.empty(), multiExtractor.extractSerieIdFromRole("admin"));
    }

    @Test
    void extractSerieIds_nullRoles() {
        assertEquals(Set.of(), extractor.extractSerieIdsFromRoles(null));
    }

    @Test
    void prefixAndSuffixAreLiterals() {
        SerieRoleExtractor dotExtractor = new SerieRoleExtractor(List.of("A."), List.of(".B"));
        assertEquals(Set.of("X"), dotExtractor.extractSerieIdsFromRoles(List.of("A.X.B")));
        assertEquals(Set.of(), dotExtractor.extractSerieIdsFromRoles(List.of("AzXzB")));
    }

    @Test
    void noPrefix() {
        List<String> roles = List.of("s1_SUFA", "PREA_s2_SUFA", "admin", "_SUFA");
        Set<String> expected = Set.of("s1", "PREA_s2");
        assertEquals(expected, new SerieRoleExtractor(null, List.of("_SUFA")).extractSerieIdsFromRoles(roles));
        assertEquals(expected, new SerieRoleExtractor(List.of(), List.of("_SUFA")).extractSerieIdsFromRoles(roles));
    }

    @Test
    void noSuffix() {
        List<String> roles = List.of("PREA_s1", "PREA_s2_SUFA", "admin", "PREA_");
        assertEquals(Set.of("s1", "s2_SUFA"),
                new SerieRoleExtractor(List.of("PREA_"), null).extractSerieIdsFromRoles(roles));
    }

    @Test
    void noPrefixNorSuffixRetainsAllRoles() {
        List<String> roles = Arrays.asList("PREA_s1_SUFA", "s2", "admin", null);
        assertEquals(Set.of("PREA_s1_SUFA", "s2", "admin"),
                new SerieRoleExtractor(null, null).extractSerieIdsFromRoles(roles));
    }
}
