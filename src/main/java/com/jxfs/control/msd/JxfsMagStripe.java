package com.jxfs.control.msd;

import com.jxfs.control.JxfsBaseControl;
import com.jxfs.events.JxfsException;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsDeviceInformation;
import com.jxfs.general.JxfsMediaStatus;
import com.jxfs.general.JxfsVersion;
import com.jxfs.service.IJxfsBaseService;
import com.jxfs.service.IJxfsMagStripeService;

import java.util.Vector;

/**
 * Concrete J/XFS Magnetic Stripe Device (MSD) Control class per CEN CWA 14923-3 / CWA 16008-3.
 *
 * <p>Extends {@link JxfsBaseControl} and delegates MSD-specific operations to a bound
 * {@link IJxfsMagStripeService}.</p>
 */
public class JxfsMagStripe extends JxfsBaseControl implements IJxfsMagStripeControl {

    /**
     * Constructs a new unregistered {@code JxfsMagStripe} Device Control.
     */
    public JxfsMagStripe() {
        super();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String getDeviceControlType() {
        return IJxfsMagStripeControl.class.getSimpleName();
    }

    /**
     * Binds this MSD control to an {@link IJxfsMagStripeService}.
     *
     * @param myService The Device Service (must implement {@link IJxfsMagStripeService}).
     * @param di Device metadata supplied by the Device Manager.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_NOSERVICE} if {@code myService}
     *                       does not implement {@link IJxfsMagStripeService}.
     */
    @Override
    public void registerService(IJxfsBaseService myService, JxfsDeviceInformation di) throws JxfsException {
        if (myService == null || di == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Device service and device information must not be null"
            );
        }
        if (!(myService instanceof IJxfsMagStripeService)) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_NOSERVICE,
                "Service does not implement IJxfsMagStripeService: " + myService.getClass().getName()
            );
        }
        super.registerService(myService, di);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceControlVersion() {
        return new JxfsVersion(1, 0, 0, 1, 0, "CEN J/XFS Magnetic Stripe Device Control");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getDeviceType() throws JxfsException {
        return requireMagStripeService().getDeviceType(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMediaStatus getMediaStatus() throws JxfsException {
        return requireMagStripeService().getMediaStatus(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMSDTracks getSupportedReadTracks() throws JxfsException {
        return requireMagStripeService().getSupportedReadTracks(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsMSDTracks getSupportedWriteTracks() throws JxfsException {
        return requireMagStripeService().getSupportedWriteTracks(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int readData(JxfsMSDTrackSelection tracksToRead) throws JxfsException {
        IJxfsMagStripeService msdService = requireMagStripeService();
        if (tracksToRead == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "tracksToRead cannot be null"
            );
        }
        return msdService.readData(tracksToRead, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int writeData(Vector<byte[]> wdata, boolean newCard) throws JxfsException {
        IJxfsMagStripeService msdService = requireMagStripeService();
        if (wdata == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "wdata cannot be null"
            );
        }
        return msdService.writeData(wdata, newCard, this.controlId);
    }

    private IJxfsMagStripeService requireMagStripeService() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        if (!(bound instanceof IJxfsMagStripeService)) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_NOSERVICE,
                "Bound service is not an IJxfsMagStripeService"
            );
        }
        return (IJxfsMagStripeService) bound;
    }
}
