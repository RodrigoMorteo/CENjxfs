package com.jxfs.general;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code JxfsConfiguration} is a singleton that manages the local machine's J/XFS configuration.
 * It provides the metadata needed to initialize Device Services, Device Controls, and the Device Manager.
 *
 * <p>Configuration is loaded from a properties file (e.g., {@code jxfs.properties}) that maps
 * logical device names to their device types, service classes, optional control classes, and descriptions.</p>
 */
public class JxfsConfiguration {

    /** Default Device Control class used when {@code device.<name>.control} is not specified. */
    public static final String DEFAULT_CONTROL_CLASS = "com.jxfs.control.JxfsBaseControl";

    private static JxfsConfiguration instance;

    /**
     * Storage for device configurations keyed by logical device name.
     */
    private final Map<String, DeviceConfig> deviceConfigs = new ConcurrentHashMap<>();
    private Properties props;
    private String workstationName;

    private JxfsConfiguration() {
        loadConfiguration();
    }

    /**
     * Returns the singleton {@code JxfsConfiguration} instance.
     *
     * @return The singleton configuration instance.
     */
    public static synchronized JxfsConfiguration getInstance() {
        if (instance == null) {
            instance = new JxfsConfiguration();
        }
        return instance;
    }

    /**
     * Loads the configuration from {@code jxfs.properties}.
     *
     * <p>Resolution order:</p>
     * <ol>
     *   <li>If system property {@code jxfs.config.file} is set, loads from that file path.</li>
     *   <li>Else if system property {@code jxfs.test.mode} is set, loads from
     *       {@code target/classes/jxfs.properties} (if present) for test isolation.</li>
     *   <li>Otherwise loads {@code jxfs.properties} from the classpath, falling back to the
     *       current working directory.</li>
     * </ol>
     *
     * <p>Expected format:</p>
     * <pre>
     * workstation.name=MY_WORKSTATION
     * device.myMagStripe.type=MSD
     * device.myMagStripe.service=SampleVendor.VendorDeviceService
     * device.myMagStripe.control=com.jxfs.control.JxfsBaseControl
     * device.myMagStripe.description=My Sample MagStripe Reader
     * </pre>
     */
    private void loadConfiguration() {
        Properties loadedProps = new Properties();
        this.props = loadedProps;
        try {
            String explicitConfigPath = System.getProperty("jxfs.config.file");
            if (explicitConfigPath != null && !explicitConfigPath.trim().isEmpty()) {
                File explicitFile = new File(explicitConfigPath);
                if (explicitFile.exists()) {
                    try (FileInputStream fis = new FileInputStream(explicitFile)) {
                        loadedProps.load(fis);
                    }
                }
            } else if (System.getProperty("jxfs.test.mode") != null) {
                File testProps = new File("target/classes/jxfs.properties");
                if (testProps.exists()) {
                    try (FileInputStream fis = new FileInputStream(testProps)) {
                        loadedProps.load(fis);
                    }
                }
            } else {
                try (InputStream input = getClass().getClassLoader().getResourceAsStream("jxfs.properties")) {
                    if (input == null) {
                        File localFile = new File("jxfs.properties");
                        if (localFile.exists()) {
                            try (FileInputStream fis = new FileInputStream(localFile)) {
                                loadedProps.load(fis);
                            }
                        }
                    } else {
                        loadedProps.load(input);
                    }
                }
            }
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
                String controlClass = this.props.getProperty("device." + deviceName + ".control");
                String description = this.props.getProperty("device." + deviceName + ".description", "");

                if (controlClass == null || controlClass.trim().isEmpty()) {
                    controlClass = DEFAULT_CONTROL_CLASS;
                } else {
                    controlClass = controlClass.trim();
                }

                if (type != null && serviceClass != null) {
                    deviceConfigs.put(
                        deviceName,
                        new DeviceConfig(deviceName, type.trim(), serviceClass.trim(), controlClass, description)
                    );
                }
            }
        }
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
        DeviceConfig config = deviceConfigs.get(logicalDeviceName);
        if (config == null) {
            return null;
        }
        return new JxfsLocalDeviceInformation(
            logicalDeviceName,
            logicalDeviceName + "@" + workstationName,
            config.description,
            logicalDeviceName.replace(" ", "_")
        );
    }

    /**
     * Returns all configured logical device names.
     *
     * @return Set of configured logical device names.
     */
    public Set<String> getConfiguredDeviceNames() {
        return deviceConfigs.keySet();
    }

    /**
     * Retrieves the configured Device Service class name for a specific logical device.
     *
     * @param logicalName The logical device name.
     * @return The fully qualified service class name, or {@code null} if not configured.
     */
    public String getServiceClassForDevice(String logicalName) {
        if (logicalName == null) {
            return null;
        }
        DeviceConfig config = deviceConfigs.get(logicalName);
        return (config != null) ? config.serviceClass : null;
    }

    /**
     * Retrieves the configured Device Control class name for a specific logical device.
     * Defaults to {@link #DEFAULT_CONTROL_CLASS} when not explicitly specified in properties.
     *
     * @param logicalName The logical device name.
     * @return The fully qualified control class name, or {@code null} if the device is not configured.
     */
    public String getControlClassForDevice(String logicalName) {
        if (logicalName == null) {
            return null;
        }
        DeviceConfig config = deviceConfigs.get(logicalName);
        return (config != null) ? config.controlClass : null;
    }

    /**
     * Retrieves the configured device type label (e.g., {@code "MSD"}, {@code "PIN"}) for a logical device.
     *
     * @param logicalName The logical device name.
     * @return The device type string, or {@code null} if not configured.
     */
    public String getDeviceTypeForDevice(String logicalName) {
        if (logicalName == null) {
            return null;
        }
        DeviceConfig config = deviceConfigs.get(logicalName);
        return (config != null) ? config.type : null;
    }

    /**
     * Returns the configured workstation name (defaults to {@code "localhost"}).
     *
     * @return The workstation name.
     */
    public String getWorkstationName() {
        return workstationName;
    }

    /**
     * Internal data holder for a single configured logical device.
     */
    static class DeviceConfig {
        String logicalName;
        String type;
        String serviceClass;
        String controlClass;
        String description;

        DeviceConfig() {
        }

        DeviceConfig(
                String logicalName,
                String type,
                String serviceClass,
                String controlClass,
                String description) {
            this.logicalName = logicalName;
            this.type = type;
            this.serviceClass = serviceClass;
            this.controlClass = controlClass;
            this.description = description;
        }
    }
}
