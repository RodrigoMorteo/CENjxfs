package com.jxfs.control.msd;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.JxfsException;
import com.jxfs.general.JxfsMediaStatus;

import java.util.Vector;

/**
 * Base interface for J/XFS Magnetic Stripe Device (MSD) controls per CEN CWA 14923-3 / CWA 16008-3.
 *
 * <p>Extends {@link IJxfsBaseControl} with MSD device capability queries, media status access,
 * and asynchronous magnetic track read/write operations.</p>
 */
public interface IJxfsMagStripeControl extends IJxfsBaseControl {

    /**
     * Returns the device type bitmask identifying this MSD hardware (a combination of
     * {@link IJxfsMSDConst#JXFS_MSD_TYPE_SWIPE}, {@link IJxfsMSDConst#JXFS_MSD_TYPE_DIP},
     * and {@link IJxfsMSDConst#JXFS_MSD_TYPE_MOTOR}).
     *
     * @return Device type bitmask.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED} if unregistered.
     */
    int getDeviceType() throws JxfsException;

    /**
     * Returns the current {@link JxfsMediaStatus} of the magnetic stripe reader/encoder.
     *
     * @return A copy of the current media status.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED} if unregistered
     *                       or {@link com.jxfs.general.IJxfsConst#JXFS_E_CLOSED} if closed.
     */
    JxfsMediaStatus getMediaStatus() throws JxfsException;

    /**
     * Indicates which ISO magnetic stripe tracks (1, 2, 3) can be physically read by this device.
     *
     * @return Supported read tracks indicator.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED} if unregistered
     *                       or {@link com.jxfs.general.IJxfsConst#JXFS_E_CLOSED} if closed.
     */
    JxfsMSDTracks getSupportedReadTracks() throws JxfsException;

    /**
     * Indicates which ISO magnetic stripe tracks (1, 2, 3) can be physically written by this device.
     *
     * @return Supported write tracks indicator.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED} if unregistered
     *                       or {@link com.jxfs.general.IJxfsConst#JXFS_E_CLOSED} if closed.
     */
    JxfsMSDTracks getSupportedWriteTracks() throws JxfsException;

    /**
     * Initiates an asynchronous read operation on the tracks selected in {@code tracksToRead}.
     * Completion is reported via a {@link com.jxfs.events.JxfsOperationCompleteEvent} with
     * {@code operationID = IJxfsMSDConst.JXFS_O_MSD_READDATA} and a {@link JxfsMSDReadData} payload.
     *
     * @param tracksToRead Non-null track selection specifying at least one supported track.
     * @return Unique identification ID correlating the subsequent completion event.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED},
     *                       {@link com.jxfs.general.IJxfsConst#JXFS_E_CLOSED},
     *                       {@link com.jxfs.general.IJxfsConst#JXFS_E_PARAMETER_INVALID},
     *                       {@link IJxfsMSDConst#JXFS_E_MSD_NOTRACKS}, or
     *                       {@link IJxfsMSDConst#JXFS_E_MSD_NOTSUPPORTEDTRACK}.
     */
    int readData(JxfsMSDTrackSelection tracksToRead) throws JxfsException;

    /**
     * Initiates an asynchronous write operation of the track payloads contained in {@code wdata}.
     * Element {@code 0} holds bytes for track 1, element {@code 1} for track 2, and element {@code 2}
     * for track 3; {@code null} entries indicate tracks that should not be written.
     *
     * <p>Completion is reported via a {@link com.jxfs.events.JxfsOperationCompleteEvent} with
     * {@code operationID = IJxfsMSDConst.JXFS_O_MSD_WRITEDATA} and a {@link JxfsMSDTracks} payload.</p>
     *
     * @param wdata Non-null vector (size 1..3) of track byte arrays (or {@code null} for skipped tracks).
     * @param newCard Deprecated per CWA 14923-3; if {@code false}, proceeds when a card is already present.
     * @return Unique identification ID correlating the subsequent completion event.
     * @throws JxfsException with {@link com.jxfs.general.IJxfsConst#JXFS_E_UNREGISTERED},
     *                       {@link com.jxfs.general.IJxfsConst#JXFS_E_CLOSED},
     *                       {@link com.jxfs.general.IJxfsConst#JXFS_E_PARAMETER_INVALID},
     *                       {@link IJxfsMSDConst#JXFS_E_MSD_NOTRACKS}, or
     *                       {@link IJxfsMSDConst#JXFS_E_MSD_NOTSUPPORTEDTRACK}.
     */
    int writeData(Vector<byte[]> wdata, boolean newCard) throws JxfsException;
}
