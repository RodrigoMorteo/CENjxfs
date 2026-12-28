package com.jxfs.control;

import com.jxfs.events.IJxfsEventNotification;
import com.jxfs.events.IJxfsIntermediateListener;
import com.jxfs.events.IJxfsOperationCompleteListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsEvent;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsIntermediateEvent;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsDeviceInformation;
import com.jxfs.general.JxfsDeviceManager;
import com.jxfs.general.JxfsStatus;
import com.jxfs.general.JxfsType;
import com.jxfs.general.JxfsVersion;
import com.jxfs.service.IJxfsBaseService;

import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Base implementation of {@link IJxfsBaseControl} and {@link IJxfsEventNotification}
 * per CEN CWA 16008-1 (J/XFS Base Architecture).
 *
 * <p>Manages binding to an {@link IJxfsBaseService}, guards unregistered access with
 * {@link IJxfsConst#JXFS_E_UNREGISTERED}, delegates common lifecycle and status calls,
 * and dispatches incoming asynchronous events to application listeners on a dedicated
 * daemon dispatcher thread with {@code event.getSource()} set to this Device Control.</p>
 */
public abstract class AbstractJxfsBaseControl implements IJxfsBaseControl, IJxfsEventNotification {

    private final List<IJxfsOperationCompleteListener> operationCompleteListeners = new CopyOnWriteArrayList<>();
    private final List<IJxfsIntermediateListener> intermediateListeners = new CopyOnWriteArrayList<>();
    private final List<IJxfsStatusListener> statusListeners = new CopyOnWriteArrayList<>();

    private final BlockingQueue<JxfsEvent> eventQueue = new LinkedBlockingQueue<>();
    private final Thread dispatcherThread;
    private final Object bindingLock = new Object();

    private volatile boolean dispatcherRunning = true;

    /** The bound Device Service, or {@code null} when unregistered or detached. */
    protected volatile IJxfsBaseService service;

    /** The device metadata supplied during {@link #registerService}. */
    protected volatile JxfsDeviceInformation deviceInformation;

    /** The control ID assigned by the Device Service during registration, or {@code -1} if unregistered. */
    protected volatile int controlId = -1;

    /**
     * Constructs a new unregistered Device Control and starts its asynchronous event dispatcher thread.
     */
    public AbstractJxfsBaseControl() {
        dispatcherThread = new Thread(this::dispatchEventLoop, getClass().getSimpleName() + "-EventDispatcher");
        dispatcherThread.setDaemon(true);
        dispatcherThread.start();
    }

    private void dispatchEventLoop() {
        while (dispatcherRunning || !eventQueue.isEmpty()) {
            try {
                JxfsEvent event = eventQueue.take();
                deliverEvent(event);
            } catch (InterruptedException e) {
                if (!dispatcherRunning) {
                    // Drain any events already enqueued before exiting
                    JxfsEvent remaining;
                    while ((remaining = eventQueue.poll()) != null) {
                        deliverEvent(remaining);
                    }
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void deliverEvent(JxfsEvent event) {
        if (event instanceof JxfsOperationCompleteEvent) {
            JxfsOperationCompleteEvent ocEvent = (JxfsOperationCompleteEvent) event;
            for (IJxfsOperationCompleteListener listener : operationCompleteListeners) {
                try {
                    listener.operationCompleteOccurred(ocEvent);
                } catch (RuntimeException ignored) {
                    // Isolate dispatcher thread from listener failures
                }
            }
        } else if (event instanceof JxfsIntermediateEvent) {
            JxfsIntermediateEvent intEvent = (JxfsIntermediateEvent) event;
            for (IJxfsIntermediateListener listener : intermediateListeners) {
                try {
                    listener.intermediateOccurred(intEvent);
                } catch (RuntimeException ignored) {
                    // Isolate dispatcher thread from listener failures
                }
            }
        } else if (event instanceof JxfsStatusEvent) {
            JxfsStatusEvent statusEvent = (JxfsStatusEvent) event;
            for (IJxfsStatusListener listener : statusListeners) {
                try {
                    listener.statusOccurred(statusEvent);
                } catch (RuntimeException ignored) {
                    // Isolate dispatcher thread from listener failures
                }
            }
        }
    }

    /**
     * Returns the Device Control interface type name sent to
     * {@link IJxfsBaseService#registerControl(String, IJxfsEventNotification)}.
     * Subclasses for specific device classes should override this method.
     *
     * @return The control type identifier (defaults to {@code "IJxfsBaseControl"}).
     */
    protected String getDeviceControlType() {
        return IJxfsBaseControl.class.getSimpleName();
    }

    /**
     * Verifies that this control is currently registered with a Device Service.
     *
     * @return The bound {@link IJxfsBaseService}.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_UNREGISTERED} if not registered.
     */
    protected IJxfsBaseService requireRegisteredService() throws JxfsException {
        IJxfsBaseService bound = this.service;
        if (bound == null || this.controlId < IJxfsConst.JXFS_VALID_CONTROLID) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_UNREGISTERED,
                "Device Control is not registered with a Device Service"
            );
        }
        return bound;
    }

    /**
     * Detaches this control from its Device Service without invoking {@code deregisterControl}.
     * Used internally upon {@link IJxfsConst#JXFS_S_SHUTDOWN} or {@link #connectionFailure()}.
     */
    protected void detachService() {
        synchronized (bindingLock) {
            this.service = null;
            this.controlId = -1;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void registerService(IJxfsBaseService myService, JxfsDeviceInformation di) throws JxfsException {
        if (myService == null || di == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Device service and device information must not be null"
            );
        }
        synchronized (bindingLock) {
            if (this.service != null) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_ILLEGAL,
                    "Device Control is already registered with a Device Service"
                );
            }
            int assignedId = myService.registerControl(getDeviceControlType(), this);
            if (assignedId < IJxfsConst.JXFS_VALID_CONTROLID) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_FAILURE,
                    "Device Service returned invalid control ID: " + assignedId
                );
            }
            this.service = myService;
            this.deviceInformation = di;
            this.controlId = assignedId;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deregisterDevice() throws JxfsException {
        IJxfsBaseService bound;
        int id;
        synchronized (bindingLock) {
            bound = requireRegisteredService();
            id = this.controlId;
            bound.deregisterControl(id);
            this.service = null;
            this.controlId = -1;
        }
        shutdown();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int open() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.open(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int close() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.close(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean claim(int timeout) throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        validateTimeout(timeout);
        String uniqueTag = JxfsDeviceManager.getReference().generateUniqueTag();
        return bound.claim(uniqueTag, timeout, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean claim(String tag, int timeout) throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        if (tag == null || tag.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Claim tag must not be null or empty"
            );
        }
        validateTimeout(timeout);
        return bound.claim(tag, timeout, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean release(int timeout) throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        validateTimeout(timeout);
        return bound.release(timeout, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void cancel(int identificationID) throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        bound.cancel(identificationID, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsStatus getStatus() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getStatus(this.controlId);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Not supported in the base layer because {@link IJxfsBaseService} does not yet define a
     * status-selector overload. See {@code SPEC_LEDGER.md}.</p>
     */
    @Override
    public Map getStatus(List list) throws JxfsException {
        requireRegisteredService();
        throw new JxfsException(
            IJxfsConst.JXFS_E_NOT_SUPPORTED,
            "Selector-based getStatus(List) is not yet supported by IJxfsBaseService"
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean addOperationCompleteListener(IJxfsOperationCompleteListener listener) {
        if (listener == null || operationCompleteListeners.contains(listener)) {
            return false;
        }
        return operationCompleteListeners.add(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean removeOperationCompleteListener(IJxfsOperationCompleteListener listener) {
        if (listener == null) {
            return false;
        }
        return operationCompleteListeners.remove(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean addIntermediateListener(IJxfsIntermediateListener listener) {
        if (listener == null || intermediateListeners.contains(listener)) {
            return false;
        }
        return intermediateListeners.add(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean removeIntermediateListener(IJxfsIntermediateListener listener) {
        if (listener == null) {
            return false;
        }
        return intermediateListeners.remove(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean addStatusListener(IJxfsStatusListener listener) {
        if (listener == null || statusListeners.contains(listener)) {
            return false;
        }
        return statusListeners.add(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean removeStatusListener(IJxfsStatusListener listener) {
        if (listener == null) {
            return false;
        }
        return statusListeners.remove(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDeviceName() {
        JxfsDeviceInformation info = this.deviceInformation;
        return (info != null) ? info.getLocalDeviceName() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceControlVersion() {
        return new JxfsVersion(1, 0, 0, 1, 0, "CEN J/XFS Base Device Control");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceServiceVersion() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getDeviceServiceVersion(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceDescription() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getPhysicalDeviceDescription(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceName() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getPhysicalDeviceName(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean updateFirmware() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.updateFirmware(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getFirmwareStatus() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getFirmwareStatus(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceFirmwareVersion() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getDeviceFirmwareVersion(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getRepositoryFirmwareVersion() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getRepositoryFirmwareVersion(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isPowerSaveModeSupported() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.isPowerSaveModeSupported(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int wakeUpFromPowerSave() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.wakeUpFromPowerSave(this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int directIO(int command, JxfsType serializable) throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.directIO(command, serializable, this.controlId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isInterDependentDevice() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.isInterdependentDevice();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Vector<?> getInterDependentDevices() throws JxfsException {
        IJxfsBaseService bound = requireRegisteredService();
        return bound.getInterDependentDevices();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void connectionFailure() {
        detachService();
        eventQueue.add(new JxfsStatusEvent(this, IJxfsConst.JXFS_S_REMOTEFAILURE));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void fireIntermediateEvent(JxfsIntermediateEvent e) throws JxfsException {
        if (e == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Event cannot be null");
        }
        e.setSource(this);
        eventQueue.add(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void fireOperationCompleteEvent(JxfsOperationCompleteEvent e) throws JxfsException {
        if (e == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Event cannot be null");
        }
        e.setSource(this);
        eventQueue.add(e);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Per CEN CWA 16008-1, if {@code e.getStatus() == IJxfsConst.JXFS_S_SHUTDOWN},
     * this control immediately detaches its reference to the Device Service (so subsequent
     * service calls throw {@link IJxfsConst#JXFS_E_UNREGISTERED}) while still propagating
     * the shutdown event to registered application listeners.</p>
     */
    @Override
    public void fireStatusEvent(JxfsStatusEvent e) throws JxfsException {
        if (e == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Event cannot be null");
        }
        if (e.getStatus() == IJxfsConst.JXFS_S_SHUTDOWN) {
            detachService();
        }
        e.setSource(this);
        eventQueue.add(e);
    }

    /**
     * Stops the internal event dispatcher thread after draining any queued events.
     */
    public void shutdown() {
        dispatcherRunning = false;
        dispatcherThread.interrupt();
    }

    /**
     * Returns whether this control is currently registered with a Device Service.
     *
     * @return {@code true} if bound to a Device Service, {@code false} otherwise.
     */
    public boolean isRegistered() {
        return this.service != null && this.controlId >= IJxfsConst.JXFS_VALID_CONTROLID;
    }

    private void validateTimeout(int timeout) throws JxfsException {
        if (timeout < IJxfsConst.JXFS_FOREVER) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Invalid timeout value: " + timeout
            );
        }
    }
}
