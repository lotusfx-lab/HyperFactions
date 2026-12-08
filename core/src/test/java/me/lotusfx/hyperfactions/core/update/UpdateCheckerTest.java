package me.lotusfx.hyperfactions.core.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateCheckerTest {

    @Test
    void isNewerComparesSemver() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"));
        assertTrue(UpdateChecker.isNewer("1.1.0", "1.0.9"));
        assertTrue(UpdateChecker.isNewer("2.0.0", "1.9.9"));
        assertTrue(UpdateChecker.isNewer("1.0.0.1", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.1"));
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.1.0"));
    }

    @Test
    void isNewerStripsLeadingV() {
        assertTrue(UpdateChecker.isNewer("v1.0.1", "v1.0.0"));
        assertTrue(UpdateChecker.isNewer("V1.0.1", "1.0.0"));
        assertTrue(UpdateChecker.isNewer("v1.0.1", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("v1.0.0", "1.0.0"));
    }

    @Test
    void isNewerHandlesPreReleaseAndBuild() {
        // Pre-release suffix stripped for numeric compare
        assertFalse(UpdateChecker.isNewer("1.0.0-SNAPSHOT", "1.0.0"));
        assertTrue(UpdateChecker.isNewer("1.0.1-SNAPSHOT", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("1.0.0+build5", "1.0.0"));
    }

    @Test
    void isNewerHandlesShortVersions() {
        assertTrue(UpdateChecker.isNewer("1.1", "1.0"));
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0"));
        assertFalse(UpdateChecker.isNewer("1.0", "1.0.0"));
        assertTrue(UpdateChecker.isNewer("1", "0.9.9"));
    }

    @Test
    void isNewerHandlesNullAndMalformed() {
        assertFalse(UpdateChecker.isNewer(null, null));
        assertFalse(UpdateChecker.isNewer("", ""));
        assertTrue(UpdateChecker.isNewer("1.0.1", "")); // empty current = 0.0.0
        assertFalse(UpdateChecker.isNewer("", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("not.a.version", "1.0.0")); // zeros vs 1
    }

    @Test
    void errorResultContainsCurrentVersion() {
        UpdateChecker.Result err = UpdateChecker.Result.error("1.0.0", "boom");
        assertFalse(err.available);
        assertEquals("1.0.0", err.currentVersion);
        assertEquals("boom", err.error);
        assertEquals("", err.latestVersion);
    }

    @Test
    void checkReturnsErrorForMissingRepo() {
        UpdateChecker.Result result = UpdateChecker.check(null, "1.0.0");
        assertFalse(result.available);
        assertFalse(result.error.isEmpty());
    }
}
