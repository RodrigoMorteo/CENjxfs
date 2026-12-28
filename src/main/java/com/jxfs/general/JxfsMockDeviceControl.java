package com.jxfs.general;

import java.util.Vector;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.IJxfsIntermediateListener;
import com.jxfs.events.IJxfsOperationCompleteListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsException;
import com.jxfs.general.JxfsStatus;
import com.jxfs.general.JxfsType;
import com.jxfs.general.JxfsVersion;

/**
 * Mock implementation of {@link IJxfsBaseControl} used during Phase 1 Device Manager MVP.
 *
 * @deprecated Replaced by {@link com.jxfs.control.JxfsBaseControl} bound to a real
 *             {@link com.jxfs.service.IJxfsBaseService} (such as {@code SampleVendor.VendorDeviceService}).
 */
@Deprecated
public class JxfsMockDeviceControl implements IJxfsBaseControl {
    
    private String logicalName;
    private boolean isOpen = false;
    private boolean isClaimed = false;
    
    public JxfsMockDeviceControl(String logicalName) {
        this.logicalName = logicalName;
    }
    
    @Override
    public int open() throws JxfsException {
        isOpen = true;
        return 0;
    }
    
    @Override
    public int close() throws JxfsException {
        isOpen = false;
        return 0;
    }
    
    @Override
    public boolean claim(int timeout) throws JxfsException {
        isClaimed = true;
        return true;
    }
    
    @Override
    public boolean claim(String tag, int timeout) throws JxfsException {
        isClaimed = true;
        return true;
    }
    
    @Override
    public boolean release(int timeout) throws JxfsException {
        isClaimed = false;
        return true;
    }
    
    @Override
    public void cancel(int identificationID) throws JxfsException {
        // No-op for mock
    }
    
    @Override
    public JxfsStatus getStatus() throws JxfsException {
        return new JxfsStatus();
    }
    
    @Override
    public java.util.Map getStatus(java.util.List list) throws JxfsException {
        return new java.util.HashMap<>();
    }
    
    @Override
    public boolean addIntermediateListener(IJxfsIntermediateListener l) {
        return true;
    }
    
    @Override
    public boolean addOperationCompleteListener(IJxfsOperationCompleteListener l) {
        return true;
    }
    
    @Override
    public boolean addStatusListener(IJxfsStatusListener l) {
        return true;
    }
    
    @Override
    public boolean removeIntermediateListener(IJxfsIntermediateListener l) {
        return true;
    }
    
    @Override
    public boolean removeOperationCompleteListener(IJxfsOperationCompleteListener l) {
        return true;
    }
    
    @Override
    public boolean removeStatusListener(IJxfsStatusListener l) {
        return true;
    }
    
    @Override
    public String getDeviceName() {
        return logicalName;
    }
    
    @Override
    public JxfsVersion getDeviceControlVersion() {
        return new JxfsVersion(1, 0, 0, 1, 0, "MockDeviceControl");
    }
    
    @Override
    public JxfsVersion getDeviceServiceVersion() throws JxfsException {
        return new JxfsVersion(1, 0, 0, 1, 0, "MockDeviceService");
    }
    
    @Override
    public String getPhysicalDeviceDescription() throws JxfsException {
        return "Mock Device: " + logicalName;
    }
    
    @Override
    public String getPhysicalDeviceName() throws JxfsException {
        return logicalName;
    }
    
    @Override
    public boolean updateFirmware() throws JxfsException {
        return false;
    }
    
    @Override
    public int getFirmwareStatus() throws JxfsException {
        return 0;
    }
    
    @Override
    public JxfsVersion getDeviceFirmwareVersion() throws JxfsException {
        return new JxfsVersion(1, 0, 0, 1, 0, "MockFirmware");
    }
    
    @Override
    public JxfsVersion getRepositoryFirmwareVersion() throws JxfsException {
        return new JxfsVersion(1, 0, 0, 1, 0, "MockRepositoryFirmware");
    }
    
    @Override
    public boolean isPowerSaveModeSupported() throws JxfsException {
        return false;
    }
    
    @Override
    public int wakeUpFromPowerSave() throws JxfsException {
        return -1;
    }
    
    @Override
    public int directIO(int command, JxfsType serializable) throws JxfsException {
        throw new JxfsException(0x8000 + 1, "Not supported");
    }
    
    @Override
    public void deregisterDevice() throws JxfsException {
        // No-op for mock
    }
    
    @Override
    public boolean isInterDependentDevice() throws JxfsException {
        return false;
    }
    
    @Override
    public Vector<?> getInterDependentDevices() throws JxfsException {
        return new Vector<>();
    }
    
    @Override
    public void registerService(com.jxfs.service.IJxfsBaseService myService, com.jxfs.general.JxfsDeviceInformation di) throws JxfsException {
        // No-op for mock
    }
    
    @Override
    public void connectionFailure() {
        // No-op for mock
    }
}
