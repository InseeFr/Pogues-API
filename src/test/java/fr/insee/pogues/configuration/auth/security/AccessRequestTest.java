package fr.insee.pogues.configuration.auth.security;

import fr.insee.pogues.configuration.auth.security.AccessRequest.Action;
import fr.insee.pogues.configuration.auth.security.AccessRequest.DefaultAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.NoResource;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnQuestionnaire;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnRelease;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnReleases;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnSerie;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnVersion;
import fr.insee.pogues.configuration.auth.security.AccessRequest.QuestionnaireAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.ReleaseAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.ReleasesAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.AccessRequest.SerieAction;
import fr.insee.pogues.configuration.auth.security.AccessRequest.VersionAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile.USER;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.QUESTIONNAIRE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.RELEASE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.RELEASES;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.SERIE;
import static fr.insee.pogues.configuration.auth.security.AccessRequest.Resource.VERSION;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessRequestTest {

    /** Every action enum, found from the sealed hierarchy (a new resource enum is checked without change here). */
    @Test
    void everyResourceHasTheDefaultActions() {
        List<String> defaultActions = Arrays.stream(DefaultAction.values()).map(Enum::name).toList();
        for (Class<?> actions : Action.class.getPermittedSubclasses()) {
            List<String> names = Arrays.stream(actions.getEnumConstants()).map(a -> ((Action) a).name()).toList();
            assertTrue(names.containsAll(defaultActions), actions.getSimpleName() + " misses default actions");
            assertEquals(defaultActions, names.subList(0, defaultActions.size()),
                    actions.getSimpleName() + " must start with the default actions");
        }
    }

    @Test
    void ofParsesTheActionWithTheEnumOfTheResource() {
        UUID versionId = UUID.randomUUID();
        assertEquals(new NoResource(null, USER, DefaultAction.READ),
                AccessRequest.of(null, USER, "READ", null, null));
        assertEquals(new OnSerie(null, USER, SerieAction.WRITE, "s1001"),
                AccessRequest.of(null, USER, "WRITE", SERIE, "s1001"));
        assertEquals(new OnQuestionnaire(null, USER, QuestionnaireAction.WRITE, "q1"),
                AccessRequest.of(null, USER, "WRITE", QUESTIONNAIRE, "q1"));
        assertEquals(new OnVersion(null, USER, VersionAction.WRITE, versionId),
                AccessRequest.of(null, USER, "WRITE", VERSION, versionId));
        assertEquals(new OnRelease(null, USER, ReleaseAction.DELETE, 1L),
                AccessRequest.of(null, USER, "DELETE", RELEASE, 1L));
        assertEquals(new OnReleases(null, USER, ReleasesAction.READ, "q1"),
                AccessRequest.of(null, USER, "READ", RELEASES, "q1"));
        // questionnaire given in the request body: no id
        assertEquals(new OnQuestionnaire(null, USER, QuestionnaireAction.TRANSFORM, null),
                AccessRequest.of(null, USER, "TRANSFORM", QUESTIONNAIRE, null));
    }

    @ParameterizedTest
    @EnumSource(value = QuestionnaireAction.class, names = {"TRANSFORM", "VISUALIZE", "PUBLISH"})
    void questionnaireActionsAreRejectedOnTheOtherResources(QuestionnaireAction action) {
        assertThrows(IllegalArgumentException.class, () -> AccessRequest.of(null, USER, action.name(), null, null));
        for (Resource resource : Resource.values()) {
            if (resource == QUESTIONNAIRE) {
                assertDoesNotThrow(() -> AccessRequest.of(null, USER, action.name(), resource, null));
            } else {
                assertThrows(IllegalArgumentException.class,
                        () -> AccessRequest.of(null, USER, action.name(), resource, null));
            }
        }
    }

    @Test
    void unknownActionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> AccessRequest.of(null, USER, "UNKNOWN", SERIE, "s1001"));
        assertThrows(IllegalArgumentException.class, () -> AccessRequest.of(null, USER, "read", null, null));
    }

    @Test
    void profileAndActionAreRequired() {
        assertThrows(NullPointerException.class, () -> new NoResource(null, null, DefaultAction.READ));
        assertThrows(NullPointerException.class, () -> new OnVersion(null, USER, null, null));
        assertThrows(NullPointerException.class, () -> AccessRequest.of(null, USER, null, SERIE, "s1001"));
    }
}
