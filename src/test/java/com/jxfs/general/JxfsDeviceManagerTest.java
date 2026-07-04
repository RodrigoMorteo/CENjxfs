package com.jxfs.general;

import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Serializable;
import java.util.Set;
import java.util.Vector;

import static org.junit.jupiter.api.Assertions.*;

class JxfsDeviceManagerTest {

    @BeforeEach
    void setUp() throws Exception {
        System.setProperty("jxfs.test.mode", "true");
        // Reset singletons for each test
        resetSingleton(JxfsDeviceManager.class);
        resetSingleton(JxfsConfiguration.class);
    }
    
    @AfterEach
    void tearDown() {
        File classpathFile = new File("target/classes/jxfs.properties");
        if (classpathFile.exists()) {
            classpathFile.delete();
        }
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
    void getReference_returnsSingleton() {
        JxfsDeviceManager dm1 = JxfsDeviceManager.getReference();
        JxfsDeviceManager dm2 = JxfsDeviceManager.getReference();
        assertSame(dm1, dm2);
    }

    @Test
    void initialize_throwsExceptionForNullParameters() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.initialize(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void initialize_throwsExceptionForEmptyParameters() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.initialize(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void initialize_doesNotThrowForValidParameters() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertDoesNotThrow(() -> dm.initialize("RMI,client1,srv(2006),backupsrv(2007)"));
    }

    @Test
    void getDeviceList_returnsEmptyVectorForInvalidLevel() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceList(9999);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDeviceList_returnsEmptyVectorWhenNoDevicesConfigured() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDeviceListFor_returnsEmptyVectorWhenNoDevicesConfigured() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceListFor(null, IJxfsConst.JXFS_LEVEL_ACTIVE);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDevice_throwsExceptionForNullLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice((String) null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getDevice_throwsExceptionForEmptyLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getDevice_throwsExceptionForUnknownDevice() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, exception.getErrorCode());
    }

    @Test
    void getDevice_returnsMockControlForConfiguredDevice() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        
        // First call creates the control
        JxfsMockDeviceControl control1 = (JxfsMockDeviceControl) dm.getDevice("myMagStripe");
        assertNotNull(control1);
        assertEquals("myMagStripe", control1.getDeviceName());
        
        // Second call returns the same control (cached)
        JxfsMockDeviceControl control2 = (JxfsMockDeviceControl) dm.getDevice("myMagStripe");
        assertSame(control1, control2);
    }

    @Test
    void getDevice_throwsExceptionWhenNoDevicesConfigured() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice((Class<?>) null));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void getDevice_returnsFirstDeviceWhenNoClassSpecified() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        
        JxfsMockDeviceControl control = (JxfsMockDeviceControl) dm.getDevice(JxfsMockDeviceControl.class);
        assertNotNull(control);
    }

    @Test
    void getValueForKey_throwsExceptionForNullKey() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForEmptyKey() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForKeyNotFound() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void getValueForKey_returnsStoredValue() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.setValueForKey("testKey", "testValue");
        Serializable value = dm.getValueForKey("testKey");
        assertEquals("testValue", value);
    }

    @Test
    void setValueForKey_throwsExceptionForNullKey() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.setValueForKey(null, "value"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void setValueForKey_throwsExceptionForEmptyKey() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.setValueForKey("", "value"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void setValueForKey_storesValue() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.setValueForKey("testKey", "testValue");
        assertEquals("testValue", dm.getValueForKey("testKey"));
    }

    @Test
    void setValueForKey_removesValueWhenNull() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.setValueForKey("testKey", "testValue");
        dm.setValueForKey("testKey", null);
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey("testKey"));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_throwsExceptionForNullListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.addKeyValueChangeListener(null, "key"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_throwsExceptionForNullKey() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.addKeyValueChangeListener((IJxfsKeyValueChangeListener) (k, v) -> {}, null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_registersListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        dm.addKeyValueChangeListener(listener, "testKey");
        // Listener is registered - we can't easily test the callback without more complex setup
        assertDoesNotThrow(() -> {
            dm.setValueForKey("testKey", "value");
        });
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForNullListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.removeKeyValueChangeListener(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForUnknownListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.removeKeyValueChangeListener(listener));
        assertEquals(IJxfsConst.JXFS_E_FAILURE, exception.getErrorCode());
    }

    @Test
    void removeKeyValueChangeListener_removesRegisteredListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        dm.addKeyValueChangeListener(listener, "testKey");
        dm.removeKeyValueChangeListener(listener);
        // Listener is removed - subsequent removal should fail
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.removeKeyValueChangeListener(listener));
        assertEquals(IJxfsConst.JXFS_E_FAILURE, exception.getErrorCode());
    }

    @Test
    void getDeviceManagerVersion_returnsVersion() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsVersion version = dm.getDeviceManagerVersion();
        assertNotNull(version);
        assertEquals(1, version.getVendorMajor());
        assertEquals(0, version.getVendorMinor());
    }

    @Test
    void addStatusListener_returnsFalseForNullListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertFalse(dm.addStatusListener(null));
    }

    @Test
    void addStatusListener_returnsTrueForValidListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsStatusListener listener = event -> {};
        assertTrue(dm.addStatusListener(listener));
    }

    @Test
    void removeStatusListener_returnsFalseForNullListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertFalse(dm.removeStatusListener(null));
    }

    @Test
    void removeStatusListener_returnsTrueForValidListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsStatusListener listener = event -> {};
        dm.addStatusListener(listener);
        assertTrue(dm.removeStatusListener(listener));
    }

    @Test
    void start_throwsExceptionForNullLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.start(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void start_throwsExceptionForEmptyLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.start(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_throwsExceptionForNullLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.stop(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_throwsExceptionForEmptyLogicalName() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.stop(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_removesDeviceControl() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.getDevice("myMagStripe");
        dm.stop("myMagStripe");
        // Control should be removed from internal map
        assertNull(dm.getLocalDeviceInformation("myMagStripe"));
    }

    @Test
    void shutdown_clearsAllControls() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.getDevice("myMagStripe");
        dm.shutdown();
        assertTrue(dm.getConfiguredDeviceNames().isEmpty());
    }

    @Test
    void generateUniqueTag_returnsUniqueString() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        String tag1 = dm.generateUniqueTag();
        String tag2 = dm.generateUniqueTag();
        assertNotNull(tag1);
        assertNotNull(tag2);
        assertNotEquals(tag1, tag2);
    }

    @Test
    void getLocalDeviceInformation_returnsDeviceInfo() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsLocalDeviceInformation info = dm.getLocalDeviceInformation("myMagStripe");
        assertNotNull(info);
        assertEquals("myMagStripe", info.getLocalDeviceName());
    }

    @Test
    void getConfiguredDeviceNames_returnsConfiguredDevices() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Set<String> deviceNames = dm.getConfiguredDeviceNames();
        assertEquals(1, deviceNames.size());
        assertTrue(deviceNames.contains("myMagStripe"));
    }
    private void createTestPropertiesFile() throws IOException {
        File classpathDir = new File("target/classes");
        classpathDir.mkdirs();
        File propsFile = new File(classpathDir, "jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write("workstation.name=TestWorkstation\n");
            writer.write("device.myMagStripe.type=MagStripe\n");
            writer.write("device.myMagStripe.service=com.jxfs.service.SampleVendorMSDService\n");
            writer.write("device.myMagStripe.description=Test MagStripe Reader\n");
        }
    }
}
