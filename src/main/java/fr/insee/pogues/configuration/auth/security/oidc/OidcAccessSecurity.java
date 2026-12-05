package fr.insee.pogues.configuration.auth.security.oidc;

import fr.insee.pogues.configuration.auth.security.AccessRequest;
import fr.insee.pogues.configuration.auth.security.AccessRequest.NoResource;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnQuestionnaire;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnRelease;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnReleases;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnSerie;
import fr.insee.pogues.configuration.auth.security.AccessRequest.OnVersion;
import fr.insee.pogues.configuration.auth.security.AccessRequest.RequiredProfile;
import fr.insee.pogues.configuration.auth.security.AccessRequest.Resource;
import fr.insee.pogues.configuration.auth.security.AccessSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.profile.ProfileSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.questionnaire.QuestionnaireSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleaseSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.release.ReleasesSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.serie.SerieSecurity;
import fr.insee.pogues.configuration.auth.security.oidc.restrictions.version.VersionSecurity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * {@link AccessSecurity} with OIDC authentication.
 * <p>
 * The profile rule is always checked first. Then, depending on the type of the targeted resource, only the rule
 * of this resource is called (serie, questionnaire, version, release or releases). Without targeted resource, the profile is enough.
 */
@Component(AccessSecurity.BEAN_NAME)
@ConditionalOnProperty(name = "feature.oidc.enabled", havingValue = "true")
public class OidcAccessSecurity implements AccessSecurity {

    private final ProfileSecurity profileSecurity;
    private final SerieSecurity serieSecurity;
    private final QuestionnaireSecurity questionnaireSecurity;
    private final VersionSecurity versionSecurity;
    private final ReleaseSecurity releaseSecurity;
    private final ReleasesSecurity releasesSecurity;

    public OidcAccessSecurity(ProfileSecurity profileSecurity,
                              SerieSecurity serieSecurity,
                              QuestionnaireSecurity questionnaireSecurity,
                              VersionSecurity versionSecurity,
                              ReleaseSecurity releaseSecurity,
                              ReleasesSecurity releasesSecurity) {
        this.profileSecurity = profileSecurity;
        this.serieSecurity = serieSecurity;
        this.questionnaireSecurity = questionnaireSecurity;
        this.versionSecurity = versionSecurity;
        this.releaseSecurity = releaseSecurity;
        this.releasesSecurity = releasesSecurity;
    }

    /**
     * @return true if the profile rule and the rule of the targeted resource (if any) grant the access
     */
    @Override
    public boolean check(Authentication authentication, RequiredProfile requiredProfile, String action,
                         Resource resource, Object resourceId) {
        AccessRequest request = AccessRequest.of(authentication, requiredProfile, action, resource, resourceId);

        if (!profileSecurity.isGranted(request)) return false;

        return switch (request) {
            // No targeted resource: only need to check the profile
            case NoResource ignored -> true;
            case OnSerie onSerie -> serieSecurity.isGranted(onSerie);
            case OnQuestionnaire onQuestionnaire -> questionnaireSecurity.isGranted(onQuestionnaire);
            case OnVersion onVersion -> versionSecurity.isGranted(onVersion);
            case OnRelease onRelease -> releaseSecurity.isGranted(onRelease);
            case OnReleases onReleases -> releasesSecurity.isGranted(onReleases);
        };
    }
}
