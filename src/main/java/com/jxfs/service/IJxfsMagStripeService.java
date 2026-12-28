package com.jxfs.service;

import com.jxfs.control.msd.JxfsMSDTrackSelection;
import com.jxfs.control.msd.JxfsMSDTracks;
import com.jxfs.events.JxfsException;
import com.jxfs.general.JxfsMediaStatus;

import java.util.Vector;

/**
 * Base service interface for J/XFS Magnetic Stripe Devices (MSD) per CEN CWA 14923-3 / CWA 16008-3.
 *
 * <p>Extends {@link IJxfsBaseService} with MSD-specific property getters and asynchronous
 * magnetic track read/write operations parameterized by {@code control_id}.</p>
 */
public interface IJxfsMagStripeService extends IJxfsBaseService {

    /**
     * Returns the device type bitmask for this MSD service.
     *
     * @param control_id The registered control identifier.
     * @return Device type bitmask from {@link com.jxfs.control.msd.IJxfsMSDConst}.
     * @throws JxfsException if uninitialized or control is unregistered.
     */
    int getDeviceType(int control_id) throws JxfsException;

    /**
     * Returns a copy of the current media status.
     *
     * @param control_id The registered control identifier.
     * @return Current {@link JxfsMediaStatus}.
     * @throws JxfsException if uninitialized, unregistered, or closed.
     */
    JxfsMediaStatus getMediaStatus(int control_id) throws JxfsException;

    /**
     * Returns the tracks supported for reading by this device.
     *
     * @param control_id The registered control identifier.
     * @return Supported read tracks indicator.
     * @throws JxfsException if uninitialized, unregistered, or closed.
     */
    JxfsMSDTracks getSupportedReadTracks(int control_id) throws JxfsException;

    /**
     * Returns the tracks supported for writing by this device.
     *
     * @param control_id The registered control identifier.
     * @return Supported write tracks indicator.
     * @throws JxfsException if uninitialized, unregistered, or closed.
     */
    JxfsMSDTracks getSupportedWriteTracks(int control_id) throws JxfsException;

    /**
     * Initiates a read operation for the selected magnetic tracks.
     *
     * @param tracksToRead Non-null selection of tracks to read.
     * @param control_id The registered control identifier.
     * @return Unique identification ID for the asynchronous operation.
     * @throws JxfsException if invalid parameters, closed, claimed by another control, or unsupported tracks.
     */
    int readData(JxfsMSDTrackSelection tracksToRead, int control_id) throws JxfsException;

    /**
     * Initiates a write operation for the supplied track payloads.
     *
     * @param wdata Non-null vector (size 1..3) of track byte arrays (or {@code null} for skipped tracks).
     * @param newCard Deprecated flag specifying whether a new card must be inserted.
     * @param control_id The registered control identifier.
     * @return Unique identification ID for the asynchronous operation.
     * @throws JxfsException if invalid parameters, closed, claimed by another control, or unsupported tracks.
     */
    int writeData(Vector<byte[]> wdata, boolean newCard, int control_id) throws JxfsException;
}