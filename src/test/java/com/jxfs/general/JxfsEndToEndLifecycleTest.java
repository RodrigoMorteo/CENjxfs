package com.jxfs.general;

import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.control.JxfsBaseControl;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration tests verifying the local CEN CWA 16008-1 runtime stack:
 * {@code JxfsDeviceManager → JxfsBaseControl ↔ VendorDeviceService → Async Events}.
 */
class JxfsEndToEndLifecycleTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        File configFile = tempDir.resolve("jxfs-e2e.properties").toFile();
        try (FileWriter writer = new FileWriter(configFile)) {
            writer.write("workstation.name=E2EWorkstation\n");
            writer.write("device.msd1.type=MSD\n");
            writer.write("device.msd1.service=SampleVendor.VendorDeviceService\n");
            writer.write("device.msd1.control=com.jxfs.control.JxfsBaseControl\n");
            writer.write("device.msd1.description=E2E Virtual MagStripe\n");
        }
        System.clearProperty("jxfs.test.mode");
        System.setProperty("jxfs.config.file", configFile.getAbsolutePath());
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

    @Test
    void fullSingleControlLifecycle_throughDeviceManager() throws Exception {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        // Configured before active
        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_CONFIGURED).size());
        assertTrue(dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).isEmpty());

        List<JxfsStatusEvent> dmEvents = new CopyOnWriteArrayList<>();
        dm.addStatusListener(dmEvents::add);

        IJxfsBaseControl control = dm.getDevice("msd1");
        assertTrue(control instanceof JxfsBaseControl);
        assertEquals("msd1", control.getDeviceName());
        assertEquals(1, dm.getDeviceList(IJxfsConst.JXFS_LEVEL_ACTIVE).size());
        assertEquals(1, dmEvents.size());
        assertEquals(IJxfsConst.JXFS_S_SERVICE_STARTED, dmEvents.get(0).getStatus());
        assertEquals(new JxfsBasicType("msd1"), dmEvents.get(0).getDetails());

        // getStatus() works before open()
        JxfsStatus initialStatus = control.getStatus();
        assertFalse(initialStatus.isOpen());
        assertFalse(initialStatus.isClaimed());

        CountDownLatch openLatch = new CountDownLatch(1);
        CountDownLatch closeLatch = new CountDownLatch(1);
        CountDownLatch claimedLatch = new CountDownLatch(1);
        CountDownLatch releasedLatch = new CountDownLatch(1);

        AtomicReference<JxfsOperationCompleteEvent> openEventRef = new AtomicReference<>();
        AtomicReference<JxfsOperationCompleteEvent> closeEventRef = new AtomicReference<>();

        control.addOperationCompleteListener(event -> {
            if (event.getOperationID() == IJxfsConst.JXFS_O_OPEN) {
                openEventRef.set(event);
                openLatch.countDown();
            } else if (event.getOperationID() == IJxfsConst.JXFS_O_CLOSE) {
                closeEventRef.set(event);
                closeLatch.countDown();
            }
        });
        control.addStatusListener(event -> {
            if (event.getStatus() == IJxfsConst.JXFS_S_CLAIMED) {
                claimedLatch.countDown();
            } else if (event.getStatus() == IJxfsConst.JXFS_S_RELEASED) {
                releasedLatch.countDown();
            }
        });

        // Open
        int openId = control.open();
        assertTrue(openLatch.await(2, TimeUnit.SECONDS));
        assertSame(control, openEventRef.get().getSource());
        assertEquals(openId, openEventRef.get().getIdentificationID());
        assertEquals(IJxfsConst.JXFS_RC_SUCCESSFUL, openEventRef.get().getResult());
        assertEquals("SampleVendor Virtual msd1", control.getPhysicalDeviceName());
        assertEquals("SampleVendor: E2E Virtual MagStripe", control.getPhysicalDeviceDescription());
        assertEquals(1, control.getDeviceServiceVersion().getVendorMajor());

        // Claim
        assertTrue(control.claim(1000));
        assertTrue(claimedLatch.await(2, TimeUnit.SECONDS));
        JxfsStatus claimedStatus = control.getStatus();
        assertTrue(claimedStatus.isOpen());
        assertTrue(claimedStatus.isClaimed());
        assertTrue(claimedStatus.isWorking());

        // Release
        assertTrue(control.release(1000));
        assertTrue(releasedLatch.await(2, TimeUnit.SECONDS));
        assertFalse(control.getStatus().isClaimed());

        // Close
        int closeId = control.close();
        assertTrue(closeLatch.await(2, TimeUnit.SECONDS));
        assertSame(control, closeEventRef.get().getSource());
        assertEquals(closeId, closeEventRef.get().getIdentificationID());
        assertFalse(control.getStatus().isOpen());

        // Deregister
        control.deregisterDevice();
        JxfsException afterDereg = assertThrows(JxfsException.class, control::open);
        assertEquals(IJxfsConst.JXFS_E_UNREGISTERED, afterDereg.getErrorCode());
    }

    @Test
    void twoControlsSharingOneService_coordinateClaimAndReceiveShutdown() throws Exception {
        JxfsDeviceManager dm = JxfsDeviceManager.getReference();

        IJxfsBaseControl controlA = dm.getDevice("msd1");
        IJxfsBaseControl controlB = dm.getDevice("msd1");
        assertNotSame(controlA, controlB);

        CountDownLatch claimedA = new CountDownLatch(1);
        CountDownLatch claimedB = new CountDownLatch(1);
        CountDownLatch shutdownA = new CountDownLatch(1);
        CountDownLatch shutdownB = new CountDownLatch(1);
        AtomicReference<Object> claimedSourceA = new AtomicReference<>();
        AtomicReference<Object> claimedSourceB = new AtomicReference<>();

        controlA.addStatusListener(event -> {
            if (event.getStatus() == IJxfsConst.JXFS_S_CLAIMED) {
                claimedSourceA.set(event.getSource());
                claimedA.countDown();
            } else if (event.getStatus() == IJxfsConst.JXFS_S_SHUTDOWN) {
                shutdownA.countDown();
            }
        });
        controlB.addStatusListener(event -> {
            if (event.getStatus() == IJxfsConst.JXFS_S_CLAIMED) {
                claimedSourceB.set(event.getSource());
                claimedB.countDown();
            } else if (event.getStatus() == IJxfsConst.JXFS_S_SHUTDOWN) {
                shutdownB.countDown();
            }
        });

        controlA.open();
        controlB.open();

        assertTrue(controlA.claim(500));
        assertTrue(claimedA.await(2, TimeUnit.SECONDS));
        assertTrue(claimedB.await(2, TimeUnit.SECONDS));
        assertSame(controlA, claimedSourceA.get());
        assertSame(controlB, claimedSourceB.get());

        // Control B cannot claim while Control A holds claim
        assertFalse(controlB.claim(0));

        // Release from A allows B to claim
        assertTrue(controlA.release(500));
        assertTrue(controlB.claim(500));

        // Stopping the service via DM broadcasts JXFS_S_SHUTDOWN and detaches both controls
        dm.stop("msd1");
        assertTrue(shutdownA.await(2, TimeUnit.SECONDS));
        assertTrue(shutdownB.await(2, TimeUnit.SECONDS));

        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, controlA::getStatus).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, controlB::getStatus).getErrorCode()
        );

        // Device remains configured and can be started again
        assertFalse(dm.isDeviceActive("msd1"));
        assertNotNull(dm.getLocalDeviceInformation("msd1"));
        dm.start("msd1");
        assertTrue(dm.isDeviceActive("msd1"));
    }
}
