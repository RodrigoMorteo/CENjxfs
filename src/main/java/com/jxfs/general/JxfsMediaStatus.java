package com.jxfs.general;

import java.util.Objects;

/**
 * Represents the media state of a J/XFS device (e.g., card reader, printer, scanner)
 * and calculates media state transitions per CEN CWA 16008-1.
 */
public class JxfsMediaStatus extends JxfsType implements Cloneable, IJxfsConst {

    /**
     * Current media state constant from {@link IJxfsConst}
     * (e.g., {@link IJxfsConst#JXFS_S_MEDIA_NOT_PRESENT}, {@link IJxfsConst#JXFS_S_MEDIA_PRESENT}).
     */
    public int mediaState = JXFS_S_MEDIA_UNKNOWN;

    /**
     * Constructs a {@code JxfsMediaStatus} with {@link IJxfsConst#JXFS_S_MEDIA_UNKNOWN}.
     */
    public JxfsMediaStatus() {
    }

    /**
     * Constructs a {@code JxfsMediaStatus} with the given media state constant.
     *
     * @param mediaState Initial media state constant from {@link IJxfsConst}.
     */
    public JxfsMediaStatus(int mediaState) {
        this.mediaState = mediaState;
    }

    /**
     * Returns the raw media state constant.
     *
     * @return The current media state constant.
     */
    public int getMediaState() {
        return mediaState;
    }

    /**
     * Sets the media state constant.
     *
     * @param mediaState The media state constant from {@link IJxfsConst}.
     */
    public void setMediaState(int mediaState) {
        this.mediaState = mediaState;
    }

    /**
     * Returns {@code true} if media is in the entry/exit slot of the device
     * ({@link IJxfsConst#JXFS_S_MEDIA_EJECTED}).
     *
     * @return {@code true} if ejected.
     */
    public boolean isEjected() {
        return mediaState == JXFS_S_MEDIA_EJECTED;
    }

    /**
     * Returns {@code true} if media is jammed in the device
     * ({@link IJxfsConst#JXFS_S_MEDIA_JAMMED}).
     *
     * @return {@code true} if jammed.
     */
    public boolean isJammed() {
        return mediaState == JXFS_S_MEDIA_JAMMED;
    }

    /**
     * Returns {@code true} if media is inserted in the device
     * ({@link IJxfsConst#JXFS_S_MEDIA_PRESENT}).
     *
     * @return {@code true} if present.
     */
    public boolean isPresent() {
        return mediaState == JXFS_S_MEDIA_PRESENT;
    }

    /**
     * Returns {@code true} if the status of the media cannot be determined
     * ({@link IJxfsConst#JXFS_S_MEDIA_UNKNOWN}).
     *
     * @return {@code true} if unknown.
     */
    public boolean isUnknown() {
        return mediaState == JXFS_S_MEDIA_UNKNOWN;
    }

    /**
     * Returns {@code true} if media is in the retract bin
     * ({@link IJxfsConst#JXFS_S_MEDIA_RETRACTED}).
     *
     * @return {@code true} if retracted.
     */
    public boolean isRetracted() {
        return mediaState == JXFS_S_MEDIA_RETRACTED;
    }

    /**
     * Returns {@code true} if no media is present in the device
     * ({@link IJxfsConst#JXFS_S_MEDIA_NOT_PRESENT}).
     *
     * @return {@code true} if no media is present.
     */
    public boolean isNoMedia() {
        return mediaState == JXFS_S_MEDIA_NOT_PRESENT;
    }

    /**
     * Calculates the transition that triggered the state change from {@code previousState}
     * to this state per the J/XFS media state transition diagram.
     *
     * @param previousState The previous {@code JxfsMediaStatus} snapshot.
     * @return One of the {@code JXFS_S_MTR_*} transition constants from {@link IJxfsConst},
     *         or {@link IJxfsConst#JXFS_S_MTR_INVALID} if {@code previousState} is null or
     *         the transition is not defined in the state diagram.
     */
    public int getTransition(JxfsMediaStatus previousState) {
        if (previousState == null) {
            return JXFS_S_MTR_INVALID;
        }
        int prev = previousState.mediaState;
        int curr = this.mediaState;

        if (!isKnownState(prev) || !isKnownState(curr)) {
            return JXFS_S_MTR_INVALID;
        }
        if (curr == JXFS_S_MEDIA_JAMMED) {
            return JXFS_S_MTR_JAM;
        }
        if (curr == JXFS_S_MEDIA_UNKNOWN) {
            return JXFS_S_MTR_UNKNOWN;
        }
        if (prev == JXFS_S_MEDIA_NOT_PRESENT && curr == JXFS_S_MEDIA_PRESENT) {
            return JXFS_S_MTR_INSERT;
        }
        if (prev == JXFS_S_MEDIA_EJECTED && curr == JXFS_S_MEDIA_NOT_PRESENT) {
            return JXFS_S_MTR_TAKE;
        }
        if (prev == JXFS_S_MEDIA_PRESENT && curr == JXFS_S_MEDIA_EJECTED) {
            return JXFS_S_MTR_EJECT;
        }
        if (prev == JXFS_S_MEDIA_EJECTED && curr == JXFS_S_MEDIA_PRESENT) {
            return JXFS_S_MTR_REINSERT;
        }
        if ((prev == JXFS_S_MEDIA_PRESENT || prev == JXFS_S_MEDIA_EJECTED)
                && curr == JXFS_S_MEDIA_RETRACTED) {
            return JXFS_S_MTR_RETRACT;
        }
        if (prev == JXFS_S_MEDIA_RETRACTED && curr == JXFS_S_MEDIA_NOT_PRESENT) {
            return JXFS_S_MTR_NEXT;
        }
        return JXFS_S_MTR_INVALID;
    }

    private boolean isKnownState(int state) {
        return state == JXFS_S_MEDIA_NOT_PRESENT
            || state == JXFS_S_MEDIA_EJECTED
            || state == JXFS_S_MEDIA_JAMMED
            || state == JXFS_S_MEDIA_PRESENT
            || state == JXFS_S_MEDIA_UNKNOWN
            || state == JXFS_S_MEDIA_RETRACTED;
    }

    /**
     * Returns a compact textual representation of this media status, encoding each flag
     * in uppercase when active and lowercase otherwise (e.g., {@code MediaStatus(4-ejPu)@<hex>}).
     *
     * @return Formatted media status string.
     */
    @Override
    public String toString() {
        String code = ""
            + (isEjected() ? 'E' : 'e')
            + (isJammed() ? 'J' : 'j')
            + (isPresent() ? 'P' : 'p')
            + (isUnknown() ? 'U' : 'u');
        return "MediaStatus(" + mediaState + "-" + code + ")@"
            + Integer.toHexString(System.identityHashCode(this)).toUpperCase();
    }

    /**
     * Returns a deep copy of this {@code JxfsMediaStatus}.
     *
     * @return A copy with the same {@link #mediaState}.
     */
    @Override
    public JxfsType copy() {
        return new JxfsMediaStatus(this.mediaState);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        JxfsMediaStatus that = (JxfsMediaStatus) o;
        return mediaState == that.mediaState;
    }

    @Override
    public int hashCode() {
        return Objects.hash(mediaState);
    }
}