package fr.insee.pogues.configuration.auth.security;

import org.springframework.security.core.Authentication;

import java.util.Objects;
import java.util.UUID;

/**
 * Everything an endpoint knows about the access it requires, given to each security rule.
 * <p>
 * One subtype per targeted resource, carrying the id of this resource with its real type, and the action as a
 * constant of the action enum of this resource ({@code XxxAction}): each rule receives directly the request it
 * handles, and only handles the actions of its resource. Built from the {@code @PreAuthorize} parameters by
 * {@link #of}.
 */
public sealed interface AccessRequest {

    /** @return the current user */
    Authentication authentication();

    /** @return profile required by the endpoint */
    RequiredProfile requiredProfile();

    /** @return what the endpoint does, among the actions of the targeted resource */
    Action action();

    /** Endpoint which targets no resource: only the profile is checked. */
    record NoResource(Authentication authentication, RequiredProfile requiredProfile, DefaultAction action)
            implements AccessRequest {
        public NoResource {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /** Endpoint which targets a serie. */
    record OnSerie(Authentication authentication, RequiredProfile requiredProfile, SerieAction action,
                   String serieId) implements AccessRequest {
        public OnSerie {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /**
     * Endpoint which targets a questionnaire, or one of its parts (variables, codes lists, loops…).
     * {@code questionnaireId} is {@code null} when the questionnaire is given in the request body.
     */
    record OnQuestionnaire(Authentication authentication, RequiredProfile requiredProfile,
                           QuestionnaireAction action, String questionnaireId) implements AccessRequest {
        public OnQuestionnaire {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /** Endpoint which targets a questionnaire version. */
    record OnVersion(Authentication authentication, RequiredProfile requiredProfile, VersionAction action,
                     UUID versionId) implements AccessRequest {
        public OnVersion {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /** Endpoint which targets one release (or release request) of a questionnaire, by its id. */
    record OnRelease(Authentication authentication, RequiredProfile requiredProfile, ReleaseAction action,
                     Long releaseRequestId) implements AccessRequest {
        public OnRelease {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /** Endpoint which targets the releases (or release requests) of a questionnaire, by the questionnaire id. */
    record OnReleases(Authentication authentication, RequiredProfile requiredProfile, ReleasesAction action,
                      String questionnaireId) implements AccessRequest {
        public OnReleases {
            requireProfileAndAction(requiredProfile, action);
        }
    }

    /**
     * Builds the request from the {@code @PreAuthorize} parameters.
     *
     * @param action     name of the action, as written in the {@code @PreAuthorize} (e.g. {@code 'PUBLISH'}),
     *                   parsed with the action enum of the resource
     * @param resource   type of the targeted resource, {@code null} if none
     * @param resourceId id of the resource (see {@link Resource} for its type), {@code null} if none
     * @throws IllegalArgumentException if the resource has no such action (mistake in a {@code @PreAuthorize})
     */
    static AccessRequest of(Authentication authentication, RequiredProfile requiredProfile, String action,
                            Resource resource, Object resourceId) {
        if (resource == null) {
            return new NoResource(authentication, requiredProfile,
                    parse(DefaultAction.class, action, null));
        }
        return switch (resource) {
            case SERIE -> new OnSerie(authentication, requiredProfile,
                    parse(SerieAction.class, action, resource), (String) resourceId);
            case QUESTIONNAIRE -> new OnQuestionnaire(authentication, requiredProfile,
                    parse(QuestionnaireAction.class, action, resource), (String) resourceId);
            case VERSION -> new OnVersion(authentication, requiredProfile,
                    parse(VersionAction.class, action, resource), (UUID) resourceId);
            case RELEASE -> new OnRelease(authentication, requiredProfile,
                    parse(ReleaseAction.class, action, resource), (Long) resourceId);
            case RELEASES -> new OnReleases(authentication, requiredProfile,
                    parse(ReleasesAction.class, action, resource), (String) resourceId);
        };
    }

    /**
     * @param actions  action enum of the resource
     * @param resource targeted resource ({@code null}: no resource), only for the error message
     * @return the constant of the enum with this name
     * @throws IllegalArgumentException if the resource has no such action
     */
    private static <A extends Enum<A> & Action> A parse(Class<A> actions, String action, Resource resource) {
        Objects.requireNonNull(action, "action");
        try {
            return Enum.valueOf(actions, action);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    String.format("The action %s does not apply to the resource %s", action, resource), e);
        }
    }

    private static void requireProfileAndAction(RequiredProfile requiredProfile, Action action) {
        Objects.requireNonNull(requiredProfile, "requiredProfile");
        Objects.requireNonNull(action, "action");
    }

    /** Profile required to call an endpoint. */
    enum RequiredProfile {
        /** Any profile giving access to the application. */
        USER,
        /** Admin profile. */
        ADMIN
    }

    /**
     * What the endpoint does: one enum per resource, listing all the actions of this resource.
     * <p>
     * Every enum starts with the default actions ({@link DefaultAction}: {@code READ}, {@code WRITE},
     * {@code DELETE}), checked by a test, then may add actions specific to its resource.
     * <p>
     * To add an action to a resource, e.g. the version: add the constant to {@link VersionAction}; the compiler
     * then requires {@code VersionSecurity} to handle it. To add a resource: create its enum and add it to the
     * {@code permits} below.
     */
    sealed interface Action permits DefaultAction, SerieAction, QuestionnaireAction, VersionAction, ReleaseAction,
            ReleasesAction {

        /** @return name of the action, as written in the {@code @PreAuthorize} (implemented by the enums) */
        String name();
    }

    /** Default actions, that every resource has. Also the actions of an endpoint without resource. */
    enum DefaultAction implements Action {
        /** Reads data. */
        READ,
        /** Creates or updates data. */
        WRITE,
        /** Deletes data. */
        DELETE
    }

    /** Actions on a {@link Resource#SERIE}: {@link OnSerie}. */
    enum SerieAction implements Action {
        READ, WRITE, DELETE
    }

    /** Actions on a {@link Resource#QUESTIONNAIRE}: {@link OnQuestionnaire}. */
    enum QuestionnaireAction implements Action {
        READ, WRITE, DELETE,
        /** Converts a questionnaire from one format to another. */
        TRANSFORM,
        /** Generates a visualization of a questionnaire. */
        VISUALIZE,
        /** Publishes a questionnaire (release in the registry). */
        PUBLISH
    }

    /** Actions on a {@link Resource#VERSION}: {@link OnVersion}. */
    enum VersionAction implements Action {
        READ, WRITE, DELETE
    }

    /** Actions on a {@link Resource#RELEASE}: {@link OnRelease}. */
    enum ReleaseAction implements Action {
        READ, WRITE, DELETE
    }

    /** Actions on {@link Resource#RELEASES}: {@link OnReleases}. */
    enum ReleasesAction implements Action {
        READ, WRITE, DELETE
    }

    /** Type of the resource targeted by an endpoint, as written in the {@code @PreAuthorize}. */
    enum Resource {
        /** A serie, by its id ({@link String}): {@link OnSerie}. */
        SERIE,
        /** A questionnaire, by its id ({@link String}): {@link OnQuestionnaire}. */
        QUESTIONNAIRE,
        /** A questionnaire version, by its id ({@link UUID}): {@link OnVersion}. */
        VERSION,
        /** One release (request) of a questionnaire, by its id ({@link Long}): {@link OnRelease}. */
        RELEASE,
        /** The releases of a questionnaire, by the questionnaire id ({@link String}): {@link OnReleases}. */
        RELEASES
    }
}
