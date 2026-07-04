package com.jxfs.general;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JxfsConfigurationTest {

    @BeforeEach
    void setUp() throws Exception {
        System.setProperty("jxfs.test.mode", "true");
        // Reset singleton for each test
        JxfsConfigurationTest.resetSingleton();
    }

    @AfterEach
    void tearDown() {
        File classpathFile = new File("target/classes/jxfs.properties");
        if (classpathFile.exists()) {
            classpathFile.delete();
        }
        JxfsConfigurationTest.resetSingleton();
    }

    private static void resetSingleton() {
        try {
            java.lang.reflect.Field instanceField = JxfsConfiguration.class.getDeclaredField("instance");
            instanceField.setAccessible(true);
            instanceField.set(null, null);
        } catch (Exception e) {
            throw new RuntimeException("Failed to reset JxfsConfiguration singleton", e);
        }
    }

    @Test
    void getInstance_returnsSingleton() {
        JxfsConfiguration config1 = JxfsConfiguration.getInstance();
        JxfsConfiguration config2 = JxfsConfiguration.getInstance();
        assertSame(config1, config2);
    }

    @Test
    void getWorkstationName_returnsDefaultWhenNotConfigured() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        assertEquals("localhost", config.getWorkstationName());
    }

    @Test
    void getWorkstationName_returnsConfiguredValue() throws IOException {
        createTestPropertiesFile();
        resetSingleton();
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        assertEquals("TestWorkstation", config.getWorkstationName());
    }

    @Test
    void getLocalDeviceInformation_returnsNullWhenNotConfigured() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        assertNull(config.getLocalDeviceInformation("nonexistent"));
    }

    @Test
    void getLocalDeviceInformation_returnsDeviceInfoWhenConfigured() throws IOException {
        createTestPropertiesFile();
        resetSingleton();
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        
        JxfsLocalDeviceInformation info = config.getLocalDeviceInformation("myMagStripe");
        assertNotNull(info);
        assertEquals("myMagStripe", info.getLocalDeviceName());
        assertEquals("myMagStripe@TestWorkstation", info.getDeviceName());
        assertEquals("My Sample MagStripe Reader", info.getDescription());
    }

    @Test
    void getConfiguredDeviceNames_returnsEmptySetWhenNotConfigured() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        Set<String> deviceNames = config.getConfiguredDeviceNames();
        assertNotNull(deviceNames);
        assertTrue(deviceNames.isEmpty());
    }

    @Test
    void getConfiguredDeviceNames_returnsConfiguredDevices() throws IOException {
        createTestPropertiesFile();
        resetSingleton();
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        
        Set<String> deviceNames = config.getConfiguredDeviceNames();
        assertEquals(1, deviceNames.size());
        assertTrue(deviceNames.contains("myMagStripe"));
    }

    @Test
    void getServiceClassForDevice_returnsNullWhenNotConfigured() {
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        assertNull(config.getServiceClassForDevice("nonexistent"));
    }

    @Test
    void getServiceClassForDevice_returnsServiceClassWhenConfigured() throws IOException {
        createTestPropertiesFile();
        resetSingleton();
        JxfsConfiguration config = JxfsConfiguration.getInstance();
        
        String serviceClass = config.getServiceClassForDevice("myMagStripe");
        assertEquals("com.jxfs.service.SampleVendorMSDService", serviceClass);
    }

    private void createTestPropertiesFile() throws IOException {
        File classpathDir = new File("target/classes");
        classpathDir.mkdirs();
        File propsFile = new File(classpathDir, "jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write("workstation.name=TestWorkstation\n");
            writer.write("device.myMagStripe.type=MagStripe\n");
            writer.write("device.myMagStripe.service=com.jxfs.service.SampleVendorMSDService\n");
            writer.write("device.myMagStripe.description=My Sample MagStripe Reader\n");
        }
    }
}
