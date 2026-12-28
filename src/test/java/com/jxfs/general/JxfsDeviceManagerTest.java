package com.jxfs.general;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.control.JxfsBaseControl;
import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsStatusEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Vector;

import static org.junit.jupiter.api.Assertions.*;

class JxfsDeviceManagerTest {

    @BeforeEach
    void setUp() {
        System.clearProperty("jxfs.config.file");
        System.setProperty("jxfs.test.mode", "true");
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
        File classpathFile = new File("target/classes/jxfs.properties");
        if (classpathFile.exists()) {
            classpathFile.delete();
        }
        System.clearProperty("jxfs.config.file");
        System.clearProperty("jxfs.test.mode");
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
    void initialize_throwsExceptionForNullParameters() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.initialize(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void initialize_throwsExceptionForEmptyParameters() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.initialize(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void initialize_doesNotThrowForValidParameters() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        assertDoesNotThrow(() -> dm.initialize("RMI,client1,srv(2006),backupsrv(2007)"));
    }

    @Test
    void getDeviceList_returnsEmptyVectorForInvalidLevel() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceList(9999);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDeviceList_returnsEmptyVectorWhenNoDevicesConfigured() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDeviceList_distinguishesConfiguredAndActiveDevices() throws Exception {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED).size());
        assertTrue(dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).isEmpty());

        dm.start("myMagStripe");
        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).size());

        dm.stop("myMagStripe");
        assertTrue(dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).isEmpty());
        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED).size());
    }

    @Test
    void getDeviceListFor_returnsEmptyVectorWhenNoDevicesConfigured() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Vector<JxfsDeviceInformation> result = dm.getDeviceListFor(null, IJxfsConst.JXFS_LEVEL_ACTIVE);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getDeviceListFor_filtersByControlClass() throws Exception {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        Vector<JxfsDeviceInformation> matching =
            dm.getDeviceListFor(IJxfsBaseControl.class, IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertEquals(1, matching.size());

        Vector<JxfsDeviceInformation> nonMatching =
            dm.getDeviceListFor(String.class, IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertTrue(nonMatching.isEmpty());
    }

    @Test
    void getDevice_throwsExceptionForNullLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice((String) null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getDevice_throwsExceptionForEmptyLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getDevice_throwsExceptionForUnknownDevice() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, exception.getErrorCode());
    }

    @Test
    void getDevice_throwsNoServiceForMissingServiceClass() throws IOException {
        writeProperties(
            "workstation.name=TestWorkstation\n"
            + "device.broken.type=MSD\n"
            + "device.broken.service=com.jxfs.service.DoesNotExistService\n"
        );
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException ex = assertThrows(JxfsException.class, () -> dm.getDevice("broken"));
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, ex.getErrorCode());
    }

    @Test
    void getDevice_throwsNoControlForMissingControlClass() throws IOException {
        writeProperties(
            "workstation.name=TestWorkstation\n"
            + "device.badControl.type=MSD\n"
            + "device.badControl.service=SampleVendor.VendorDeviceService\n"
            + "device.badControl.control=com.jxfs.control.DoesNotExistControl\n"
        );
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException ex = assertThrows(JxfsException.class, () -> dm.getDevice("badControl"));
        assertEquals(IJxfsConst.JXFS_E_NOCONTROL, ex.getErrorCode());
    }

    @Test
    void getDevice_returnsFreshBoundControlsSharingService() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        IJxfsBaseControl control1 = dm.getDevice("myMagStripe");
        assertNotNull(control1);
        assertTrue(control1 instanceof JxfsBaseControl);
        assertEquals("myMagStripe", control1.getDeviceName());

        IJxfsBaseControl control2 = dm.getDevice("myMagStripe");
        assertNotNull(control2);
        assertNotSame(control1, control2);
        assertTrue(dm.isDeviceActive("myMagStripe"));
    }

    @Test
    void getDevice_throwsExceptionWhenNoDevicesConfigured() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getDevice((Class<?>) null));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void getDevice_returnsMatchingDeviceForControlClass() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        IJxfsBaseControl control = dm.getDevice(IJxfsBaseControl.class);
        assertNotNull(control);
        assertTrue(control instanceof JxfsBaseControl);

        JxfsException noMatch = assertThrows(JxfsException.class, () -> dm.getDevice(String.class));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, noMatch.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForNullKey() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForEmptyKey() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.getValueForKey(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForKeyNotFound() {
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
    void setValueForKey_throwsExceptionForNullKey() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.setValueForKey(null, "value"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void setValueForKey_throwsExceptionForEmptyKey() {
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
    void addKeyValueChangeListener_throwsExceptionForNullListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.addKeyValueChangeListener(null, "key"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_throwsExceptionForNullKey() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(
            JxfsException.class,
            () -> dm.addKeyValueChangeListener((k, v) -> {}, null)
        );
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_registersListener() throws JxfsException {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        dm.addKeyValueChangeListener(listener, "testKey");
        assertDoesNotThrow(() -> dm.setValueForKey("testKey", "value"));
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForNullListener() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.removeKeyValueChangeListener(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForUnknownListener() {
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
    void start_throwsExceptionForNullLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.start(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void start_throwsExceptionForEmptyLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.start(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_throwsExceptionForNullLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.stop(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_throwsExceptionForEmptyLogicalName() {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsException exception = assertThrows(JxfsException.class, () -> dm.stop(""));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void stop_deactivatesServiceWhileRetainingConfigurationAndNotifiesListeners() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        List<JxfsStatusEvent> events = new ArrayList<>();
        dm.addStatusListener(events::add);

        dm.getDevice("myMagStripe");
        assertTrue(dm.isDeviceActive("myMagStripe"));

        dm.stop("myMagStripe");
        assertFalse(dm.isDeviceActive("myMagStripe"));
        assertNotNull(dm.getLocalDeviceInformation("myMagStripe"));

        assertEquals(2, events.size());
        assertEquals(IJxfsConst.JXFS_S_SERVICE_STARTED, events.get(0).getStatus());
        assertEquals(IJxfsConst.JXFS_S_SERVICE_STOPPED, events.get(1).getStatus());
    }

    @Test
    void shutdown_clearsAllControlsAndDevices() throws JxfsException, IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        dm.getDevice("myMagStripe");
        dm.shutdown();
        assertFalse(dm.isDeviceActive("myMagStripe"));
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
    void getLocalDeviceInformation_returnsDeviceInfo() throws IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        JxfsLocalDeviceInformation info = dm.getLocalDeviceInformation("myMagStripe");
        assertNotNull(info);
        assertEquals("myMagStripe", info.getLocalDeviceName());
    }

    @Test
    void getConfiguredDeviceNames_returnsConfiguredDevices() throws IOException {
        createTestPropertiesFile();
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        Set<String> deviceNames = dm.getConfiguredDeviceNames();
        assertEquals(1, deviceNames.size());
        assertTrue(deviceNames.contains("myMagStripe"));
    }

    private void createTestPropertiesFile() throws IOException {
        writeProperties(
            "workstation.name=TestWorkstation\n"
            + "device.myMagStripe.type=MagStripe\n"
            + "device.myMagStripe.service=SampleVendor.VendorDeviceService\n"
            + "device.myMagStripe.description=Test MagStripe Reader\n"
        );
    }

    private void writeProperties(String content) throws IOException {
        File classpathDir = new File("target/classes");
        classpathDir.mkdirs();
        File propsFile = new File(classpathDir, "jxfs.properties");
        try (FileWriter writer = new FileWriter(propsFile)) {
            writer.write(content);
        }
    }
}
