package com.jxfs.control.msd;

import com.jxfs.general.JxfsType;

/**
 * Mutable subclass of {@link JxfsMSDTracks} allowing applications to specify which
 * magnetic stripe tracks to read per CEN CWA 14923-3 / CWA 16008-3.
 */
public class JxfsMSDTrackSelection extends JxfsMSDTracks {

    /**
     * Constructs a {@code JxfsMSDTrackSelection} with initial selection flags.
     *
     * @param track1 {@code true} to select track 1.
     * @param track2 {@code true} to select track 2.
     * @param track3 {@code true} to select track 3.
     */
    public JxfsMSDTrackSelection(boolean track1, boolean track2, boolean track3) {
        super(track1, track2, track3);
    }

    /**
     * Selects track 1.
     */
    public void setTrack1() {
        track1 = true;
    }

    /**
     * Selects track 2.
     */
    public void setTrack2() {
        track2 = true;
    }

    /**
     * Selects track 3.
     */
    public void setTrack3() {
        track3 = true;
    }

    /**
     * Selects all three tracks.
     */
    public void setAllTracks() {
        track1 = true;
        track2 = true;
        track3 = true;
    }

    /**
     * Deselects all tracks.
     */
    public void setNoTracks() {
        track1 = false;
        track2 = false;
        track3 = false;
    }

    /**
     * Returns a deep copy preserving the {@code JxfsMSDTrackSelection} type.
     *
     * @return Deep copy.
     */
    @Override
    public JxfsType copy() {
        return new JxfsMSDTrackSelection(this.track1, this.track2, this.track3);
    }
}