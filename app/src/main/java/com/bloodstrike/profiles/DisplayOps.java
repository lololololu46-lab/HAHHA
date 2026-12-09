package com.bloodstrike.profiles;

/** Minimal display operations surface so ProfileManager can be unit-tested without a device. */
public interface DisplayOps {

    /** Applies a (already validated) resolution and density, verifies, returns success. */
    boolean apply(String resolution, int density);

    /** Restores the saved original state, verifies, returns success. */
    boolean restore();
}
