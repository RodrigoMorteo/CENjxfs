package com.jxfs.control;

import SampleVendor.VendorDeviceService;
import com.jxfs.events.IJxfsOperationCompleteListener;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsLocalDeviceInformation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AbstractJxfsBaseControlTest {

    private JxfsBaseControl control;
    private VendorDeviceService service;
    private JxfsLocalDeviceInformation info;

    @BeforeEach
    void setUp() throws JxfsException {
        control = new JxfsBaseControl();
        service = new VendorDeviceService();
        info = new JxfsLocalDeviceInformation(
            "dev1",
            "dev1@Host",
            "Virtual Test Device",
            "dev1"
        );
        service.initialize(info);
    }

    @AfterEach
    void tearDown() {
        if (control != null) {
            control.shutdown();
        }
    }

    @Test
    void eventDispatching_replacesSourceWithControl() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Object> observedSource = new AtomicReference<>();

        IJxfsOperationCompleteListener listener = e -> {
            observedSource.set(e.getSource());
            latch.countDown();
        };

        assertTrue(control.addOperationCompleteListener(listener));
        assertFalse(control.addOperationCompleteListener(listener)); // Duplicate rejected
        assertFalse(control.addOperationCompleteListener(null));

        JxfsOperationCompleteEvent event = new JxfsOperationCompleteEvent(
            service,
            IJxfsConst.JXFS_O_OPEN,
            1,
            IJxfsConst.JXFS_RC_SUCCESSFUL
        );
        control.fireOperationCompleteEvent(event);

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertSame(control, observedSource.get());

        assertTrue(control.removeOperationCompleteListener(listener));
        assertFalse(control.removeOperationCompleteListener(listener));
    }

    @Test
    void unregisteredControl_throwsUnregisteredForServiceMethods() {
        assertFalse(control.isRegistered());
        assertNull(control.getDeviceName());

        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.open()).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.close()).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.claim(0)).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.release(0)).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.getStatus()).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.deregisterDevice()).getErrorCode()
        );
    }

    @Test
    void registerServiceAndDelegateLifecycle_worksEndToEnd() throws Exception {
        control.registerService(service, info);
        assertTrue(control.isRegistered());
        assertEquals("dev1", control.getDeviceName());

        // Double registration fails with JXFS_E_ILLEGAL
        JxfsException dup = assertThrows(
            JxfsException.class,
            () -> control.registerService(service, info)
        );
        assertEquals(IJxfsConst.JXFS_E_ILLEGAL, dup.getErrorCode());

        // Selector getStatus(List) throws JXFS_E_NOT_SUPPORTED
        JxfsException notSup = assertThrows(
            JxfsException.class,
            () -> control.getStatus(Collections.emptyList())
        );
        assertEquals(IJxfsConst.JXFS_E_NOT_SUPPORTED, notSup.getErrorCode());

        CountDownLatch openLatch = new CountDownLatch(1);
        CountDownLatch closeLatch = new CountDownLatch(1);
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsConst.JXFS_O_OPEN) {
                openLatch.countDown();
            } else if (e.getOperationID() == IJxfsConst.JXFS_O_CLOSE) {
                closeLatch.countDown();
            }
        });

        control.open();
        assertTrue(openLatch.await(2, TimeUnit.SECONDS));
        assertTrue(control.getStatus().isOpen());

        assertTrue(control.claim(500));
        assertTrue(control.getStatus().isClaimed());
        assertTrue(control.release(500));
        assertFalse(control.getStatus().isClaimed());

        control.close();
        assertTrue(closeLatch.await(2, TimeUnit.SECONDS));

        control.deregisterDevice();
        assertFalse(control.isRegistered());
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.open()).getErrorCode()
        );
    }

    @Test
    void shutdownStatusEvent_detachesControlAndStillNotifiesListener() throws Exception {
        control.registerService(service, info);

        CountDownLatch shutdownLatch = new CountDownLatch(1);
        AtomicReference<JxfsStatusEvent> received = new AtomicReference<>();
        control.addStatusListener(e -> {
            received.set(e);
            shutdownLatch.countDown();
        });

        service.shutdown();

        assertTrue(shutdownLatch.await(2, TimeUnit.SECONDS));
        assertNotNull(received.get());
        assertEquals(IJxfsConst.JXFS_S_SHUTDOWN, received.get().getStatus());
        assertSame(control, received.get().getSource());
        assertFalse(control.isRegistered());
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.getStatus()).getErrorCode()
        );
    }

    @Test
    void connectionFailure_detachesControlAndFiresRemoteFailureEvent() throws Exception {
        control.registerService(service, info);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<JxfsStatusEvent> received = new AtomicReference<>();
        control.addStatusListener(e -> {
            received.set(e);
            latch.countDown();
        });

        control.connectionFailure();

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertNotNull(received.get());
        assertEquals(IJxfsConst.JXFS_S_REMOTEFAILURE, received.get().getStatus());
        assertSame(control, received.get().getSource());
        assertFalse(control.isRegistered());
    }

    @Test
    void listenerRuntimeException_doesNotKillDispatcherThread() throws Exception {
        CountDownLatch secondListenerLatch = new CountDownLatch(1);
        control.addOperationCompleteListener(e -> {
            throw new RuntimeException("boom");
        });
        control.addOperationCompleteListener(e -> secondListenerLatch.countDown());

        control.fireOperationCompleteEvent(
            new JxfsOperationCompleteEvent(service, IJxfsConst.JXFS_O_OPEN, 1, IJxfsConst.JXFS_RC_SUCCESSFUL)
        );

        assertTrue(secondListenerLatch.await(2, TimeUnit.SECONDS));
    }
}
