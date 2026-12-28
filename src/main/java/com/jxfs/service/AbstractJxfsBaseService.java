package com.jxfs.service;

import com.jxfs.events.IJxfsEventNotification;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsIntermediateEvent;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsLocalDeviceInformation;
import com.jxfs.general.JxfsStatus;
import com.jxfs.general.JxfsType;
import com.jxfs.general.JxfsVersion;

import java.util.Map;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base implementation of {@link IJxfsBaseService} providing standard J/XFS Device Service
 * lifecycle management, control registration, state tracking, and event callback helpers
 * per CEN CWA 16008-1 (Base Architecture).
 *
 * <p>Device-specific services should extend this class and override {@link #onOpen()},
 * {@link #onClose()}, {@link #onShutdown()}, and device metadata or operation methods as needed.</p>
 */
public abstract class AbstractJxfsBaseService implements IJxfsBaseService {

    /**
     * Coarse lifecycle states of the Device Service.
     */
    protected enum ServiceState {
        UNINITIALIZED,
        INITIALIZED,
        OPENED,
        CLAIMED
    }

    /** Current coarse lifecycle state of this service. */
    protected volatile ServiceState state = ServiceState.UNINITIALIZED;

    /** The control ID currently holding an exclusive claim, or {@code -1} if unclaimed. */
    protected volatile int claimedControlId = -1;

    /** The claim tag associated with the active claim, or {@code null} if unclaimed. */
    protected volatile String claimedTag = null;

    /** Local device configuration supplied by the Device Manager during {@link #initialize}. */
    protected volatile JxfsLocalDeviceInformation deviceInfo;

    /** Current status snapshot maintained by this service. */
    protected final JxfsStatus status = new JxfsStatus();

    /** Synchronization lock for atomic state transitions (open/close/claim/release/deregister). */
    protected final Object stateLock = new Object();

    private final Map<Integer, IJxfsEventNotification> registeredControls = new ConcurrentHashMap<>();
    private final Map<Integer, String> registeredControlTypes = new ConcurrentHashMap<>();
    private final Set<Integer> openedControls = ConcurrentHashMap.newKeySet();
    private final AtomicInteger nextControlId = new AtomicInteger(IJxfsConst.JXFS_VALID_CONTROLID);
    private final AtomicInteger nextIdentificationId = new AtomicInteger(1);

    /**
     * Initializes this Device Service with its local configuration metadata.
     *
     * @param your_info Local device information provided by the Device Manager.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code your_info} is {@code null}.
     */
    @Override
    public void initialize(JxfsLocalDeviceInformation your_info) throws JxfsException {
        if (your_info == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "JxfsLocalDeviceInformation cannot be null"
            );
        }
        synchronized (stateLock) {
            this.deviceInfo = your_info;
            this.state = ServiceState.INITIALIZED;
            this.status.setProperty("open", false);
            this.status.setProperty("claimed", false);
            this.status.setProperty("claimPending", false);
            this.status.setProperty("busy", false);
        }
    }

    /**
     * Registers a Device Control with this Device Service for command routing and event callbacks.
     *
     * @param device_control_type The Device Control interface or type name (e.g., {@code "IJxfsBaseControl"}).
     * @param callbacks_implementing_control Callback target on the Device Control (or communication object).
     * @return A unique control identifier greater than or equal to {@link IJxfsConst#JXFS_VALID_CONTROLID}.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if arguments are invalid, or
     *                       {@link IJxfsConst#JXFS_E_EXISTS} if the callback is already registered.
     */
    @Override
    public int registerControl(
            String device_control_type,
            IJxfsEventNotification callbacks_implementing_control) throws JxfsException {
        ensureInitialized();
        if (device_control_type == null || device_control_type.trim().isEmpty()
                || callbacks_implementing_control == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Control type and callback handler must not be null or empty"
            );
        }
        synchronized (stateLock) {
            for (IJxfsEventNotification existing : registeredControls.values()) {
                if (existing == callbacks_implementing_control) {
                    throw new JxfsException(
                        IJxfsConst.JXFS_E_EXISTS,
                        "Control callback is already registered with this service"
                    );
                }
            }
            int controlId = nextControlId.getAndIncrement();
            registeredControls.put(controlId, callbacks_implementing_control);
            registeredControlTypes.put(controlId, device_control_type);
            return controlId;
        }
    }

    /**
     * Deregisters a previously registered Device Control from this Device Service.
     *
     * @param control_id The control identifier returned by {@link #registerControl}.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_UNREGISTERED} if {@code control_id} is not registered, or
     *                       {@link IJxfsConst#JXFS_E_OPEN} if the control has not closed the device yet.
     */
    @Override
    public void deregisterControl(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_OPEN,
                    "Cannot deregister control while device is still open"
                );
            }
            registeredControls.remove(control_id);
            registeredControlTypes.remove(control_id);
        }
    }

    /**
     * Opens the device for the specified Device Control and delivers a
     * {@link JxfsOperationCompleteEvent} with {@link IJxfsConst#JXFS_O_OPEN}.
     *
     * @param control_id The registered control identifier.
     * @return The unique identification ID for this asynchronous open operation.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_UNREGISTERED} if control is not registered, or
     *                       {@link IJxfsConst#JXFS_E_OPEN} if already opened by this control.
     */
    @Override
    public int open(int control_id) throws JxfsException {
        ensureInitialized();
        int identificationId;
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_OPEN,
                    "Device is already opened by control " + control_id
                );
            }
            boolean firstOpen = openedControls.isEmpty();
            if (firstOpen) {
                onOpen();
            }
            openedControls.add(control_id);
            status.setProperty("open", true);
            if (state == ServiceState.INITIALIZED) {
                state = ServiceState.OPENED;
            }
            identificationId = nextIdentificationId();
        }
        notifyOperationComplete(
            control_id,
            new JxfsOperationCompleteEvent(
                this,
                IJxfsConst.JXFS_O_OPEN,
                identificationId,
                IJxfsConst.JXFS_RC_SUCCESSFUL
            )
        );
        return identificationId;
    }

    /**
     * Closes the device for the specified Device Control and delivers a
     * {@link JxfsOperationCompleteEvent} with {@link IJxfsConst#JXFS_O_CLOSE}.
     * If this was the last open control, invokes {@link #onClose()} and marks the device closed.
     *
     * @param control_id The registered control identifier.
     * @return The unique identification ID for this asynchronous close operation.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_UNREGISTERED} if control is not registered,
     *                       {@link IJxfsConst#JXFS_E_CLOSED} if not opened by this control, or
     *                       {@link IJxfsConst#JXFS_E_CLAIMED} if still claimed by this control.
     */
    @Override
    public int close(int control_id) throws JxfsException {
        ensureInitialized();
        int identificationId;
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (!openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLOSED,
                    "Device is not opened by control " + control_id
                );
            }
            if (claimedControlId == control_id) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLAIMED,
                    "Device must be released before closing"
                );
            }
            openedControls.remove(control_id);
            if (openedControls.isEmpty()) {
                onClose();
                status.setProperty("open", false);
                state = ServiceState.INITIALIZED;
            }
            identificationId = nextIdentificationId();
        }
        notifyOperationComplete(
            control_id,
            new JxfsOperationCompleteEvent(
                this,
                IJxfsConst.JXFS_O_CLOSE,
                identificationId,
                IJxfsConst.JXFS_RC_SUCCESSFUL
            )
        );
        return identificationId;
    }

    /**
     * Deprecated single-parameter claim variant. Delegates to {@link #claim(String, int, int)}
     * with a {@code null} tag.
     *
     * @param timeout Timeout in milliseconds, or {@link IJxfsConst#JXFS_FOREVER}.
     * @param control_id The registered control identifier.
     * @return {@code true} if the claim was granted; {@code false} if claimed by another control.
     * @throws JxfsException on invalid state or parameters.
     */
    @Override
    @Deprecated
    public boolean claim(int timeout, int control_id) throws JxfsException {
        return claim(null, timeout, control_id);
    }

    /**
     * Attempts to gain exclusive access to the device for the calling control.
     *
     * <p>In this local base implementation, claim requests are evaluated immediately without
     * blocking/queuing if another control already holds the claim (returning {@code false}).</p>
     *
     * @param tag Unique tag identifying the claim group, or {@code null}.
     * @param timeout Timeout in milliseconds ({@code >= 0}) or {@link IJxfsConst#JXFS_FOREVER} ({@code -1}).
     * @param control_id The registered control identifier.
     * @return {@code true} if the claim succeeded; {@code false} if another control already holds the claim.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_UNREGISTERED} if control is not registered,
     *                       {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code timeout < -1},
     *                       {@link IJxfsConst#JXFS_E_CLOSED} if control has not opened the device, or
     *                       {@link IJxfsConst#JXFS_E_CLAIMED} if already claimed by this control.
     */
    @Override
    public boolean claim(String tag, int timeout, int control_id) throws JxfsException {
        ensureInitialized();
        validateTimeout(timeout);
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (!openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLOSED,
                    "Device must be opened before claiming"
                );
            }
            if (claimedControlId == control_id) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLAIMED,
                    "Device is already claimed by control " + control_id
                );
            }
            if (claimedControlId != -1) {
                return false;
            }
            claimedControlId = control_id;
            claimedTag = tag;
            state = ServiceState.CLAIMED;
            status.setProperty("claimed", true);
        }
        broadcastStatus(IJxfsConst.JXFS_S_CLAIMED, null);
        return true;
    }

    /**
     * Releases exclusive access held by the calling control.
     *
     * @param timeout Timeout in milliseconds ({@code >= 0}) or {@link IJxfsConst#JXFS_FOREVER} ({@code -1}).
     * @param control_id The registered control identifier.
     * @return {@code true} if the release succeeded.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if not initialized,
     *                       {@link IJxfsConst#JXFS_E_UNREGISTERED} if control is not registered,
     *                       {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code timeout < -1},
     *                       {@link IJxfsConst#JXFS_E_CLOSED} if control has not opened the device, or
     *                       {@link IJxfsConst#JXFS_E_NOTCLAIMED} if this control does not hold the claim.
     */
    @Override
    public boolean release(int timeout, int control_id) throws JxfsException {
        ensureInitialized();
        validateTimeout(timeout);
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (!openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLOSED,
                    "Device is closed for control " + control_id
                );
            }
            if (claimedControlId != control_id) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_NOTCLAIMED,
                    "Device is not claimed by control " + control_id
                );
            }
            claimedControlId = -1;
            claimedTag = null;
            state = openedControls.isEmpty() ? ServiceState.INITIALIZED : ServiceState.OPENED;
            status.setProperty("claimed", false);
        }
        broadcastStatus(IJxfsConst.JXFS_S_RELEASED, null);
        return true;
    }

    /**
     * Attempts to cancel an active asynchronous operation.
     * Default base implementation throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED}.
     *
     * @param identificationID The operation identification ID.
     * @param control_id The registered control identifier.
     * @throws JxfsException if not initialized, unregistered, closed, or unsupported.
     */
    @Override
    public void cancel(int identificationID, int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            if (!openedControls.contains(control_id)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLOSED,
                    "Device is closed for control " + control_id
                );
            }
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Returns a copy of the current {@link JxfsStatus} snapshot. May be called before {@link #open(int)}.
     *
     * @param control_id The registered control identifier.
     * @return A defensive copy of the current {@link JxfsStatus}.
     * @throws JxfsException if not initialized or control is unregistered.
     */
    @Override
    public JxfsStatus getStatus(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            return (JxfsStatus) status.copy();
        }
    }

    /**
     * Returns the version information of this Device Service.
     *
     * @param control_id The registered control identifier.
     * @return The {@link JxfsVersion} of this service.
     * @throws JxfsException if not initialized or control is unregistered.
     */
    @Override
    public JxfsVersion getDeviceServiceVersion(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
        }
        return new JxfsVersion(1, 0, 0, 1, 0, getClass().getSimpleName());
    }

    /**
     * Returns the physical device description.
     *
     * @param control_id The registered control identifier.
     * @return Physical device description string.
     * @throws JxfsException if not initialized, unregistered, or closed.
     */
    @Override
    public String getPhysicalDeviceDescription(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            return deviceInfo != null && deviceInfo.getDescription() != null
                ? deviceInfo.getDescription()
                : "";
        }
    }

    /**
     * Returns the physical device name.
     *
     * @param control_id The registered control identifier.
     * @return Physical device name string.
     * @throws JxfsException if not initialized, unregistered, or closed.
     */
    @Override
    public String getPhysicalDeviceName(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            return deviceInfo != null && deviceInfo.getLocalDeviceName() != null
                ? deviceInfo.getLocalDeviceName()
                : "";
        }
    }

    /**
     * Triggers a firmware update (unsupported by default).
     *
     * @param control_id The registered control identifier.
     * @return {@code true} if started.
     * @throws JxfsException always throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED} by default.
     */
    @Override
    public boolean updateFirmware(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Checks firmware status against the repository (returns {@link IJxfsConst#NO_SUPPORT} by default).
     *
     * @param control_id The registered control identifier.
     * @return Firmware status constant.
     * @throws JxfsException if not initialized, unregistered, or closed.
     */
    @Override
    public int getFirmwareStatus(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        return IJxfsConst.NO_SUPPORT;
    }

    /**
     * Returns the loaded firmware version (unsupported by default).
     *
     * @param control_id The registered control identifier.
     * @return Loaded firmware {@link JxfsVersion}.
     * @throws JxfsException always throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED} by default.
     */
    @Override
    public JxfsVersion getDeviceFirmwareVersion(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Returns the available repository firmware version (unsupported by default).
     *
     * @param control_id The registered control identifier.
     * @return Repository firmware {@link JxfsVersion}.
     * @throws JxfsException always throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED} by default.
     */
    @Override
    public JxfsVersion getRepositoryFirmwareVersion(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Indicates whether power save mode is supported ({@code false} by default).
     *
     * @param control_id The registered control identifier.
     * @return {@code false} by default.
     * @throws JxfsException if not initialized, unregistered, or closed.
     */
    @Override
    public boolean isPowerSaveModeSupported(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        return false;
    }

    /**
     * Requests wakeup from power save mode (unsupported by default).
     *
     * @param control_id The registered control identifier.
     * @return Average wakeup time in seconds, or {@code -1}.
     * @throws JxfsException always throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED} by default.
     */
    @Override
    public int wakeUpFromPowerSave(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Executes a vendor-specific Direct I/O command (unsupported by default).
     *
     * @param command Vendor command code.
     * @param serializable Command payload.
     * @param control_id The registered control identifier.
     * @return Identification ID or synchronous result.
     * @throws JxfsException always throws {@link IJxfsConst#JXFS_E_NOT_SUPPORTED} by default.
     */
    @Override
    public int directIO(int command, JxfsType serializable, int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            if (claimedControlId != -1 && claimedControlId != control_id) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_CLAIMED,
                    "Device is currently claimed by another control"
                );
            }
        }
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    /**
     * Handles an abrupt connection loss to a Device Control by releasing, closing,
     * and deregistering on behalf of that control without throwing exceptions.
     *
     * @param control_id The identifier of the disconnected control.
     */
    @Override
    public void connectionFailure(int control_id) {
        boolean released = false;
        synchronized (stateLock) {
            if (!registeredControls.containsKey(control_id)) {
                return;
            }
            if (claimedControlId == control_id) {
                claimedControlId = -1;
                claimedTag = null;
                status.setProperty("claimed", false);
                released = true;
            }
            if (openedControls.remove(control_id) && openedControls.isEmpty()) {
                try {
                    onClose();
                } catch (JxfsException ignored) {
                    // Best-effort cleanup during connection failure
                }
                status.setProperty("open", false);
                state = ServiceState.INITIALIZED;
            } else if (released && !openedControls.isEmpty()) {
                state = ServiceState.OPENED;
            }
            registeredControls.remove(control_id);
            registeredControlTypes.remove(control_id);
        }
        if (released) {
            broadcastStatus(IJxfsConst.JXFS_S_RELEASED, null);
        }
    }

    /**
     * Shuts down this Device Service, releases hardware resources via {@link #onShutdown()},
     * broadcasts {@link IJxfsConst#JXFS_S_SHUTDOWN} to all registered Device Controls,
     * and resets internal state.
     *
     * @throws JxfsException only if a remote notification error occurs (never thrown locally).
     */
    @Override
    public void shutdown() throws JxfsException {
        Map<Integer, IJxfsEventNotification> controlsToNotify;
        synchronized (stateLock) {
            controlsToNotify = new ConcurrentHashMap<>(registeredControls);
            onShutdown();
            registeredControls.clear();
            registeredControlTypes.clear();
            openedControls.clear();
            claimedControlId = -1;
            claimedTag = null;
            status.setProperty("open", false);
            status.setProperty("claimed", false);
            status.setProperty("claimPending", false);
            status.setProperty("busy", false);
            state = ServiceState.UNINITIALIZED;
        }
        for (IJxfsEventNotification callback : controlsToNotify.values()) {
            try {
                callback.fireStatusEvent(new JxfsStatusEvent(this, IJxfsConst.JXFS_S_SHUTDOWN));
            } catch (JxfsException | RuntimeException ignored) {
                // Guarantee shutdown notifies remaining controls without failing
            }
        }
    }

    /**
     * Indicates whether this device is part of an interdependent device ({@code false} by default).
     *
     * @return {@code false} by default.
     * @throws JxfsException if not initialized.
     */
    @Override
    public boolean isInterdependentDevice() throws JxfsException {
        ensureInitialized();
        return false;
    }

    /**
     * Returns the logical names of interdependent component devices.
     * Throws {@link IJxfsConst#JXFS_E_ILLEGAL} by default since this device is not interdependent.
     *
     * @return Vector of logical names.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_ILLEGAL} by default.
     */
    @Override
    public Vector getInterDependentDevices() throws JxfsException {
        ensureInitialized();
        throw new JxfsException(
            IJxfsConst.JXFS_E_ILLEGAL,
            "Device is not part of an interdependent device"
        );
    }

    /**
     * Hook invoked when the first Device Control opens this service.
     * Subclasses may override this to open underlying hardware or simulator resources.
     *
     * @throws JxfsException if opening the underlying device fails.
     */
    protected void onOpen() throws JxfsException {
        // Default no-op for subclasses
    }

    /**
     * Hook invoked when the last open Device Control closes this service.
     * Subclasses may override this to release underlying hardware or simulator resources.
     *
     * @throws JxfsException if closing the underlying device fails.
     */
    protected void onClose() throws JxfsException {
        // Default no-op for subclasses
    }

    /**
     * Hook invoked during {@link #shutdown()} before notifying controls and clearing state.
     * Subclasses should override this to terminate any background work without blocking.
     */
    protected void onShutdown() {
        // Default no-op for subclasses
    }

    /**
     * Generates the next unique asynchronous operation identification ID.
     *
     * @return A positive unique identification ID.
     */
    protected int nextIdentificationId() {
        return nextIdentificationId.getAndIncrement();
    }

    /**
     * Delivers a {@link JxfsOperationCompleteEvent} to the specified registered Device Control.
     *
     * @param controlId Target control identifier.
     * @param event The operation complete event to deliver.
     */
    protected void notifyOperationComplete(int controlId, JxfsOperationCompleteEvent event) {
        IJxfsEventNotification callback = registeredControls.get(controlId);
        if (callback != null && event != null) {
            try {
                callback.fireOperationCompleteEvent(event);
            } catch (JxfsException | RuntimeException ignored) {
                // Delivery failures should not crash service state transitions
            }
        }
    }

    /**
     * Delivers a {@link JxfsIntermediateEvent} to the specified registered Device Control.
     *
     * @param controlId Target control identifier.
     * @param event The intermediate event to deliver.
     */
    protected void notifyIntermediate(int controlId, JxfsIntermediateEvent event) {
        IJxfsEventNotification callback = registeredControls.get(controlId);
        if (callback != null && event != null) {
            try {
                callback.fireIntermediateEvent(event);
            } catch (JxfsException | RuntimeException ignored) {
                // Delivery failures should not crash service state transitions
            }
        }
    }

    /**
     * Broadcasts a {@link JxfsStatusEvent} to all currently registered Device Controls.
     * Creates a fresh event instance per control so controls can safely replace {@code source}
     * without mutating a shared event across threads.
     *
     * @param statusCode Status constant from {@link IJxfsConst}.
     * @param details Optional details payload (may be {@code null}).
     */
    protected void broadcastStatus(int statusCode, JxfsType details) {
        for (IJxfsEventNotification callback : registeredControls.values()) {
            try {
                JxfsType detailsCopy = (details != null) ? details.copy() : null;
                callback.fireStatusEvent(new JxfsStatusEvent(this, statusCode, detailsCopy));
            } catch (JxfsException | RuntimeException ignored) {
                // Continue notifying remaining registered controls
            }
        }
    }

    /**
     * Returns the number of currently registered Device Controls.
     *
     * @return Registered control count.
     */
    protected int getRegisteredControlCount() {
        return registeredControls.size();
    }

    /**
     * Ensures that {@link #initialize(JxfsLocalDeviceInformation)} has been called successfully.
     *
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_FAILURE} if uninitialized.
     */
    protected void ensureInitialized() throws JxfsException {
        if (state == ServiceState.UNINITIALIZED) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_FAILURE,
                "Device service has not been initialized"
            );
        }
    }

    /**
     * Ensures that the given {@code control_id} is currently registered with this service.
     *
     * @param controlId Control identifier to check.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_UNREGISTERED} if not registered.
     */
    protected void ensureRegistered(int controlId) throws JxfsException {
        if (!registeredControls.containsKey(controlId)) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_UNREGISTERED,
                "Control ID is not registered: " + controlId
            );
        }
    }

    /**
     * Ensures that the given {@code control_id} has opened this service.
     *
     * @param controlId Control identifier to check.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_CLOSED} if not opened by this control.
     */
    protected void ensureOpened(int controlId) throws JxfsException {
        if (!openedControls.contains(controlId)) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_CLOSED,
                "Device is not opened by control " + controlId
            );
        }
    }

    /**
     * Validates a timeout parameter per CEN CWA 16008-1.
     *
     * @param timeout Timeout in milliseconds, or {@link IJxfsConst#JXFS_FOREVER} ({@code -1}).
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code timeout < -1}.
     */
    protected void validateTimeout(int timeout) throws JxfsException {
        if (timeout < IJxfsConst.JXFS_FOREVER) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Invalid timeout value: " + timeout
            );
        }
    }
}
