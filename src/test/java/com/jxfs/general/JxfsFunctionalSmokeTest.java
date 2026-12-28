package com.jxfs.general;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.control.JxfsBaseControl;
import com.jxfs.events.JxfsException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Vector;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional smoke tests validating that the Device Manager initializes, parses config
 * in isolation (without modifying the repository's {@code jxfs.properties}), and wires
 * real {@link JxfsBaseControl} instances to configured {@link com.jxfs.service.IJxfsBaseService}s.
 */
class JxfsFunctionalSmokeTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        System.clearProperty("jxfs.test.mode");
        System.clearProperty("jxfs.config.file");
        resetSingleton(JxfsDeviceManager.class);
        resetSingleton(JxfsConfiguration.class);
    }

    @AfterEach
    void tearDown() {
        try {
            JxfsDeviceManager.getReference().shutdown();
        } catch (Exception ignored) {
            // Cleanup best-effort
        }
        System.clearProperty("jxfs.config.file");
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

    private void loadConfig(String content) throws IOException {
        File propsFile = tempDir.resolve("jxfs-smoke.properties").toFile();
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write(content);
        }
        System.setProperty("jxfs.config.file", propsFile.getAbsolutePath());
        resetSingleton(JxfsConfiguration.class);
        resetSingleton(JxfsDeviceManager.class);
    }

    @Test
    void smokeTest_deviceManagerInitializesAndHandsOffToControl() throws JxfsException, IOException {
        loadConfig(
            "workstation.name=SmokeTestWorkstation\n"
            + "device.smokeTestDevice.type=MSD\n"
            + "device.smokeTestDevice.service=SampleVendor.VendorDeviceService\n"
            + "device.smokeTestDevice.description=Smoke Test Device\n"
        );

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertNotNull(dm, "Device Manager should be initialized");

        assertEquals(
            "smokeTestDevice",
            dm.getLocalDeviceInformation("smokeTestDevice").getLocalDeviceName(),
            "Device name should be loaded from config"
        );

        IJxfsBaseControl control = dm.getDevice("smokeTestDevice");
        assertNotNull(control, "Device control should not be null");
        assertTrue(control instanceof JxfsBaseControl, "Device control should default to JxfsBaseControl");
        assertEquals("smokeTestDevice", control.getDeviceName(), "Control should have the correct device name");

        // Second getDevice returns a fresh control bound to the same shared service (CWA 16008-1)
        IJxfsBaseControl control2 = dm.getDevice("smokeTestDevice");
        assertNotSame(control, control2, "Each getDevice call should return a distinct control");

        Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertEquals(1, deviceList.size(), "Device list should contain exactly one configured device");
        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).size(), "Service should be active");

        dm.stop("smokeTestDevice");
        assertFalse(dm.isDeviceActive("smokeTestDevice"), "Service should be inactive after stop");
        assertNotNull(dm.getLocalDeviceInformation("smokeTestDevice"), "Device config should persist after stop");

        dm.shutdown();
        assertTrue(dm.getConfiguredDeviceNames().isEmpty(), "All devices should be cleared after shutdown");
    }

    @Test
    void smokeTest_deviceManagerHandlesMultipleDevices() throws JxfsException, IOException {
        loadConfig(
            "workstation.name=MultiDeviceTest\n"
            + "device.device1.type=MSD\n"
            + "device.device1.service=SampleVendor.VendorDeviceService\n"
            + "device.device1.description=Device 1\n"
            + "device.device2.type=PIN\n"
            + "device.device2.service=SampleVendor.VendorDeviceService\n"
            + "device.device2.description=Device 2\n"
        );

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        IJxfsBaseControl control1 = dm.getDevice("device1");
        IJxfsBaseControl control2 = dm.getDevice("device2");

        assertNotNull(control1, "First device control should not be null");
        assertNotNull(control2, "Second device control should not be null");
        assertNotSame(control1, control2, "Different devices should have different controls");

        Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertEquals(2, deviceList.size(), "Device list should contain both devices");
    }

    @Test
    void smokeTest_deviceManagerInitializesWithEmptyConfig() throws IOException {
        loadConfig("workstation.name=EmptyConfigTest\n");

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertNotNull(dm, "Device Manager should initialize even with empty config");

        Vector<JxfsDeviceInformation> deviceList = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertTrue(deviceList.isEmpty(), "Device list should be empty when no devices configured");

        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, exception.getErrorCode(),
            "Should throw JXFS_E_NOSERVICE for unknown device");
    }
}
