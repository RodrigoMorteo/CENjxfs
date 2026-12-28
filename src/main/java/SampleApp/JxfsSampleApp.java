package SampleApp;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.JxfsException;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsDeviceManager;
import com.jxfs.general.JxfsStatus;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Minimal sample application demonstrating the local CEN J/XFS lifecycle:
 * DeviceManager lookup, listener registration, async {@code open}, {@code claim},
 * {@code getStatus}, {@code release}, async {@code close}, and {@code deregisterDevice}.
 */
public class JxfsSampleApp {

    /**
     * Runs the local sample lifecycle against the first configured device in {@code jxfs.properties}.
     *
     * @param args Optional logical device name as {@code args[0]} (defaults to {@code "device1"}).
     */
    public static void main(String[] args) {
        String logicalName = (args != null && args.length > 0) ? args[0] : "device1";
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        try {
            IJxfsBaseControl control = dm.getDevice(logicalName);

            CountDownLatch openLatch = new CountDownLatch(1);
            CountDownLatch closeLatch = new CountDownLatch(1);

            control.addOperationCompleteListener(event -> {
                if (event.getOperationID() == IJxfsConst.JXFS_O_OPEN) {
                    openLatch.countDown();
                } else if (event.getOperationID() == IJxfsConst.JXFS_O_CLOSE) {
                    closeLatch.countDown();
                }
            });

            control.open();
            openLatch.await(2, TimeUnit.SECONDS);

            control.claim(1000);
            JxfsStatus status = control.getStatus();
            System.out.println("Device " + control.getDeviceName() + " status: " + status);

            control.release(1000);
            control.close();
            closeLatch.await(2, TimeUnit.SECONDS);

            control.deregisterDevice();
            System.out.println("Finished");
        } catch (JxfsException | InterruptedException e) {
            System.err.println("Sample app failed: " + e.getMessage());
        } finally {
            dm.shutdown();
        }
    }
}
