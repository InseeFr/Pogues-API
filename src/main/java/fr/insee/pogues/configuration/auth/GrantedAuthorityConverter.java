package fr.insee.pogues.configuration.auth;

import fr.insee.pogues.configuration.properties.OidcProperties;
import fr.insee.pogues.configuration.properties.RoleProperties;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
public class GrantedAuthorityConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final Map<String, List<SimpleGrantedAuthority>> roles;
    private final JwtRolesReader jwtRolesReader;

    public GrantedAuthorityConverter(OidcProperties oidcProperties, RoleProperties roleProperties) {
        this.roles = new HashMap<>();
        this.jwtRolesReader = new JwtRolesReader(oidcProperties);
        initRole(roleProperties.admin(), AuthorityRoleEnum.ADMIN);
        initRole(roleProperties.designer(), AuthorityRoleEnum.DESIGNER);
        initRole(roleProperties.designerAlternative(), AuthorityRoleEnum.DESIGNER_ALTERNATIVE);
        initRole(roleProperties.webclient(), AuthorityRoleEnum.WEBCLIENT);
    }

    @Override
    public Collection<GrantedAuthority> convert(@NonNull Jwt jwt) {
        List<String> userRoles = jwtRolesReader.getUserRoles(jwt);

        return userRoles.stream()
                .filter(this.roles::containsKey)
                .map(this.roles::get)
                .flatMap(List::stream)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private void initRole(String configRole, AuthorityRoleEnum authorityRole)  {
        // config role is not set
        if(configRole == null || configRole.isBlank()) {
            return;
        }

        this.roles.compute(configRole, (key, grantedAuthorities) -> {
            if(grantedAuthorities == null) {
                grantedAuthorities = new ArrayList<>();
            }
            grantedAuthorities.add(new SimpleGrantedAuthority(authorityRole.securityRole()));
            return grantedAuthorities;
        });
    }
}
