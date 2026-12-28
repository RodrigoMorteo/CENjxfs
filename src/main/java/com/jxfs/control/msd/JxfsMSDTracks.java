package com.jxfs.control.msd;

import com.jxfs.general.JxfsType;

import java.util.Objects;

/**
 * Read-only magnetic stripe track indicator class per CEN CWA 14923-3 / CWA 16008-3.
 * Represents which ISO tracks (1, 2, 3) are supported, selected, or processed.
 */
public class JxfsMSDTracks extends JxfsType {

    /** Whether ISO track 1 is enabled. */
    protected boolean track1;

    /** Whether ISO track 2 is enabled. */
    protected boolean track2;

    /** Whether ISO track 3 is enabled. */
    protected boolean track3;

    /**
     * Constructs a {@code JxfsMSDTracks} indicator for tracks 1, 2, and 3.
     *
     * @param track1 {@code true} if track 1 is active.
     * @param track2 {@code true} if track 2 is active.
     * @param track3 {@code true} if track 3 is active.
     */
    public JxfsMSDTracks(boolean track1, boolean track2, boolean track3) {
        this.track1 = track1;
        this.track2 = track2;
        this.track3 = track3;
    }

    /**
     * Returns whether track 1 is enabled.
     *
     * @return {@code true} if track 1 is enabled.
     */
    public boolean isTrack1() {
        return track1;
    }

    /**
     * Returns whether track 2 is enabled.
     *
     * @return {@code true} if track 2 is enabled.
     */
    public boolean isTrack2() {
        return track2;
    }

    /**
     * Returns whether track 3 is enabled.
     *
     * @return {@code true} if track 3 is enabled.
     */
    public boolean isTrack3() {
        return track3;
    }

    /**
     * Returns {@code true} if all three tracks are enabled.
     *
     * @return {@code true} if tracks 1, 2, and 3 are all enabled.
     */
    public boolean allTracks() {
        return track1 && track2 && track3;
    }

    /**
     * Returns {@code true} if no tracks are enabled.
     *
     * @return {@code true} if tracks 1, 2, and 3 are all disabled.
     */
    public boolean noTracks() {
        return !track1 && !track2 && !track3;
    }

    /**
     * Returns a deep copy of this {@code JxfsMSDTracks}.
     *
     * @return Deep copy.
     */
    @Override
    public JxfsType copy() {
        return new JxfsMSDTracks(this.track1, this.track2, this.track3);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        JxfsMSDTracks that = (JxfsMSDTracks) o;
        return track1 == that.track1 && track2 == that.track2 && track3 == that.track3;
    }

    @Override
    public int hashCode() {
        return Objects.hash(track1, track2, track3);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
            + "{track1=" + track1 + ", track2=" + track2 + ", track3=" + track3 + '}';
    }
}
