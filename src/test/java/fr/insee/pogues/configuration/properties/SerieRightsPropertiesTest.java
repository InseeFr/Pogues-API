package fr.insee.pogues.configuration.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerieRightsPropertiesTest {

    private static final String PREFIX = "feature.serie-rights";

    @Test
    void disabledByDefault() {
        Binder binder = new Binder(new MapConfigurationPropertySource(Map.of()));
        assertFalse(binder.bindOrCreate(PREFIX, SerieRightsProperties.class).enabled());
    }

    @Test
    void enabledByProperty() {
        Binder binder = new Binder(new MapConfigurationPropertySource(Map.of(PREFIX + ".enabled", "true")));
        assertTrue(binder.bindOrCreate(PREFIX, SerieRightsProperties.class).enabled());
    }
}
