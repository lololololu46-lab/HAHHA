package com.bloodstrike.profiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ValidationManagerTest {

    @Test
    public void acceptsValidResolutions() {
        assertNull(ValidationManager.validateResolution("1080x2340"));
        assertNull(ValidationManager.validateResolution("720x1560"));
        assertNull(ValidationManager.validateResolution(" 1080x2340 "));
    }

    @Test
    public void rejectsMalformedResolutions() {
        assertNotNull(ValidationManager.validateResolution(null));
        assertNotNull(ValidationManager.validateResolution(""));
        assertNotNull(ValidationManager.validateResolution("abc"));
        assertNotNull(ValidationManager.validateResolution("1080"));
        assertNotNull(ValidationManager.validateResolution("1080x2340x5"));
        assertNotNull(ValidationManager.validateResolution("1080-2340"));
        assertNotNull(ValidationManager.validateResolution("x"));
    }

    @Test
    public void rejectsOutOfRangeResolutions() {
        assertNotNull(ValidationManager.validateResolution("100x2340"));
        assertNotNull(ValidationManager.validateResolution("1080x100"));
        assertNotNull(ValidationManager.validateResolution("9000x2340"));
        assertNotNull(ValidationManager.validateResolution("1080x9999"));
    }

    @Test
    public void acceptsValidDensities() {
        assertNull(ValidationManager.validateDensity(100));
        assertNull(ValidationManager.validateDensity(300));
        assertNull(ValidationManager.validateDensity(800));
    }

    @Test
    public void rejectsInvalidDensities() {
        assertNotNull(ValidationManager.validateDensity(99));
        assertNotNull(ValidationManager.validateDensity(801));
        assertNotNull(ValidationManager.validateDensity(0));
        assertNotNull(ValidationManager.validateDensity(-300));
    }

    @Test
    public void validatesProfiles() {
        assertNull(ValidationManager.validateProfile(GameConfig.bloodDefault()));
        assertNotNull(ValidationManager.validateProfile(null));

        GameConfig.Profile bad = GameConfig.bloodDefault();
        bad.resolution = "bogus";
        assertNotNull(ValidationManager.validateProfile(bad));

        GameConfig.Profile badDensity = GameConfig.bloodDefault();
        badDensity.density = 9999;
        assertNotNull(ValidationManager.validateProfile(badDensity));

        GameConfig.Profile badName = GameConfig.bloodDefault();
        badName.name = "";
        assertNotNull(ValidationManager.validateProfile(badName));
    }
}
