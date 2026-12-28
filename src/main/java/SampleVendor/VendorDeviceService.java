package SampleVendor;

import com.jxfs.events.JxfsException;
import com.jxfs.general.JxfsVersion;
import com.jxfs.service.AbstractJxfsBaseService;

/**
 * Reference virtual Device Service extending {@link AbstractJxfsBaseService}.
 *
 * <p>Demonstrates how a vendor service plugs into the CEN J/XFS base infrastructure
 * without requiring attached physical hardware. Suitable for local integration testing
 * and sample applications.</p>
 */
public class VendorDeviceService extends AbstractJxfsBaseService {

    /**
     * Constructs a new virtual {@code VendorDeviceService}.
     */
    public VendorDeviceService() {
        super();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JxfsVersion getDeviceServiceVersion(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
        }
        return new JxfsVersion(1, 0, 0, 1, 0, "SampleVendor Virtual Device Service 1.0");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceName(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            String logicalName = (deviceInfo != null && deviceInfo.getLocalDeviceName() != null)
                ? deviceInfo.getLocalDeviceName()
                : "VirtualDevice";
            return "SampleVendor Virtual " + logicalName;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPhysicalDeviceDescription(int control_id) throws JxfsException {
        ensureInitialized();
        synchronized (stateLock) {
            ensureRegistered(control_id);
            ensureOpened(control_id);
            String desc = (deviceInfo != null && deviceInfo.getDescription() != null
                    && !deviceInfo.getDescription().isEmpty())
                ? deviceInfo.getDescription()
                : "Virtual J/XFS Reference Device";
            return "SampleVendor: " + desc;
        }
    }
}