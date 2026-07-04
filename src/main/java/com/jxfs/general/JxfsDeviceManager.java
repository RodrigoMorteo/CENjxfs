package com.jxfs.general;

import java.io.Serializable;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsException;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsVersion;

/**
 * JxfsDeviceManager is a singleton that manages device requests in a Java VM.
 * There is exactly one DM in each Java VM.
 */
public class JxfsDeviceManager {
    
    private static JxfsDeviceManager instance;
    
    /**
     * Storage for device controls. Key: logical device name, Value: DeviceControl instance.
     */
    private final ConcurrentHashMap<String, IJxfsBaseControl> deviceControls = new ConcurrentHashMap<>();
    
    /**
     * Storage for device information. Key: logical device name, Value: JxfsLocalDeviceInformation.
     */
    private final ConcurrentHashMap<String, JxfsLocalDeviceInformation> deviceInfoMap = new ConcurrentHashMap<>();
    
    /**
     * Configuration repository for key-value storage.
     */
    private final ConcurrentHashMap<String, Serializable> repository = new ConcurrentHashMap<>();
    
    /**
     * Map of key-value change listeners. Key: key name, Value: list of listeners.
     */
    private final ConcurrentHashMap<String, Vector<IJxfsKeyValueChangeListener>> keyValueListeners = new ConcurrentHashMap<>();
    
    /**
     * List of status listeners.
     */
    private final Vector<IJxfsStatusListener> statusListeners = new Vector<>();
    
    /**
     * Workstation name from configuration.
     */
    private String workstationName = "localhost";
    
    /**
     * Private constructor to ensure singleton pattern.
     * Loads configuration from JxfsConfiguration.
     */
    private JxfsDeviceManager() {
        loadConfiguration();
    }
    
    /**
     * Returns the singleton reference to the Device Manager.
     * There is exactly one DM in each Java VM.
     * 
     * @return The singleton JxfsDeviceManager instance.
     */
    public static synchronized JxfsDeviceManager getReference() {
        if (instance == null) {
            instance = new JxfsDeviceManager();
        }
        return instance;
    }
    
    /**
     * Loads workstation configuration from JxfsConfiguration.
     */
    private void loadConfiguration() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        this.workstationName = config.getWorkstationName();
        
        // Pre-populate device info from configuration
        for (String logicalName : config.getConfiguredDeviceNames()) {
            JxfsLocalDeviceInformation info = config.getLocalDeviceInformation(logicalName);
            if (info != null) {
                deviceInfoMap.put(logicalName, info);
            }
        }
    }
    
    /**
     * Initializes the Device Manager with the given configuration parameters.
     * Expected format: "RMI,client1,srv(2006),backupsrv(2007)"
     * 
     * @param configurationParameters Configuration string for the DM.
     * @throws JxfsException If initialization fails.
     */
    public void initialize(String configurationParameters) throws JxfsException {
        // Parse configuration parameters
        if (configurationParameters == null || configurationParameters.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Configuration parameters cannot be null or empty");
        }
        
        // For MVP, we just acknowledge the configuration and proceed
        // In a full implementation, this would parse and apply the configuration
        System.out.println("Device Manager initialized with parameters: " + configurationParameters);
    }
    
    /**
     * Returns a Vector of JxfsDeviceInformation objects representing devices available to this J/XFS client.
     * 
     * @param level The level of devices to return:
     *              JXFS_LEVEL_ACTIVE: Active devices in the same process.
     *              JXFS_LEVEL_CONFIGURED: Configured devices in the same process.
     *              JXFS_LEVEL_WORKSTATION: Active devices on this workstation.
     *              JXFS_LEVEL_ALL: Active devices on any workstation.
     * @return Vector of JxfsDeviceInformation objects.
     */
    public Vector<JxfsDeviceInformation> getDeviceList(int level) {
        Vector<JxfsDeviceInformation> result = new Vector<>();
        
        switch (level) {
            case IJxfsConst.JXFS_LEVEL_ACTIVE:
            case IJxfsConst.JXFS_LEVEL_CONFIGURED:
            case IJxfsConst.JXFS_LEVEL_WORKSTATION:
            case IJxfsConst.JXFS_LEVEL_ALL:
                // Return all configured devices
                result.addAll(deviceInfoMap.values());
                break;
            default:
                // Unknown level, return empty
                break;
        }
        
        return result;
    }
    
    /**
     * Returns a list of JxfsDeviceInformation objects for devices of the given type.
     * 
     * @param control_classname The control class name (e.g., JxfsTIOControl.class).
     * @param level The level of devices to return.
     * @return Vector of JxfsDeviceInformation objects.
     */
    public Vector<JxfsDeviceInformation> getDeviceListFor(Class<?> control_classname, int level) {
        Vector<JxfsDeviceInformation> result = new Vector<>();
        
        // For MVP, we return all devices of the specified type
        // In a full implementation, this would filter by device type
        for (JxfsDeviceInformation info : deviceInfoMap.values()) {
            // Check if the device's control class matches or extends the given class
            // For now, we just return all devices as a mock implementation
            result.add(info);
        }
        
        return result;
    }
    
    /**
     * Requests a device by its logical name.
     * 
     * @param logicalName The logical name of the device.
     * @return The Device Control for the requested device.
     * @throws JxfsException If the device is unknown or cannot be initialized.
     */
    public IJxfsBaseControl getDevice(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Logical name cannot be null or empty");
        }
        
        // Check if we already have this device control
        IJxfsBaseControl existingControl = deviceControls.get(logicalName);
        if (existingControl != null) {
            return existingControl;
        }
        
        // Get configuration for this device
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        String serviceClass = config.getServiceClassForDevice(logicalName);
        
        if (serviceClass == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOSERVICE, "Device not found: " + logicalName);
        }
        
        // Create a new device control (mock implementation for MVP)
        // In a full implementation, this would instantiate the actual service
        JxfsMockDeviceControl control = new JxfsMockDeviceControl(logicalName);
        
        // Store the control for future requests
        deviceControls.put(logicalName, control);
        
        return control;
    }
    
    /**
     * Requests a device of the given type without specifying a concrete name.
     * Returns the default device of this type or the first such device found.
     * 
     * @param control_classname The control class name.
     * @return The Device Control for the default device.
     * @throws JxfsException If no device of this type is available.
     */
    public IJxfsBaseControl getDevice(Class<?> control_classname) throws JxfsException {
        // For MVP, return the first configured device
        if (deviceInfoMap.isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOEXIST, "No devices configured");
        }
        
        String firstDevice = deviceInfoMap.keySet().iterator().next();
        return getDevice(firstDevice);
    }
    
    /**
     * Retrieves a value from the repository by key.
     * 
     * @param key The key to look up.
     * @return The value associated with the key.
     * @throws JxfsException If the key is not found.
     */
    public Serializable getValueForKey(String key) throws JxfsException {
        if (key == null || key.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Key cannot be null or empty");
        }
        
        Serializable value = repository.get(key);
        if (value == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOEXIST, "Key not found in repository: " + key);
        }
        
        return value;
    }
    
    /**
     * Saves a value in the repository under the given key.
     * 
     * @param key The key to store under.
     * @param value The value to store. If null, the key is removed.
     * @throws JxfsException If the key is invalid.
     */
    public void setValueForKey(String key, Serializable value) throws JxfsException {
        if (key == null || key.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Key cannot be null or empty");
        }
        
        if (value == null) {
            repository.remove(key);
        } else {
            repository.put(key, value);
        }
        
        // Notify listeners
        Vector<IJxfsKeyValueChangeListener> listeners = keyValueListeners.get(key);
        if (listeners != null) {
            for (IJxfsKeyValueChangeListener listener : listeners) {
                listener.keyValueChangeOccurred(key, value);
            }
        }
    }
    
    /**
     * Registers a listener for changes to a specific key.
     * 
     * @param listener The listener to register.
     * @param key The key to monitor.
     * @throws JxfsException If either parameter is null.
     */
    public void addKeyValueChangeListener(IJxfsKeyValueChangeListener listener, String key) throws JxfsException {
        if (listener == null || key == null || key.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Listener and key must not be null");
        }
        
        keyValueListeners.computeIfAbsent(key, k -> new Vector<>()).add(listener);
    }
    
    /**
     * Removes a listener from the listening list.
     * 
     * @param listener The listener to remove.
     * @throws JxfsException If the listener is not found.
     */
    public void removeKeyValueChangeListener(IJxfsKeyValueChangeListener listener) throws JxfsException {
        if (listener == null) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Listener must not be null");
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
     * @return The JxfsVersion object.
     */
    public JxfsVersion getDeviceManagerVersion() {
        return new JxfsVersion(1, 0, 0, 1, 0, "DeviceManager");
    }
    
    /**
     * Adds a status listener to receive JxfsStatusEvents from the DeviceManager.
     * 
     * @param listener The listener to add.
     * @return true if the listener was successfully added.
     */
    public boolean addStatusListener(IJxfsStatusListener listener) {
        if (listener == null) {
            return false;
        }
        return statusListeners.add(listener);
    }
    
    /**
     * Removes a status listener from the listening list.
     * 
     * @param listener The listener to remove.
     * @return true if the listener was successfully removed.
     */
    public boolean removeStatusListener(IJxfsStatusListener listener) {
        if (listener == null) {
            return false;
        }
        return statusListeners.remove(listener);
    }
    
    /**
     * Starts the Device Service identified by the given name.
     * 
     * @param logicalName The logical name of the device.
     * @throws JxfsException If the device is not found or cannot be started.
     */
    public void start(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Logical name cannot be null or empty");
        }
        
        // For MVP, just acknowledge the start
        System.out.println("Starting device: " + logicalName);
    }
    
    /**
     * Stops the device with the given name.
     * 
     * @param logicalName The logical name of the device.
     * @throws JxfsException If the device is not found or cannot be stopped.
     */
    public void stop(String logicalName) throws JxfsException {
        if (logicalName == null || logicalName.trim().isEmpty()) {
            throw new JxfsException(IJxfsConst.JXFS_E_PARAMETER_INVALID, "Logical name cannot be null or empty");
        }
        
        // For MVP, just acknowledge the stop
        System.out.println("Stopping device: " + logicalName);
        
        // Clean up both the device control and device info
        deviceControls.remove(logicalName);
        deviceInfoMap.remove(logicalName);
    }
    
    /**
     * Prepares the shutdown of the J/XFS infrastructure.
     * Stops all local devices and deactivates the logger.
     */
    public void shutdown() {
        System.out.println("Device Manager shutdown initiated");
        
        // Stop all devices
        for (String logicalName : deviceControls.keySet()) {
            try {
                stop(logicalName);
            } catch (JxfsException e) {
                System.err.println("Error stopping device " + logicalName + ": " + e.getMessage());
            }
        }
        
        deviceControls.clear();
        deviceInfoMap.clear();
    }
    
    private java.util.concurrent.atomic.AtomicInteger tagCounter = new java.util.concurrent.atomic.AtomicInteger(0);

    /**
     * Generates a unique tag for the J/XFS environment.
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
     * @return A JxfsLocalDeviceInformation object, or null if not configured.
     */
    public JxfsLocalDeviceInformation getLocalDeviceInformation(String logicalDeviceName) {
        return deviceInfoMap.get(logicalDeviceName);
    }
    
    /**
     * Returns a set of all configured logical device names.
     * 
     * @return Set of configured device names.
     */
    public java.util.Set<String> getConfiguredDeviceNames() {
        return deviceInfoMap.keySet();
    }
}
