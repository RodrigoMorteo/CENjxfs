
package com.jxfs.service;

import com.jxfs.events.IJxfsEventNotification;
import com.jxfs.events.JxfsException;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsLocalDeviceInformation;
import com.jxfs.general.JxfsStatus;
import com.jxfs.general.JxfsType;
import com.jxfs.general.JxfsVersion;
import java.util.Vector;

public abstract class AbstractJxfsBaseService implements IJxfsBaseService {

    protected enum ServiceState {
        UNINITIALIZED,
        INITIALIZED,
        OPENED,
        CLAIMED
    }

    protected ServiceState state = ServiceState.UNINITIALIZED;
    protected int claimedControlId = -1;
    protected String claimedTag = null;

    @Override
    public void initialize(JxfsLocalDeviceInformation your_info) throws JxfsException {
        state = ServiceState.INITIALIZED;
    }

    @Override
    public int open(int control_id) throws JxfsException {
        if (state == ServiceState.OPENED || state == ServiceState.CLAIMED) {
            throw new JxfsException(IJxfsConst.JXFS_E_OPEN);
        }
        state = ServiceState.OPENED;
        // In a real implementation, this would be a unique ID.
        return 1;
    }

    @Override
    public int close(int control_id) throws JxfsException {
        if (state != ServiceState.OPENED && state != ServiceState.CLAIMED) {
            throw new JxfsException(IJxfsConst.JXFS_E_CLOSED);
        }
        if (state == ServiceState.CLAIMED) {
            throw new JxfsException(IJxfsConst.JXFS_E_CLAIMED);
        }
        state = ServiceState.INITIALIZED;
        return 1;
    }

    @Override
    public boolean claim(int timeout, int control_id) throws JxfsException {
        return claim(null, timeout, control_id);
    }

    @Override
    public boolean claim(String tag, int timeout, int control_id) throws JxfsException {
        if (state != ServiceState.OPENED) {
            throw new JxfsException(IJxfsConst.JXFS_E_CLOSED);
        }
        if (state == ServiceState.CLAIMED) {
            throw new JxfsException(IJxfsConst.JXFS_E_CLAIMED);
        }
        state = ServiceState.CLAIMED;
        claimedControlId = control_id;
        claimedTag = tag;
        return true;
    }

    @Override
    public boolean release(int timeout, int control_id) throws JxfsException {
        if (state != ServiceState.CLAIMED) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOTCLAIMED);
        }
        if (claimedControlId != control_id) {
            throw new JxfsException(IJxfsConst.JXFS_E_NOTCLAIMED);
        }
        state = ServiceState.OPENED;
        claimedControlId = -1;
        claimedTag = null;
        return true;
    }

    @Override
    public void cancel(int identificationID, int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public JxfsStatus getStatus(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public JxfsVersion getDeviceServiceVersion(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public String getPhysicalDeviceDescription(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public String getPhysicalDeviceName(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public boolean updateFirmware(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public int getFirmwareStatus(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public JxfsVersion getDeviceFirmwareVersion(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public JxfsVersion getRepositoryFirmwareVersion(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public boolean isPowerSaveModeSupported(int control_id) throws JxfsException {
        return false;
    }

    @Override
    public int wakeUpFromPowerSave(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public int directIO(int command, JxfsType serializable, int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public int registerControl(String device_control_type, IJxfsEventNotification callbacks_implementing_control) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public void deregisterControl(int control_id) throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }

    @Override
    public void connectionFailure(int control_id) {
        // Default implementation does nothing
    }

    @Override
    public void shutdown() throws JxfsException {
        // Default implementation does nothing
    }

    @Override
    public boolean isInterdependentDevice() throws JxfsException {
        return false;
    }

    @Override
    public Vector getInterDependentDevices() throws JxfsException {
        throw new JxfsException(IJxfsConst.JXFS_E_NOT_SUPPORTED);
    }
}
