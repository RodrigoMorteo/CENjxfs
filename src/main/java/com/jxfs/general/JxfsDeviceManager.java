package com.jxfs.general;

import com.jxfs.control.AbstractJxfsBaseControl;
import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.service.IJxfsBaseService;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code JxfsDeviceManager} is a singleton that manages local J/XFS Device Services,
 * Device Controls, configuration metadata, and the key-value repository in a Java VM.
 * There is exactly one Device Manager per Java VM per CEN CWA 16008-1.
 *
 * <p>In accordance with CEN CWA 16008-1:</p>
 * <ul>
 *   <li>At most one {@link IJxfsBaseService} instance exists per logical device.</li>
 *   <li>Each call to {@link #getDevice(String)} returns a newly instantiated {@link IJxfsBaseControl}
 *       bound to that shared {@link IJxfsBaseService} via {@link IJxfsBaseControl#registerService}.</li>
 * </ul>
 */
public class JxfsDeviceManager {

    private static JxfsDeviceManager instance;

    /** Active (started) Device Services keyed by logical device name. */
    private final ConcurrentHashMap<String, IJxfsBaseService> activeServices = new ConcurrentHashMap<>();

    /** Device Controls created per logical device name, tracked for clean shutdown. */
    private final ConcurrentHashMap<String, List<IJxfsBaseControl>> activeControls = new ConcurrentHashMap<>();

    /** Configured local device metadata keyed by logical device name. */
    private final ConcurrentHashMap<String, JxfsLocalDeviceInformation> deviceInfoMap = new ConcurrentHashMap<>();

    /** Configuration repository for key-value storage. */
    private final ConcurrentHashMap<String, Serializable> repository = new ConcurrentHashMap<>();

    /** Map of key-value change listeners keyed by repository key name. */
    private final ConcurrentHashMap<String, Vector<IJxfsKeyValueChangeListener>> keyValueListeners =
        new ConcurrentHashMap<>();

    /** List of Device Manager status listeners. */
    private final Vector<IJxfsStatusListener> statusListeners = new Vector<>();

    /** Lock guarding service startup/shutdown transitions. */
    private final Object serviceLifecycleLock = new Object();

    /** Workstation name from configuration. */
    private String workstationName = "localhost";

    private final AtomicInteger tagCounter = new AtomicInteger(0);

    /**
     * Private constructor to enforce singleton pattern.
     * Loads configuration from {@link JxfsConfiguration}.
     */
    private JxfsDeviceManager() {
        loadConfiguration();
    }

    /**
     * Returns the singleton reference to the Device Manager.
     * There is exactly one Device Manager in each Java VM.
     *
     * @return The singleton {@code JxfsDeviceManager} instance.
     */
    public static synchronized JxfsDeviceManager getReference() {
        if (instance == null) {
            instance = new JxfsDeviceManager();
        }
        return instance;
    }

    /**
     * Loads workstation and device metadata from {@link JxfsConfiguration}.
     */
    private void loadConfiguration() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        this.workstationName = config.getWorkstationName();

        for (String logicalName : config.getConfiguredDeviceNames()) {
            JxfsLocalDeviceInformation info = config.getLocalDeviceInformation(logicalName);
            if (info != null) {
                deviceInfoMap.put(logicalName, info);
            }
        }
    }

    /**
     * Initializes the Device Manager with the given configuration parameters.
     * Expected format: {@code "RMI,client1,srv(2006),backupsrv(2007)"}.
     *
     * @param configurationParameters Configuration string for the Device Manager.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if parameters are null or empty.
     */
    public void initialize(String configurationParameters) throws JxfsException {
        if (configurationParameters == null || configurationParameters.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Configuration parameters cannot be null or empty"
            );
        }
    }

    /**
     * Returns a {@link Vector} of {@link JxfsDeviceInformation} objects representing devices
     * available to this J/XFS client at the requested discovery level.
     *
     * @param level Discovery scope:
     *              <ul>
     *                <li>{@link IJxfsConst#JXFS_LEVEL_CONFIGURED}: All configured local devices.</li>
     *                <li>{@link IJxfsConst#JXFS_LEVEL_ACTIVE}, {@link IJxfsConst#JXFS_LEVEL_WORKSTATION},
     *                    {@link IJxfsConst#JXFS_LEVEL_ALL}: Currently active (started) local devices
     *                    (remote discovery is not yet implemented).</li>
     *              </ul>
     * @return Vector of {@link JxfsDeviceInformation} objects matching the level.
     */
    public Vector<JxfsDeviceInformation> getDeviceList(int level) {
        Vector<JxfsDeviceInformation> result = new Vector<>();

        switch (level) {
            case IJxfsConst.JXFS_LEVEL_CONFIGURED:
                result.addAll(deviceInfoMap.values());
                break;
            case IJxfsConst.JXFS_LEVEL_ACTIVE:
            case IJxfsConst.JXFS_LEVEL_WORKSTATION:
            case IJxfsConst.JXFS_LEVEL_ALL:
                for (String logicalName : activeServices.keySet()) {
                    JxfsLocalDeviceInformation info = deviceInfoMap.get(logicalName);
                    if (info != null) {
                        result.add(info);
                    }
                }
                break;
            default:
                break;
        }

        return result;
    }

    /**
     * Returns a list of {@link JxfsDeviceInformation} objects for devices whose configured
     * Device Control class is assignable to {@code control_classname}.
     *
     * @param control_classname The desired Device Control class or interface (e.g., {@code IJxfsBaseControl.class}).
     * @param level The discovery level constant from {@link IJxfsConst}.
     * @return Vector of matching {@link JxfsDeviceInformation} objects.
     */
    public Vector<JxfsDeviceInformation> getDeviceListFor(Class<?> control_classname, int level) {
        Vector<JxfsDeviceInformation> result = new Vector<>();
        if (control_classname == null) {
            return result;
        }

        JxfsConfiguration config = JxfsConfiguration.getInstance();
        for (JxfsDeviceInformation info : getDeviceList(level)) {
            String controlClassName = config.getControlClassForDevice(info.getLocalDeviceName());
            if (isControlClassAssignableTo(controlClassName, control_classname)) {
                result.add(info);
            }
        }

        return result;
    }

    /**
     * Requests a Device Control connected to the Device Service identified by {@code logicalName}.
     *
     * <p>If the underlying {@link IJxfsBaseService} is not yet running, it is dynamically
     * instantiated and initialized. Each call creates a new {@link IJxfsBaseControl} instance
     * and binds it to the shared service via {@link IJxfsBaseControl#registerService}.</p>
     *
     * @param logicalName The logical name of the configured device.
     * @return A newly registered {@link IJxfsBaseControl} bound to the device's shared service.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code logicalName} is empty,
     *                       {@link IJxfsConst#JXFS_E_NOSERVICE} if device/service class cannot be loaded,
     *                       {@link IJxfsConst#JXFS_E_NOCONTROL} if control class cannot be loaded, or
     *                       {@link IJxfsConst#JXFS_E_FAILURE} if initialization or registration fails.
     */
    public IJxfsBaseControl getDevice(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Logical name cannot be null or empty"
            );
        }

        JxfsConfiguration config = JxfsConfiguration.getInstance();
        JxfsLocalDeviceInformation localInfo = deviceInfoMap.get(logicalName);
        String serviceClassName = config.getServiceClassForDevice(logicalName);

        if (localInfo == null || serviceClassName == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOSERVICE, "Device not found: " + logicalName);
        }

        IJxfsBaseService service = getOrStartService(logicalName, serviceClassName, localInfo);
        String controlClassName = config.getControlClassForDevice(logicalName);
        IJxfsBaseControl control = instantiateControl(controlClassName);

        try {
            control.registerService(service, localInfo);
        } catch (JxfsException e) {
            shutdownControlIfBase(control);
            throw e;
        } catch (RuntimeException e) {
            shutdownControlIfBase(control);
            throw new JxfsException(
                IJxfsConst.JXFS_E_FAILURE,
                "Failed to register control with service for device: " + logicalName,
                e
            );
        }

        activeControls
            .computeIfAbsent(logicalName, k -> new CopyOnWriteArrayList<>())
            .add(control);

        return control;
    }

    /**
     * Requests a device of the given Device Control class or interface without specifying
     * a logical device name. Returns a control for the first matching configured device.
     *
     * @param control_classname The desired Device Control class or interface.
     * @return A registered {@link IJxfsBaseControl} for the first matching device.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_NOEXIST} if no matching device is configured, or
     *                       {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if {@code control_classname} is null.
     */
    public IJxfsBaseControl getDevice(Class<?> control_classname) throws JxfsException {
        if (deviceInfoMap.isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOEXIST, "No devices configured");
        }
        if (control_classname == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Control class cannot be null"
            );
        }

        JxfsConfiguration config = JxfsConfiguration.getInstance();
        for (String logicalName : deviceInfoMap.keySet()) {
            String controlClassName = config.getControlClassForDevice(logicalName);
            if (isControlClassAssignableTo(controlClassName, control_classname)) {
                return getDevice(logicalName);
            }
        }

        throw new JxfsException(
            IJxfsConst.JXFS_E_NOEXIST,
            "No configured device matches control class: " + control_classname.getName()
        );
    }

    /**
     * Retrieves a value from the repository by key.
     *
     * @param key The key to look up.
     * @return The value associated with the key.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if key is blank, or
     *                       {@link IJxfsConst#JXFS_E_NOEXIST} if the key is not found.
     */
    public Serializable getValueForKey(String key) throws JxfsException {
        if (key == null || key.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Key cannot be null or empty"
            );
        }

        Serializable value = repository.get(key);
        if (value == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOEXIST, "Key not found in repository: " + key);
        }

        return value;
    }

    /**
     * Saves a value in the repository under the given key and notifies registered listeners.
     *
     * @param key The key to store under.
     * @param value The value to store, or {@code null} to remove the key.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if key is blank.
     */
    public void setValueForKey(String key, Serializable value) throws JxfsException {
        if (key == null || key.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Key cannot be null or empty"
            );
        }

        if (value == null) {
            repository.remove(key);
        } else {
            repository.put(key, value);
        }

        Vector<IJxfsKeyValueChangeListener> listeners = keyValueListeners.get(key);
        if (listeners != null) {
            for (IJxfsKeyValueChangeListener listener : listeners) {
                listener.keyValueChangeOccurred(key, value);
            }
        }
    }

    /**
     * Registers a listener for changes to a specific repository key.
     *
     * @param listener The listener to register.
     * @param key The key to monitor.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if either parameter is invalid.
     */
    public void addKeyValueChangeListener(IJxfsKeyValueChangeListener listener, String key) throws JxfsException {
        if (listener == null || key == null || key.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Listener and key must not be null"
            );
        }

        keyValueListeners.computeIfAbsent(key, k -> new Vector<>()).add(listener);
    }

    /**
     * Removes a key-value change listener from all keys.
     *
     * @param listener The listener to remove.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if listener is null, or
     *                       {@link IJxfsConst#JXFS_E_FAILURE} if listener was not registered.
     */
    public void removeKeyValueChangeListener(IJxfsKeyValueChangeListener listener) throws JxfsException {
        if (listener == null) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Listener must not be null"
            );
        }

        boolean removed = false;
        for (Vector<IJxfsKeyValueChangeListener> list : keyValueListeners.values()) {
            if (list.remove(listener)) {
                removed = true;
            }
        }

        if (!removed) {
            throw new JxfsException(IJxfsConst.JXFS_E_FAILURE, "Listener not found for any key");
        }
    }

    /**
     * Returns the version object for this Device Manager.
     *
     * @return The {@link JxfsVersion} object.
     */
    public JxfsVersion getDeviceManagerVersion() {
        return new JxfsVersion(1, 0, 0, 1, 0, "DeviceManager");
    }

    /**
     * Adds a status listener to receive {@link JxfsStatusEvent} notifications from the Device Manager.
     *
     * @param listener The listener to add.
     * @return {@code true} if the listener was added; {@code false} if {@code null}.
     */
    public boolean addStatusListener(IJxfsStatusListener listener) {
        if (listener == null) {
            return false;
        }
        return statusListeners.add(listener);
    }

    /**
     * Removes a status listener from the Device Manager.
     *
     * @param listener The listener to remove.
     * @return {@code true} if the listener was removed; {@code false} otherwise.
     */
    public boolean removeStatusListener(IJxfsStatusListener listener) {
        if (listener == null) {
            return false;
        }
        return statusListeners.remove(listener);
    }

    /**
     * Starts and initializes the Device Service identified by {@code logicalName} if it is
     * not already active. Fires a {@link IJxfsConst#JXFS_S_SERVICE_STARTED} status event
     * to Device Manager status listeners when the service transitions to active.
     *
     * @param logicalName The logical name of the configured device.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if name is blank,
     *                       {@link IJxfsConst#JXFS_E_NOSERVICE} if device/service is not found, or
     *                       {@link IJxfsConst#JXFS_E_FAILURE} if service initialization fails.
     */
    public void start(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Logical name cannot be null or empty"
            );
        }

        JxfsConfiguration config = JxfsConfiguration.getInstance();
        JxfsLocalDeviceInformation localInfo = deviceInfoMap.get(logicalName);
        String serviceClassName = config.getServiceClassForDevice(logicalName);

        if (localInfo == null || serviceClassName == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOSERVICE, "Device not found: " + logicalName);
        }

        getOrStartService(logicalName, serviceClassName, localInfo);
    }

    /**
     * Stops the active Device Service with the given logical name, shutting down the service
     * (which sends {@link IJxfsConst#JXFS_S_SHUTDOWN} to all connected controls) and releasing
     * tracked control dispatcher threads. The device remains configured so it can be restarted
     * with {@link #start(String)}.
     *
     * @param logicalName The logical name of the device.
     * @throws JxfsException with {@link IJxfsConst#JXFS_E_PARAMETER_INVALID} if name is blank.
     */
    public void stop(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_PARAMETER_INVALID,
                "Logical name cannot be null or empty"
            );
        }

        IJxfsBaseService service;
        List<IJxfsBaseControl> controls;
        synchronized (serviceLifecycleLock) {
            service = activeServices.remove(logicalName);
            controls = activeControls.remove(logicalName);
        }

        if (service != null) {
            service.shutdown();
        }
        if (controls != null) {
            for (IJxfsBaseControl control : controls) {
                shutdownControlIfBase(control);
            }
        }
        if (service != null) {
            notifyManagerStatusListeners(IJxfsConst.JXFS_S_SERVICE_STOPPED, logicalName);
        }
    }

    /**
     * Prepares the shutdown of the J/XFS infrastructure.
     * Stops all active local Device Services, clears local registries, and shuts down {@link JxfsLogger}.
     */
    public void shutdown() {
        List<String> runningDevices = new ArrayList<>(activeServices.keySet());
        for (String logicalName : runningDevices) {
            try {
                stop(logicalName);
            } catch (JxfsException ignored) {
                // Best-effort shutdown across all devices
            }
        }

        activeServices.clear();
        activeControls.clear();
        deviceInfoMap.clear();
        JxfsLogger.getInstance().shutdown();
    }

    /**
     * Generates a unique tag for exclusive device claims within the J/XFS environment.
     *
     * @return A unique string tag.
     * @throws JxfsException If tag generation fails.
     */
    public String generateUniqueTag() throws JxfsException {
        long timestamp = System.currentTimeMillis();
        int counter = tagCounter.incrementAndGet();
        return workstationName + "_" + timestamp + "_" + counter;
    }

    /**
     * Retrieves the local device information for the given logical device name.
     *
     * @param logicalDeviceName The unique identifier for the device.
     * @return A {@link JxfsLocalDeviceInformation} object, or {@code null} if not configured.
     */
    public JxfsLocalDeviceInformation getLocalDeviceInformation(String logicalDeviceName) {
        if (logicalDeviceName == null) {
            return null;
        }
        return deviceInfoMap.get(logicalDeviceName);
    }

    /**
     * Returns a set of all configured logical device names.
     *
     * @return Set of configured logical device names.
     */
    public Set<String> getConfiguredDeviceNames() {
        return deviceInfoMap.keySet();
    }

    /**
     * Returns whether the Device Service for {@code logicalName} is currently active (started).
     *
     * @param logicalName The logical device name.
     * @return {@code true} if the Device Service is active; {@code false} otherwise.
     */
    public boolean isDeviceActive(String logicalName) {
        if (logicalName == null) {
            return false;
        }
        return activeServices.containsKey(logicalName);
    }

    private IJxfsBaseService getOrStartService(
            String logicalName,
            String serviceClassName,
            JxfsLocalDeviceInformation localInfo) throws JxfsException {
        IJxfsBaseService existing = activeServices.get(logicalName);
        if (existing != null) {
            return existing;
        }

        boolean started = false;
        IJxfsBaseService service;
        synchronized (serviceLifecycleLock) {
            existing = activeServices.get(logicalName);
            if (existing != null) {
                return existing;
            }
            service = instantiateService(serviceClassName);
            try {
                service.initialize(localInfo);
            } catch (JxfsException e) {
                throw e;
            } catch (RuntimeException e) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_FAILURE,
                    "Failed to initialize Device Service: " + serviceClassName,
                    e
                );
            }
            activeServices.put(logicalName, service);
            started = true;
        }

        if (started) {
            notifyManagerStatusListeners(IJxfsConst.JXFS_S_SERVICE_STARTED, logicalName);
        }
        return service;
    }

    private IJxfsBaseService instantiateService(String serviceClassName) throws JxfsException {
        try {
            Class<?> clazz = Class.forName(serviceClassName);
            if (!IJxfsBaseService.class.isAssignableFrom(clazz)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_NOSERVICE,
                    "Configured class does not implement IJxfsBaseService: " + serviceClassName
                );
            }
            return (IJxfsBaseService) clazz.getDeclaredConstructor().newInstance();
        } catch (JxfsException e) {
            throw e;
        } catch (ClassNotFoundException e) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_NOSERVICE,
                "Device Service class not found: " + serviceClassName,
                e
            );
        } catch (Exception e) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_FAILURE,
                "Failed to instantiate Device Service: " + serviceClassName,
                e
            );
        }
    }

    private IJxfsBaseControl instantiateControl(String controlClassName) throws JxfsException {
        if (controlClassName == null || controlClassName.trim().isEmpty()) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_NOCONTROL,
                "Device Control class name cannot be null or empty"
            );
        }
        try {
            Class<?> clazz = Class.forName(controlClassName);
            if (!IJxfsBaseControl.class.isAssignableFrom(clazz)) {
                throw new JxfsException(
                    IJxfsConst.JXFS_E_NOCONTROL,
                    "Configured class does not implement IJxfsBaseControl: " + controlClassName
                );
            }
            return (IJxfsBaseControl) clazz.getDeclaredConstructor().newInstance();
        } catch (JxfsException e) {
            throw e;
        } catch (ClassNotFoundException e) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_NOCONTROL,
                "Device Control class not found: " + controlClassName,
                e
            );
        } catch (Exception e) {
            throw new JxfsException(
                IJxfsConst.JXFS_E_FAILURE,
                "Failed to instantiate Device Control: " + controlClassName,
                e
            );
        }
    }

    private boolean isControlClassAssignableTo(String controlClassName, Class<?> targetClass) {
        if (controlClassName == null || targetClass == null) {
            return false;
        }
        try {
            Class<?> configuredClass = Class.forName(controlClassName);
            return targetClass.isAssignableFrom(configuredClass);
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private void shutdownControlIfBase(IJxfsBaseControl control) {
        if (control instanceof AbstractJxfsBaseControl) {
            ((AbstractJxfsBaseControl) control).shutdown();
        }
    }

    private void notifyManagerStatusListeners(int statusCode, String logicalName) {
        List<IJxfsStatusListener> snapshot = new ArrayList<>(statusListeners);
        for (IJxfsStatusListener listener : snapshot) {
            try {
                listener.statusOccurred(
                    new JxfsStatusEvent(this, statusCode, new JxfsBasicType(logicalName))
                );
            } catch (RuntimeException ignored) {
                // Isolate Device Manager from failing status listeners
            }
        }
    }
}
