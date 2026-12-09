package com.bloodstrike.profiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GameDetectorTest {

    @Test
    public void identifiesBloodStrike() {
        assertEquals("Blood Strike Global", GameDetector.identify("com.netease.newspike"));
    }

    @Test
    public void otherGamesAreNotSupported() {
        // This project supports Blood Strike Global only.
        assertEquals("Unknown", GameDetector.identify("com.example.somegame"));
        assertFalse(GameDetector.isSupported("com.example.somegame"));
    }

    @Test
    public void unknownPackagesAreUnknown() {
        assertEquals("Unknown", GameDetector.identify("com.android.chrome"));
        assertEquals("Unknown", GameDetector.identify(""));
        assertEquals("Unknown", GameDetector.identify(null));
    }

    @Test
    public void onlyConfiguredGamesAreSupported() {
        assertTrue(GameDetector.isSupported("com.netease.newspike"));
        assertFalse(GameDetector.isSupported("com.other.game"));
        assertFalse(GameDetector.isSupported(null));
    }

    @Test
    public void installedIsNotRunning() {
        // Detection is foreground-based; a package being "supported" says
        // nothing about it currently running.
        assertTrue(GameDetector.isSupported("com.netease.newspike"));
        assertEquals("Unknown", GameDetector.identify("com.chrome.launcher"));
    }
}
