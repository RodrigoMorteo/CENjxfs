package SampleVendor;

import com.jxfs.control.msd.IJxfsMSDConst;
import com.jxfs.control.msd.JxfsMSDReadData;
import com.jxfs.control.msd.JxfsMSDTrackSelection;
import com.jxfs.control.msd.JxfsMSDTracks;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsVersion;
import com.jxfs.service.AbstractJxfsMagStripeService;

import java.util.Arrays;
import java.util.Vector;

/**
 * In-memory virtual Magnetic Stripe Device (MSD) service extending
 * {@link AbstractJxfsMagStripeService}.
 *
 * <p>Simulates card insertion/removal, ISO track 1/2/3 reading and writing, and
 * {@link IJxfsMSDConst#JXFS_S_MSD_MEDIA_STATUS} status notifications without physical hardware.</p>
 */
public class VirtualMagStripeService extends AbstractJxfsMagStripeService {

    private byte[] cardTrack1;
    private byte[] cardTrack2;
    private byte[] cardTrack3;

    /**
     * Constructs a virtual swipe/dip MSD service supporting reading and writing on tracks 1, 2, and 3.
     */
    public VirtualMagStripeService() {
        this(
            IJxfsMSDConst.JXFS_MSD_TYPE_SWIPE | IJxfsMSDConst.JXFS_MSD_TYPE_DIP,
            new JxfsMSDTracks(true, true, true),
            new JxfsMSDTracks(true, true, true)
        );
    }

    /**
     * Constructs a virtual MSD service with custom device type and track capabilities.
     *
     * @param deviceType Device type bitmask from {@link IJxfsMSDConst}.
     * @param supportedReadTracks Tracks supported for reading.
     * @param supportedWriteTracks Tracks supported for writing.
     */
    public VirtualMagStripeService(
            int deviceType,
            JxfsMSDTracks supportedReadTracks,
            JxfsMSDTracks supportedWriteTracks) {
        super(deviceType, supportedReadTracks, supportedWriteTracks);
    }

    /**
     * Simulates inserting or swiping a magnetic stripe card with the given track payloads.
     * Updates {@link #mediaStatus} to {@link IJxfsConst#JXFS_S_MEDIA_PRESENT} and broadcasts
     * {@link IJxfsMSDConst#JXFS_S_MSD_MEDIA_STATUS}.
     *
     * @param track1 Track 1 raw bytes, or {@code null} if blank.
     * @param track2 Track 2 raw bytes, or {@code null} if blank.
     * @param track3 Track 3 raw bytes, or {@code null} if blank.
     */
    public void insertCard(byte[] track1, byte[] track2, byte[] track3) {
        synchronized (stateLock) {
            this.cardTrack1 = copyBytes(track1);
            this.cardTrack2 = copyBytes(track2);
            this.cardTrack3 = copyBytes(track3);
        }
        updateMediaStatus(IJxfsConst.JXFS_S_MEDIA_PRESENT);
    }

    /**
     * Simulates removing the card from the reader.
     * Updates {@link #mediaStatus} to {@link IJxfsConst#JXFS_S_MEDIA_NOT_PRESENT} and broadcasts
     * {@link IJxfsMSDConst#JXFS_S_MSD_MEDIA_STATUS}.
     */
    public void removeCard() {
        synchronized (stateLock) {
            this.cardTrack1 = null;
            this.cardTrack2 = null;
            this.cardTrack3 = null;
        }
        updateMediaStatus(IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void doReadData(
            JxfsMSDTrackSelection tracksToRead,
            int identificationId,
            int controlId) {
        int resultCode;
        JxfsMSDReadData readData;

        synchronized (stateLock) {
            if (!mediaStatus.isPresent()) {
                resultCode = IJxfsMSDConst.JXFS_E_MSD_NOMEDIA;
                readData = new JxfsMSDReadData(
                    null,
                    null,
                    null,
                    IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ,
                    IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ,
                    IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ
                );
            } else {
                byte[] out1 = null;
                byte[] out2 = null;
                byte[] out3 = null;
                int st1 = IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ;
                int st2 = IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ;
                int st3 = IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ;
                boolean allSatisfied = true;

                if (tracksToRead.isTrack1()) {
                    if (cardTrack1 != null && cardTrack1.length > 0) {
                        out1 = copyBytes(cardTrack1);
                        st1 = IJxfsMSDConst.JXFS_MSD_TRACK_OK;
                    } else {
                        st1 = IJxfsMSDConst.JXFS_MSD_TRACK_NO_DATA;
                        allSatisfied = false;
                    }
                }
                if (tracksToRead.isTrack2()) {
                    if (cardTrack2 != null && cardTrack2.length > 0) {
                        out2 = copyBytes(cardTrack2);
                        st2 = IJxfsMSDConst.JXFS_MSD_TRACK_OK;
                    } else {
                        st2 = IJxfsMSDConst.JXFS_MSD_TRACK_NO_DATA;
                        allSatisfied = false;
                    }
                }
                if (tracksToRead.isTrack3()) {
                    if (cardTrack3 != null && cardTrack3.length > 0) {
                        out3 = copyBytes(cardTrack3);
                        st3 = IJxfsMSDConst.JXFS_MSD_TRACK_OK;
                    } else {
                        st3 = IJxfsMSDConst.JXFS_MSD_TRACK_NO_DATA;
                        allSatisfied = false;
                    }
                }

                resultCode = allSatisfied
                    ? IJxfsConst.JXFS_RC_SUCCESSFUL
                    : IJxfsMSDConst.JXFS_E_MSD_READFAILURE;
                readData = new JxfsMSDReadData(out1, out2, out3, st1, st2, st3);
            }
        }

        notifyOperationComplete(
            controlId,
            new JxfsOperationCompleteEvent(
                this,
                IJxfsMSDConst.JXFS_O_MSD_READDATA,
                identificationId,
                resultCode,
                readData
            )
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void doWriteData(
            Vector<byte[]> wdata,
            boolean newCard,
            int identificationId,
            int controlId) {
        int resultCode;
        JxfsMSDTracks writtenTracks;

        synchronized (stateLock) {
            if (!mediaStatus.isPresent()) {
                resultCode = IJxfsMSDConst.JXFS_E_MSD_NOMEDIA;
                writtenTracks = new JxfsMSDTracks(false, false, false);
            } else if (newCard) {
                resultCode = IJxfsConst.JXFS_E_CANCELLED;
                writtenTracks = new JxfsMSDTracks(false, false, false);
            } else {
                boolean w1 = false;
                boolean w2 = false;
                boolean w3 = false;

                if (wdata.size() >= 1 && wdata.get(0) != null) {
                    cardTrack1 = copyBytes(wdata.get(0));
                    w1 = true;
                }
                if (wdata.size() >= 2 && wdata.get(1) != null) {
                    cardTrack2 = copyBytes(wdata.get(1));
                    w2 = true;
                }
                if (wdata.size() >= 3 && wdata.get(2) != null) {
                    cardTrack3 = copyBytes(wdata.get(2));
                    w3 = true;
                }

                resultCode = IJxfsConst.JXFS_RC_SUCCESSFUL;
                writtenTracks = new JxfsMSDTracks(w1, w2, w3);
            }
        }

        notifyOperationComplete(
            controlId,
            new JxfsOperationCompleteEvent(
                this,
                IJxfsMSDConst.JXFS_O_MSD_WRITEDATA,
                identificationId,
                resultCode,
                writtenTracks
            )
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceServiceVersion(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
        }
        return new JxfsVersion(1, 0, 0, 1, 0, "SampleVendor Virtual MagStripe Device Service 1.0");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceName(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            String logicalName = (deviceInfo != null && deviceInfo.getLocalDeviceName() != null)
                ? deviceInfo.getLocalDeviceName()
                : "VirtualMSD";
            return "SampleVendor Virtual MSD " + logicalName;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceDescription(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            String desc = (deviceInfo != null && deviceInfo.getDescription() != null
                    && !deviceInfo.getDescription().isEmpty())
                ? deviceInfo.getDescription()
                : "Virtual Magnetic Stripe Reader/Writer";
            return "SampleVendor MSD: " + desc;
        }
    }

    private static byte[] copyBytes(byte[] src) {
        return (src != null) ? Arrays.copyOf(src, src.length) : null;
    }
}
