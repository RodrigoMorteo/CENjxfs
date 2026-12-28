package com.jxfs.control.msd;

import com.jxfs.general.JxfsType;

import java.util.Arrays;
import java.util.Objects;

/**
 * Data container returned in the {@code data} field of a
 * {@link com.jxfs.events.JxfsOperationCompleteEvent} for an MSD {@code readData()} operation
 * per CEN CWA 14923-3 / CWA 16008-3.
 *
 * <p>Holds the raw byte arrays and per-track read status codes for ISO tracks 1, 2, and 3.</p>
 */
public class JxfsMSDReadData extends JxfsType {

    private final byte[] track1;
    private final byte[] track2;
    private final byte[] track3;
    private final int track1Status;
    private final int track2Status;
    private final int track3Status;

    /**
     * Constructs a {@code JxfsMSDReadData} with track payloads and per-track status codes.
     *
     * @param track1 Raw bytes read from track 1, or {@code null}.
     * @param track2 Raw bytes read from track 2, or {@code null}.
     * @param track3 Raw bytes read from track 3, or {@code null}.
     * @param track1Status Read status constant from {@link IJxfsMSDConst} for track 1.
     * @param track2Status Read status constant from {@link IJxfsMSDConst} for track 2.
     * @param track3Status Read status constant from {@link IJxfsMSDConst} for track 3.
     */
    public JxfsMSDReadData(
            byte[] track1,
            byte[] track2,
            byte[] track3,
            int track1Status,
            int track2Status,
            int track3Status) {
        this.track1 = copyBytes(track1);
        this.track2 = copyBytes(track2);
        this.track3 = copyBytes(track3);
        this.track1Status = track1Status;
        this.track2Status = track2Status;
        this.track3Status = track3Status;
    }

    /**
     * Returns a defensive copy of the raw data read from track 1, or {@code null} if unavailable.
     *
     * @return Track 1 bytes, or {@code null}.
     */
    public byte[] getTrack1() {
        return copyBytes(track1);
    }

    /**
     * Returns a defensive copy of the raw data read from track 2, or {@code null} if unavailable.
     *
     * @return Track 2 bytes, or {@code null}.
     */
    public byte[] getTrack2() {
        return copyBytes(track2);
    }

    /**
     * Returns a defensive copy of the raw data read from track 3, or {@code null} if unavailable.
     *
     * @return Track 3 bytes, or {@code null}.
     */
    public byte[] getTrack3() {
        return copyBytes(track3);
    }

    /**
     * Returns the read status code for track 1.
     *
     * @return Track 1 status constant from {@link IJxfsMSDConst}.
     */
    public int getTrack1Status() {
        return track1Status;
    }

    /**
     * Returns the read status code for track 2.
     *
     * @return Track 2 status constant from {@link IJxfsMSDConst}.
     */
    public int getTrack2Status() {
        return track2Status;
    }

    /**
     * Returns the read status code for track 3.
     *
     * @return Track 3 status constant from {@link IJxfsMSDConst}.
     */
    public int getTrack3Status() {
        return track3Status;
    }

    /**
     * Returns a {@link JxfsMSDTracks} summary indicating which tracks were successfully read
     * ({@link IJxfsMSDConst#JXFS_MSD_TRACK_OK}).
     *
     * @return Tracks-read indicator object.
     */
    public JxfsMSDTracks getTracksRead() {
        return new JxfsMSDTracks(
            track1Status == IJxfsMSDConst.JXFS_MSD_TRACK_OK,
            track2Status == IJxfsMSDConst.JXFS_MSD_TRACK_OK,
            track3Status == IJxfsMSDConst.JXFS_MSD_TRACK_OK
        );
    }

    /**
     * Returns a deep copy of this {@code JxfsMSDReadData}.
     *
     * @return Deep copy.
     */
    @Override
    public JxfsType copy() {
        return new JxfsMSDReadData(track1, track2, track3, track1Status, track2Status, track3Status);
    }

    private static byte[] copyBytes(byte[] src) {
        return (src != null) ? Arrays.copyOf(src, src.length) : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        JxfsMSDReadData that = (JxfsMSDReadData) o;
        return track1Status == that.track1Status
            && track2Status == that.track2Status
            && track3Status == that.track3Status
            && Arrays.equals(track1, that.track1)
            && Arrays.equals(track2, that.track2)
            && Arrays.equals(track3, that.track3);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(track1Status, track2Status, track3Status);
        result = 31 * result + Arrays.hashCode(track1);
        result = 31 * result + Arrays.hashCode(track2);
        result = 31 * result + Arrays.hashCode(track3);
        return result;
    }

    @Override
    public String toString() {
        return "JxfsMSDReadData{"
            + "track1Status=" + track1Status
            + ", track2Status=" + track2Status
            + ", track3Status=" + track3Status
            + ", track1Len=" + (track1 != null ? track1.length : -1)
            + ", track2Len=" + (track2 != null ? track2.length : -1)
            + ", track3Len=" + (track3 != null ? track3.length : -1)
            + '}';
    }
}
