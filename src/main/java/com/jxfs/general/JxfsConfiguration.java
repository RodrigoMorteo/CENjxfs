package com.jxfs.general;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JxfsConfiguration is a singleton that manages the local machine's J/XFS configuration.
 * It provides the necessary metadata to initialize device services and the Device Manager.
 * 
 * This implementation loads configuration from a properties file (e.g., jxfs.properties)
 * which defines the mapping of logical names to their types and service implementations.
 */
public class JxfsConfiguration {
    private static JxfsConfiguration instance;
    
    /** 
     * Storage for device configurations. 
     * Key: Logical Device Name, Value: DeviceConfig object containing type and class.
     */
    private final Map<String, DeviceConfig> deviceConfigs = new ConcurrentHashMap<>();
    private Properties props;
    private String workstationName;

    private JxfsConfiguration() {
        loadConfiguration();
    }

    public static synchronized JxfsConfiguration getInstance() {
        if (instance == null) {
            instance = new JxfsConfiguration();
        }
        return instance;
    }

    /**
     * Loads the configuration from jxfs.properties.
     * Expected format:
     * workstation.name=MY_WORKSTATION
     * device.myMagStripe.type=MSD
     * device.myMagStripe.service=com.jxfs.service.SampleVendorMSDService
     * device.myMagStripe.description=My Sample MagStripe Reader
     */
    private void loadConfiguration() {
        Properties props = new Properties();
        try {
            // First check for test properties to ensure test isolation
            if (System.getProperty("jxfs.test.mode") != null) {
                File testProps = new File("target/classes/jxfs.properties");
                if (testProps.exists()) {
                    try (FileInputStream fis = new FileInputStream(testProps)) {
                        props.load(fis);
                    }
                } else {
                    System.out.println("Test mode active, but jxfs.properties not found at " + testProps.getAbsolutePath());
                }
            } else {
                try (InputStream input = getClass().getClassLoader().getResourceAsStream("jxfs.properties")) {
                    if (input == null) {
                        // Fallback: try to load from current working directory if not in classpath
                        try (FileInputStream fis = new FileInputStream("jxfs.properties")) {
                            props.load(fis);
                        }
                    } else {
                        props.load(input);
                    }
                }
            }
            this.props = props;
        } catch (IOException e) {
            System.err.println("Warning: Could not load jxfs.properties. Using empty configuration.");
        }

        this.workstationName = this.props.getProperty("workstation.name", "localhost");

        // Extract device configurations
        for (String key : this.props.stringPropertyNames()) {
            if (key.startsWith("device.") && key.endsWith(".type")) {
                String deviceName = key.substring(7, key.length() - 5);
                String type = this.props.getProperty(key);
                String serviceClass = this.props.getProperty("device." + deviceName + ".service");
                String description = this.props.getProperty("device." + deviceName + ".description", "");
                
                if (type != null && serviceClass != null) {
                    deviceConfigs.put(deviceName, new DeviceConfig(deviceName, type, serviceClass, description));
                }
            }
        }
    }

    /**
     * Retrieves the local device information for the given logical device name.
     * @param logicalDeviceName The unique identifier for the device.
     * @return A JxfsLocalDeviceInformation object, or null if not configured.
     */
    public JxfsLocalDeviceInformation getLocalDeviceInformation(String logicalDeviceName) {
        DeviceConfig config = deviceConfigs.get(logicalDeviceName);
        if (config == null) {
            return null;
        }
        // Create a new local info object based on the config
        return new JxfsLocalDeviceInformation(
            logicalDeviceName, 
            logicalDeviceName + "@" + workstationName, 
            config.description, 
            logicalDeviceName.replace(" ", "_")
        );
    }

    /**
     * Returns a list of all configured logical device names.
     */
    public Set<String> getConfiguredDeviceNames() {
        return deviceConfigs.keySet();
    }

    /**
     * Retrieves the service class name for a specific logical device.
     */
    public String getServiceClassForDevice(String logicalName) {
        DeviceConfig config = deviceConfigs.get(logicalName);
        return (config != null) ? config.serviceClass : null;
    }

    public String getWorkstationName() {
        return workstationName;
    }

    /**
     * Internal data class to hold device configuration.
     */
    static class DeviceConfig {
        String logicalName;
        String type;
        String serviceClass;
        String description;

        DeviceConfig() {}

        DeviceConfig(String logicalName, String type, String serviceClass, String description) {
            this.logicalName = logicalName;
            this.type = type;
            this.serviceClass = serviceClass;
            this.description = description;
        }
    }
}
