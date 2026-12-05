package fr.insee.pogues.configuration.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RolePropertiesTest {

    private static RoleProperties bind(Map<String, String> properties) {
        Binder binder = new Binder(new MapConfigurationPropertySource(properties));
        return binder.bindOrCreate("application.roles", RoleProperties.class);
    }

    @Test
    void serieRoles_noDefaultValues() {
        RoleProperties roleProperties = bind(Map.of("application.roles.admin", "admin"));
        assertNull(roleProperties.serie().prefixes());
        assertNull(roleProperties.serie().suffixes());
    }

    @Test
    void serieRoles_lists() {
        RoleProperties roleProperties = bind(Map.of(
                "application.roles.serie.prefixes[0]", "PREA_",
                "application.roles.serie.prefixes[1]", "PREB_",
                "application.roles.serie.suffixes[0]", "_SUFB"));
        assertEquals(List.of("PREA_", "PREB_"), roleProperties.serie().prefixes());
        assertEquals(List.of("_SUFB"), roleProperties.serie().suffixes());
    }
}
