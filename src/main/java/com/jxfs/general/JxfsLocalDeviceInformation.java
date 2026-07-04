package com.jxfs.general;

import java.io.Serializable;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.JxfsException;

/**
 * JxfsLocalDeviceInformation provides access to a local repository of persistent 
 * device-specific information.
 * 
 * This implementation uses an in-memory ConcurrentHashMap to simulate the repository,
 * ensuring thread-safe access to configuration and status data.
 * 
 * @see JxfsDeviceInformation
 * @see IJxfsConst
 */
public class JxfsLocalDeviceInformation extends JxfsDeviceInformation implements Serializable, IJxfsConst {
    
    /** 
     * An URL (uniform resource locator, the Internet – way of specifying resource, e.g. “http://www.acme.com/support/printers”) 
     * which identifies a location where the DS can find a file. This allows the Device Service to gain access to a file 
     * in a device specific format which can contains any language dependant strings the DS wants to use as parameters, 
     * e.g. in error messages.
     */
    private URL textResource; 
    
    /** Internal repository storage mapping keys to serializable values. */
    private final Map<String, Serializable> repository = new ConcurrentHashMap<>();
    
    /** Map of registered listeners for specific keys, ensuring thread-safe notification. */
    private final Map<String, List<IJxfsKeyValueChangeListener>> listeners = new ConcurrentHashMap<>();

    public JxfsLocalDeviceInformation() {
    }

    /**
     * Constructor for JxfsLocalDeviceInformation.
     * @param localDeviceName The unique device name for this device in this J/XFS client.
     * @param deviceName The device name augmented by workstation name for remote devices.
     * @param description Clear text description of the device.
     * @param deviceKey Unique identifier for the device in the repository.
     */
    public JxfsLocalDeviceInformation(String localDeviceName, String deviceName, String description, String deviceKey) {
        super(localDeviceName, deviceName, description, deviceKey);
    }

    /**
     * This method allows an arbitrary persistent object to be retrieved from the repository under the given key. 
     * If the key is not found in the repository an exception with JXFS_E_NOEXIST is thrown. 
     * 
     * @param key The identifier for the requested object.
     * @return The object associated with the key.
     * @throws JxfsException if the key is not found (JXFS_E_NOEXIST) or if the parameter is invalid.
     */
    public Serializable getValueForKey(String key) throws JxfsException {
        if (key == null) {
            throw new JxfsException(JXFS_E_PARAMETER_INVALID, "Key cannot be null");
        }
        Serializable value = repository.get(key);
        if (value == null) {
            throw new JxfsException(JXFS_E_NOEXIST, "Key not found in repository: " + key);
        }
        return value;
    }

    /**
     * Saves the persistent object under the given name. If the key does not exist, it is created, 
     * if it exists, the value is replaced. The object must be a subclass of Serializable. 
     * To remove a key from the repository, use this method and specify null as the value parameter.
     * @param value The object to store. If null, the key is removed.
     * An exception JXFS_E_ILLEGAL is thrown if the key specified is not allowed.
     * 
     * @param key The unique identifier for the object.
     * @param value The object to store. If null, the key is removed.
     * @throws JxfsException if the parameter is invalid (JXFS_E_PARAMETER_INVALID).
     */
    public void setValueForKey(String key, Serializable value) throws JxfsException {
        if (key == null) {
            throw new JxfsException(JXFS_E_PARAMETER_INVALID, "Key cannot be null");
        }
        
        if (value == null) {
            repository.remove(key);
        } else {
            repository.put(key, value);
        }
        
        // Notify listeners of the change
        List<IJxfsKeyValueChangeListener> keyListeners = listeners.get(key);
        if (keyListeners != null) {
            for (IJxfsKeyValueChangeListener listener : keyListeners) {
                listener.keyValueChangeOccurred(key, value);
            }
        }
    }

    /**
     * This method registers the listener to be informed when the value for the key "key" in the repository changes. 
     * Throws a JXFS_E_PARAMETER_INVALID exception if one of the parameters is null.
     * 
     * @param listener The listener to register.
     * @param key The repository key to monitor.
     * @throws JxfsException if either parameter is null (JXFS_E_PARAMETER_INVALID).
     */
    public void addKeyValueChangeListener(IJxfsKeyValueChangeListener listener, String key) throws JxfsException {
        if (listener == null || key == null) {
            throw new JxfsException(JXFS_E_PARAMETER_INVALID, "Listener and key must not be null");
        }
        listeners.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    /**
     * Removes the given listener from the listening list. 
     * If the listener is not known, a JXFS_E_FAILURE is thrown.
     * 
     * @param listener The listener to remove.
     * @throws JxfsException if the listener is null or not found (JXFS_E_FAILURE).
     */
    public void removeKeyValueChangeListener(IJxfsKeyValueChangeListener listener) throws JxfsException {
        if (listener == null) {
            throw new JxfsException(JXFS_E_PARAMETER_INVALID, "Listener must not be null");
        }
        
        boolean removed = false;
        for (List<IJxfsKeyValueChangeListener> list : listeners.values()) {
            if (list.remove(listener)) {
                removed = true;
            }
        }
        
        if (!removed) {
            throw new JxfsException(JXFS_E_FAILURE, "Listener not found for any key");
        }
    }

    public void setTextResource(URL url) {
        this.textResource = url;
    }

    public URL getTextResource() {
        return textResource;
    }
}
