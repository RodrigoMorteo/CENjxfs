package com.jxfs.service;

import com.jxfs.control.msd.IJxfsMSDConst;
import com.jxfs.control.msd.JxfsMSDTrackSelection;
import com.jxfs.control.msd.JxfsMSDTracks;
import com.jxfs.events.JxfsException;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsMediaStatus;

import java.util.Vector;

/**
 * Abstract base implementation of {@link IJxfsMagStripeService} built on top of
 * {@link AbstractJxfsBaseService}.
 *
 * <p>Handles standard CEN CWA 14923-3 / CWA 16008-3 preconditions (initialization, registration,
 * open state, exclusive claim checks, null parameter checks, track-support validation) and
 * media status change broadcasting via {@link #updateMediaStatus(int)}.</p>
 *
 * <p>Concrete vendor or virtual MSD services extend this class and implement
 * {@link #doReadData(JxfsMSDTrackSelection, int, int)} and
 * {@link #doWriteData(Vector, boolean, int, int)}.</p>
 */
public abstract class AbstractJxfsMagStripeService extends AbstractJxfsBaseService implements IJxfsMagStripeService {

    /** Device type bitmask (e.g., {@link IJxfsMSDConst#JXFS_MSD_TYPE_SWIPE}). */
    protected int deviceType;

    /** Tracks supported for physical reading. */
    protected JxfsMSDTracks supportedReadTracks;

    /** Tracks supported for physical writing. */
    protected JxfsMSDTracks supportedWriteTracks;

    /** Current media status snapshot maintained by this MSD service. */
    protected final JxfsMediaStatus mediaStatus = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT);

    /**
     * Constructs a new MSD service with the given device type and track capabilities.
     *
     * @param deviceType Bitmask from {@link IJxfsMSDConst}.
     * @param supportedReadTracks Tracks readable by this device.
     * @param supportedWriteTracks Tracks writable by this device.
     */
    protected AbstractJxfsMagStripeService(
            int deviceType,
            JxfsMSDTracks supportedReadTracks,
            JxfsMSDTracks supportedWriteTracks) {
        this.deviceType = deviceType;
        this.supportedReadTracks = (supportedReadTracks != null)
            ? (JxfsMSDTracks) supportedReadTracks.copy()
            : new JxfsMSDTracks(false, false, false);
        this.supportedWriteTracks = (supportedWriteTracks != null)
            ? (JxfsMSDTracks) supportedWriteTracks.copy()
            : new JxfsMSDTracks(false, false, false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getDeviceType(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            return deviceType;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMediaStatus getMediaStatus(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            return (JxfsMediaStatus) mediaStatus.copy();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMSDTracks getSupportedReadTracks(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            return (JxfsMSDTracks) supportedReadTracks.copy();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMSDTracks getSupportedWriteTracks(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            return (JxfsMSDTracks) supportedWriteTracks.copy();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int readData(JxfsMSDTrackSelection tracksToRead, int control_id) throws JxfsException {
        ensureInitialized();
        if (tracksToRead == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "tracksToRead cannot be null"
            );
        }
        int identificationId;
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            ensureNotClaimedByOther(control_id);

            if (tracksToRead.noTracks()) {
                throw new JxfsException(
                    IJxfsMSDConst.JXFS_E_MSD_NOTRACKS,
                    "At least one track must be selected for readData"
                );
            }
            if ((tracksToRead.isTrack1() && !supportedReadTracks.isTrack1())
                    || (tracksToRead.isTrack2() && !supportedReadTracks.isTrack2())
                    || (tracksToRead.isTrack3() && !supportedReadTracks.isTrack3())) {
                throw new JxfsException(
                    IJxfsMSDConst.JXFS_E_MSD_NOTSUPPORTEDTRACK,
                    "One or more requested read tracks are not supported by this device"
                );
            }
            identificationId = nextIdentificationId();
        }
        doReadData((JxfsMSDTrackSelection) tracksToRead.copy(), identificationId, control_id);
        return identificationId;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int writeData(Vector<byte[]> wdata, boolean newCard, int control_id) throws JxfsException {
        ensureInitialized();
        if (wdata == null || wdata.size() > 3) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "wdata must be non-null and contain at most 3 track entries"
            );
        }

        boolean wantTrack1 = wdata.size() >= 1 && wdata.get(0) != null;
        boolean wantTrack2 = wdata.size() >= 2 && wdata.get(1) != null;
        boolean wantTrack3 = wdata.size() >= 3 && wdata.get(2) != null;

        int identificationId;
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            ensureNotClaimedByOther(control_id);

            if (!wantTrack1 && !wantTrack2 && !wantTrack3) {
                throw new JxfsException(
                    IJxfsMSDConst.JXFS_E_MSD_NOTRACKS,
                    "At least one track payload must be non-null for writeData"
                );
            }
            if ((wantTrack1 && !supportedWriteTracks.isTrack1())
                    || (wantTrack2 && !supportedWriteTracks.isTrack2())
                    || (wantTrack3 && !supportedWriteTracks.isTrack3())) {
                throw new JxfsException(
                    IJxfsMSDConst.JXFS_E_MSD_NOTSUPPORTEDTRACK,
                    "One or more requested write tracks are not supported by this device"
                );
            }
            identificationId = nextIdentificationId();
        }
        doWriteData(wdata, newCard, identificationId, control_id);
        return identificationId;
    }

    /**
     * Updates the internal {@link #mediaStatus} and, if the state changed, broadcasts a
     * {@link com.jxfs.events.JxfsStatusEvent} with {@link IJxfsMSDConst#JXFS_S_MSD_MEDIA_STATUS}
     * and a copy of the updated {@link JxfsMediaStatus} to all registered Device Controls.
     *
     * @param newMediaState One of the {@code JXFS_S_MEDIA_*} constants from {@link IJxfsConst}.
     */
    protected void updateMediaStatus(int newMediaState) {
        JxfsMediaStatus snapshot = null;
        synchronized (stateLock) {
            if (mediaStatus.getMediaState() != newMediaState) {
                mediaStatus.setMediaState(newMediaState);
                snapshot = (JxfsMediaStatus) mediaStatus.copy();
            }
        }
        if (snapshot != null) {
            broadcastStatus(IJxfsMSDConst.JXFS_S_MSD_MEDIA_STATUS, snapshot);
        }
    }

    /**
     * Verifies that the device is not exclusively claimed by a different control.
     *
     * @param controlId The calling control identifier.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_CLAIMED} if another control holds the claim.
     */
    protected void ensureNotClaimedByOther(int controlId) throws JxfsException {
        if (claimedControlId != -1 && claimedControlId != controlId) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_CLAIMED,
                "Device is currently claimed by another control"
            );
        }
    }

    /**
     * Template method executed by subclasses to perform the magnetic track read and emit the
     * {@link com.jxfs.events.JxfsOperationCompleteEvent} ({@link IJxfsMSDConst#JXFS_O_MSD_READDATA}).
     *
     * @param tracksToRead Defensive copy of validated track selection.
     * @param identificationId The identification ID assigned to this operation.
     * @param controlId The calling control identifier.
     * @throws JxfsException if an immediate synchronous failure occurs.
     */
    protected abstract void doReadData(
        JxfsMSDTrackSelection tracksToRead,
        int identificationId,
        int controlId
    ) throws JxfsException;

    /**
     * Template method executed by subclasses to perform the magnetic track write and emit the
     * {@link com.jxfs.events.JxfsOperationCompleteEvent} ({@link IJxfsMSDConst#JXFS_O_MSD_WRITEDATA}).
     *
     * @param wdata Validated track byte array vector (size 1..3).
     * @param newCard Deprecated newCard flag.
     * @param identificationId The identification ID assigned to this operation.
     * @param controlId The calling control identifier.
     * @throws JxfsException if an immediate synchronous failure occurs.
     */
    protected abstract void doWriteData(
        Vector<byte[]> wdata,
        boolean newCard,
        int identificationId,
        int controlId
    ) throws JxfsException;
}
