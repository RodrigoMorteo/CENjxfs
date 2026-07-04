package com.jxfs.general;

import com.jxfs.events.IJxfsKeyValueChangeListener;
import com.jxfs.events.JxfsException;
import org.junit.jupiter.api.Test;

import java.io.Serializable;

import static org.junit.jupiter.api.Assertions.*;

class JxfsLocalDeviceInformationTest {

    @Test
    void constructor_noArgs_createsInstance() {
        assertDoesNotThrow(() -> new JxfsLocalDeviceInformation());
    }

    @Test
    void constructor_withArgs_createsInstance() {
        assertDoesNotThrow(() -> new JxfsLocalDeviceInformation("local", "device", "desc", "key"));
    }

    @Test
    void getValueForKey_throwsExceptionForNullKey() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.getValueForKey(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void getValueForKey_throwsExceptionForKeyNotFound() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.getValueForKey("nonexistent"));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void getValueForKey_returnsStoredValue() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        info.setValueForKey("testKey", "testValue");
        Serializable value = info.getValueForKey("testKey");
        assertEquals("testValue", value);
    }

    @Test
    void setValueForKey_throwsExceptionForNullKey() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.setValueForKey(null, "value"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void setValueForKey_storesValue() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        info.setValueForKey("testKey", "testValue");
        assertEquals("testValue", info.getValueForKey("testKey"));
    }

    @Test
    void setValueForKey_removesValueWhenNull() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        info.setValueForKey("testKey", "testValue");
        info.setValueForKey("testKey", null);
        JxfsException exception = assertThrows(JxfsException.class, () -> info.getValueForKey("testKey"));
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_throwsExceptionForNullListener() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.addKeyValueChangeListener(null, "key"));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_throwsExceptionForNullKey() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.addKeyValueChangeListener((IJxfsKeyValueChangeListener) (k, v) -> {}, null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void addKeyValueChangeListener_registersListener() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        info.addKeyValueChangeListener(listener, "testKey");
        assertDoesNotThrow(() -> {
            info.setValueForKey("testKey", "value");
        });
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForNullListener() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        JxfsException exception = assertThrows(JxfsException.class, () -> info.removeKeyValueChangeListener(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, exception.getErrorCode());
    }

    @Test
    void removeKeyValueChangeListener_throwsExceptionForUnknownListener() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        JxfsException exception = assertThrows(JxfsException.class, () -> info.removeKeyValueChangeListener(listener));
        assertEquals(IJxfsConst.JXFS_E_FAILURE, exception.getErrorCode());
    }

    @Test
    void removeKeyValueChangeListener_removesRegisteredListener() throws JxfsException {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        IJxfsKeyValueChangeListener listener = (key, value) -> {};
        info.addKeyValueChangeListener(listener, "testKey");
        info.removeKeyValueChangeListener(listener);
        JxfsException exception = assertThrows(JxfsException.class, () -> info.removeKeyValueChangeListener(listener));
        assertEquals(IJxfsConst.JXFS_E_FAILURE, exception.getErrorCode());
    }

    @Test
    void setTextResource_setsUrl() {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        assertDoesNotThrow(() -> {
            info.setTextResource(null);
        });
    }

    @Test
    void getTextResource_returnsUrl() {
        JxfsLocalDeviceInformation info = new JxfsLocalDeviceInformation();
        assertNull(info.getTextResource());
    }
}
