package com.jxfs.general;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.JxfsException;
import org.junit.jupiter.api.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional smoke test for Phase 1 MVP.
 * Validates that the Device Manager initializes, parses config, and can hand off to a dummy control.
 */
class JxfsFunctionalSmokeTest {

    @BeforeAll
    static void setUpClass() {
        // Ensure jxfs.properties exists for configuration
        File propsFile = new File("jxfs.properties");
        if (!propsFile.exists()) {
            fail("jxfs.properties not found. This test requires the configuration file.");
        }
    }

    @BeforeEach
    void setUp() {
        System.clearProperty("jxfs.test.mode");
        // Reset singletons for each test
        resetSingleton(JxfsDeviceManager.class);
        resetSingleton(JxfsConfiguration.class);
    }

    private void resetSingleton(Class<?> clazz) {
        try {
            java.lang.reflect.Field field = clazz.getDeclaredField("instance");
            field.setAccessible(true);
            field.set(null, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void smokeTest_deviceManagerInitializesAndHandsOffToControl() throws JxfsException, IOException {
        // Step 1: Create a test configuration file
        File propsFile = new File("jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write("workstation.name=SmokeTestWorkstation\n");
            writer.write("device.smokeTestDevice.type=MSD\n");
            writer.write("device.smokeTestDevice.service=com.jxfs.general.JxfsMockDeviceControl\n");
            writer.write("device.smokeTestDevice.description=Smoke Test Device\n");
        }

        // Step 2: Reset configuration to reload from the new file
        resetSingleton(JxfsConfiguration.class);

        // Step 3: Get Device Manager reference (should load config)
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertNotNull(dm, "Device Manager should be initialized");

        // Step 4: Verify configuration was loaded
        assertEquals("smokeTestDevice", dm.getLocalDeviceInformation("smokeTestDevice").getLocalDeviceName(),
                "Device name should be loaded from config");

        // Step 5: Request a device control (should hand off to dummy control)
        IJxfsBaseControl control = dm.getDevice("smokeTestDevice");
        assertNotNull(control, "Device control should not be null");
        assertTrue(control instanceof JxfsMockDeviceControl,
                "Device control should be an instance of JxfsMockDeviceControl");

        // Step 6: Verify the control has the correct device name
        assertEquals("smokeTestDevice", control.getDeviceName(),
                "Control should have the correct device name");

        // Step 7: Verify we can get the same control again (caching)
        IJxfsBaseControl control2 = dm.getDevice("smokeTestDevice");
        assertSame(control, control2, "Device control should be cached and reused");

        // Step 8: Verify device list returns the configured device
        java.util.Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertFalse(deviceList.isEmpty(), "Device list should contain configured devices");
        assertEquals(1, deviceList.size(), "Device list should contain exactly one device");

        // Step 9: Verify we can stop and shutdown
        dm.stop("smokeTestDevice");
        assertNull(dm.getLocalDeviceInformation("smokeTestDevice"),
                "Device should be removed after stop");

        dm.shutdown();
        assertTrue(dm.getConfiguredDeviceNames().isEmpty(),
                "All devices should be cleared after shutdown");
    }

    @Test
    void smokeTest_deviceManagerHandlesMultipleDevices() throws JxfsException, IOException {
        // Step 1: Create a test configuration with multiple devices
        File propsFile = new File("jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write("workstation.name=MultiDeviceTest\n");
            writer.write("device.device1.type=MSD\n");
            writer.write("device.device1.service=com.jxfs.general.JxfsMockDeviceControl\n");
            writer.write("device.device1.description=Device 1\n");
            writer.write("device.device2.type=PIN\n");
            writer.write("device.device2.service=com.jxfs.general.JxfsMockDeviceControl\n");
            writer.write("device.device2.description=Device 2\n");
        }

        // Step 2: Reset and initialize
        resetSingleton(JxfsConfiguration.class);
        resetSingleton(JxfsDeviceManager.class);

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        // Step 3: Get both devices
        IJxfsBaseControl control1 = dm.getDevice("device1");
        IJxfsBaseControl control2 = dm.getDevice("device2");

        assertNotNull(control1, "First device control should not be null");
        assertNotNull(control2, "Second device control should not be null");
        assertNotSame(control1, control2, "Different devices should have different controls");

        // Step 4: Verify both are in the device list
        java.util.Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertEquals(2, deviceList.size(), "Device list should contain both devices");
    }

    @Test
    void smokeTest_deviceManagerInitializesWithEmptyConfig() throws JxfsException, IOException {
        // Step 1: Create an empty configuration
        File propsFile = new File("jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write("workstation.name=EmptyConfigTest\n");
        }

        resetSingleton(JxfsConfiguration.class);
        resetSingleton(JxfsDeviceManager.class);

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        // Step 2: Verify DM initializes even with no devices
        assertNotNull(dm, "Device Manager should initialize even with empty config");

        // Step 3: Verify device list is empty
        java.util.Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertTrue(deviceList.isEmpty(), "Device list should be empty when no devices configured");

        // Step 4: Verify requesting a non-existent device throws
        JxfsException exception = assertThrows(JxfsException.class,
                () -> dm.getDevice("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, exception.getErrorCode(),
                "Should throw JXFS_E_NOSERVICE for unknown device");
    }
}
