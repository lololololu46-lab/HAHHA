package com.bloodstrike.profiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * ProfileManager logic tests using a fake DisplayOps - no root, no device.
 */
public class ProfileManagerTest {

    private static class FakeDisplay implements DisplayOps {

        boolean failApply = false;
        boolean failRestore = false;
        int applies = 0;
        int restores = 0;
        String current = null;

        @Override
        public boolean apply(String resolution, int density) {
            if (failApply) {
                return false;
            }
            applies++;
            current = resolution + "@" + density;
            return true;
        }

        @Override
        public boolean restore() {
            if (failRestore) {
                return false;
            }
            restores++;
            current = null;
            return true;
        }
    }

    private static List<GameConfig.Profile> profiles(boolean bloodEnabled) {
        List<GameConfig.Profile> list = new ArrayList<>();
        GameConfig.Profile blood = GameConfig.bloodDefault();
        blood.enabled = bloodEnabled;
        list.add(blood);
        return list;
    }

    private static ProfileManager manager(List<GameConfig.Profile> profiles,
                                          FakeDisplay display) {
        return new ProfileManager(profiles, display, () -> false);
    }

    @Test
    public void disabledProfileIsNeverApplied() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(false), display);
        pm.update("com.netease.newspike", 1000);
        assertEquals(0, display.applies);
        assertEquals("", pm.activePackage());
    }

    @Test
    public void enabledProfileAppliesOnceAndStays() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 1000);
        assertEquals(1, display.applies);
        assertEquals("com.netease.newspike", pm.activePackage());
        for (long t = 2000; t <= 10000; t += 2000) {
            pm.update("com.netease.newspike", t);
        }
        assertEquals(1, display.applies);
    }

    @Test
    public void leavingGameRestoresOnlyAfterGracePeriod() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 0);
        pm.update("com.android.chrome", 1000);
        assertEquals(0, display.restores);
        pm.update("com.android.chrome", ProfileManager.GRACE_MS + 1000);
        assertEquals(1, display.restores);
        assertEquals("", pm.activePackage());
    }

    @Test
    public void temporaryDialogWithinGraceDoesNotRestore() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 0);
        pm.update("com.android.systemui", 1000);
        pm.update("com.android.chrome", 2000);
        // user returns to the game inside the grace window
        pm.update("com.netease.newspike", 3000);
        assertEquals(0, display.restores);
        assertEquals("com.netease.newspike", pm.activePackage());
    }

    @Test
    public void nonGameThenGameReappliesWithoutExtraRestore() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 0);
        assertEquals(1, display.applies);
        pm.update("com.android.chrome", 0);
        pm.update("com.android.chrome", ProfileManager.GRACE_MS);
        assertEquals(1, display.restores);
        pm.update("com.netease.newspike", ProfileManager.GRACE_MS + 1000);
        assertEquals(2, display.applies);
        assertEquals(1, display.restores);
        assertEquals("com.netease.newspike", pm.activePackage());
    }

    @Test
    public void applyFailureRollsBackAndClearsActive() {
        FakeDisplay display = new FakeDisplay();
        display.failApply = true;
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 0);
        assertEquals(1, display.restores);
        assertEquals("", pm.activePackage());
    }

    @Test
    public void safeModeBlocksAutomaticProfiles() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = new ProfileManager(profiles(true),
                display, () -> true);
        pm.update("com.netease.newspike", 0);
        assertEquals(0, display.applies);
    }

    @Test
    public void unknownAppsAreIgnoredWhenIdle() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.android.chrome", 0);
        pm.update("com.android.launcher", 6000);
        assertEquals(0, display.applies);
        assertEquals(0, display.restores);
        assertTrue(pm.activePackage().isEmpty());
    }

    @Test
    public void stopRestoresActiveProfile() {
        FakeDisplay display = new FakeDisplay();
        ProfileManager pm = manager(profiles(true), display);
        pm.update("com.netease.newspike", 0);
        pm.stop();
        assertEquals(1, display.restores);
        assertEquals("", pm.activePackage());
    }
}
