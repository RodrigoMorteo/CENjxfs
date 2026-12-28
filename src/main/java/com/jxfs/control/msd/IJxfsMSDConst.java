package com.jxfs.control.msd;

import com.jxfs.general.IJxfsConst;

/**
 * Constants specific to J/XFS Magnetic Stripe Devices (MSD) per CEN CWA 14923-3 / CWA 16008-3.
 *
 * <p>All operation, status, intermediate, and error codes are offset from
 * {@link IJxfsConst#JXFS_MSD_OFFSET} ({@code 4000}) to avoid collisions with other device classes.</p>
 */
public interface IJxfsMSDConst {

    // -------------------------------------------------------------------------
    // Device Type Bitmask Flags
    // -------------------------------------------------------------------------

    /** Swipe / pull-through magnetic stripe reader/encoder. */
    int JXFS_MSD_TYPE_SWIPE = 1;

    /** Dip magnetic card reader/encoder. */
    int JXFS_MSD_TYPE_DIP = 2;

    /** Motorized magnetic card reader/encoder. */
    int JXFS_MSD_TYPE_MOTOR = 4;

    // -------------------------------------------------------------------------
    // Operation Codes
    // -------------------------------------------------------------------------

    /** Operation code for {@code readData(...)}. */
    int JXFS_O_MSD_READDATA = IJxfsConst.JXFS_MSD_OFFSET + 1;

    /** Operation code for {@code writeData(...)}. */
    int JXFS_O_MSD_WRITEDATA = IJxfsConst.JXFS_MSD_OFFSET + 2;

    // -------------------------------------------------------------------------
    // Status Codes
    // -------------------------------------------------------------------------

    /** Status event code fired when the MSD {@code mediaStatus} property changes. */
    int JXFS_S_MSD_MEDIA_STATUS = IJxfsConst.JXFS_MSD_OFFSET + 10;

    // -------------------------------------------------------------------------
    // Intermediate Event Reason Codes
    // -------------------------------------------------------------------------

    /** Intermediate reason: read/write cannot progress because no media is inserted. */
    int JXFS_I_MSD_NO_MEDIA_PRESENT = IJxfsConst.JXFS_MSD_OFFSET + 20;

    /** Intermediate reason: read/write resumed because media has been inserted. */
    int JXFS_I_MSD_MEDIA_INSERTED = IJxfsConst.JXFS_MSD_OFFSET + 21;

    // -------------------------------------------------------------------------
    // Error / Exception Codes
    // -------------------------------------------------------------------------

    /** Read operation did not satisfy all requested tracks. */
    int JXFS_E_MSD_READFAILURE = IJxfsConst.JXFS_MSD_OFFSET + 30;

    /** Write operation did not satisfy all requested tracks. */
    int JXFS_E_MSD_WRITEFAILURE = IJxfsConst.JXFS_MSD_OFFSET + 31;

    /** Media was not present or was removed before operation completion. */
    int JXFS_E_MSD_NOMEDIA = IJxfsConst.JXFS_MSD_OFFSET + 32;

    /** No appropriate magnetic stripe media was found. */
    int JXFS_E_MSD_INVALIDMEDIA = IJxfsConst.JXFS_MSD_OFFSET + 33;

    /** Supplied track data is invalid for ISO 7811 / ISO 4909 encoding. */
    int JXFS_E_MSD_BADDATA = IJxfsConst.JXFS_MSD_OFFSET + 34;

    /** Media is jammed inside the device. */
    int JXFS_E_MSD_MEDIAJAMMED = IJxfsConst.JXFS_MSD_OFFSET + 35;

    /** Device shutter could not be opened. */
    int JXFS_E_MSD_SHUTTERFAIL = IJxfsConst.JXFS_MSD_OFFSET + 36;

    /** At least one requested track is not supported by this device. */
    int JXFS_E_MSD_NOTSUPPORTEDTRACK = IJxfsConst.JXFS_MSD_OFFSET + 37;

    /** No tracks were specified in the read or write request. */
    int JXFS_E_MSD_NOTRACKS = IJxfsConst.JXFS_MSD_OFFSET + 38;

    // -------------------------------------------------------------------------
    // Per-Track Read Status Codes (used in JxfsMSDReadData)
    // -------------------------------------------------------------------------

    /** Track was successfully read. */
    int JXFS_MSD_TRACK_OK = 0;

    /** Track was not requested to be read. */
    int JXFS_MSD_TRACK_NOT_READ = 1;

    /** Track contained unreadable or corrupt data. */
    int JXFS_MSD_TRACK_BAD_DATA = 2;

    /** Track was blank / contained no data. */
    int JXFS_MSD_TRACK_NO_DATA = 3;

    /** Track is not supported by the hardware. */
    int JXFS_MSD_TRACK_NOT_SUPPORTED = 4;
}
