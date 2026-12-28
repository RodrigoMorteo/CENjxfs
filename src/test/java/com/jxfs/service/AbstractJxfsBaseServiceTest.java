package com.jxfs.service;

import com.jxfs.events.IJxfsEventNotification;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsIntermediateEvent;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsLocalDeviceInformation;
import com.jxfs.general.JxfsStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AbstractJxfsBaseServiceTest {

    private TestService service;
    private JxfsLocalDeviceInformation deviceInfo;

    static class TestService extends AbstractJxfsBaseService {
        final AtomicInteger openHookCount = new AtomicInteger(0);
        final AtomicInteger closeHookCount = new AtomicInteger(0);
        final AtomicInteger shutdownHookCount = new AtomicInteger(0);

        @Override
        protected void onOpen() {
            openHookCount.incrementAndGet();
        }

        @Override
        protected void onClose() {
            closeHookCount.incrementAndGet();
        }

        @Override
        protected void onShutdown() {
            shutdownHookCount.incrementAndGet();
        }
    }

    static class RecordingCallback implements IJxfsEventNotification {
        final List<JxfsOperationCompleteEvent> ocEvents = new ArrayList<>();
        final List<JxfsIntermediateEvent> intermediateEvents = new ArrayList<>();
        final List<JxfsStatusEvent> statusEvents = new ArrayList<>();

        @Override
        public void fireIntermediateEvent(JxfsIntermediateEvent e) {
            intermediateEvents.add(e);
        }

        @Override
        public void fireOperationCompleteEvent(JxfsOperationCompleteEvent e) {
            ocEvents.add(e);
        }

        @Override
        public void fireStatusEvent(JxfsStatusEvent e) {
            statusEvents.add(e);
        }
    }

    @BeforeEach
    void setUp() {
        service = new TestService();
        deviceInfo = new JxfsLocalDeviceInformation(
            "testDevice",
            "testDevice@TestHost",
            "Test Virtual Device",
            "testDevice"
        );
    }

    @Test
    void operationsBeforeInitialize_throwFailure() {
        RecordingCallback callback = new RecordingCallback();
        JxfsException ex = assertThrows(
            JxfsException.class,
            () -> service.registerControl("IJxfsBaseControl", callback)
        );
        assertEquals(IJxfsConst.JXFS_E_FAILURE, ex.getErrorCode());
    }

    @Test
    void initialize_throwsParameterInvalidOnNullInfo() {
        JxfsException ex = assertThrows(JxfsException.class, () -> service.initialize(null));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, ex.getErrorCode());
    }

    @Test
    void registerControl_assignsIdsStartingAtValidControlIdAndRejectsDuplicates() throws JxfsException {
        service.initialize(deviceInfo);
        RecordingCallback cb1 = new RecordingCallback();
        RecordingCallback cb2 = new RecordingCallback();

        int id1 = service.registerControl("IJxfsBaseControl", cb1);
        int id2 = service.registerControl("IJxfsBaseControl", cb2);

        assertEquals(IJxfsConst.JXFS_VALID_CONTROLID, id1);
        assertEquals(IJxfsConst.JXFS_VALID_CONTROLID + 1, id2);

        JxfsException dup = assertThrows(
            JxfsException.class,
            () -> service.registerControl("IJxfsBaseControl", cb1)
        );
        assertEquals(IJxfsConst.JXFS_E_EXISTS, dup.getErrorCode());

        JxfsException badArg = assertThrows(
            JxfsException.class,
            () -> service.registerControl("", cb2)
        );
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, badArg.getErrorCode());
    }

    @Test
    void openAndClose_emitOperationCompleteEventsAndInvokeHooksOnceAcrossMultipleControls() throws JxfsException {
        service.initialize(deviceInfo);
        RecordingCallback cb1 = new RecordingCallback();
        RecordingCallback cb2 = new RecordingCallback();
        int id1 = service.registerControl("IJxfsBaseControl", cb1);
        int id2 = service.registerControl("IJxfsBaseControl", cb2);

        int openId1 = service.open(id1);
        int openId2 = service.open(id2);

        assertNotEquals(openId1, openId2);
        assertEquals(1, service.openHookCount.get());
        assertEquals(1, cb1.ocEvents.size());
        assertEquals(IJxfsConst.JXFS_O_OPEN, cb1.ocEvents.get(0).getOperationID());
        assertEquals(openId1, cb1.ocEvents.get(0).getIdentificationID());
        assertEquals(IJxfsConst.JXFS_RC_SUCCESSFUL, cb1.ocEvents.get(0).getResult());
        assertTrue(service.getStatus(id1).isOpen());

        // Double open by same control throws JXFS_E_OPEN
        JxfsException alreadyOpen = assertThrows(JxfsException.class, () -> service.open(id1));
        assertEquals(IJxfsConst.JXFS_E_OPEN, alreadyOpen.getErrorCode());

        // Deregister while open throws JXFS_E_OPEN
        JxfsException deregOpen = assertThrows(JxfsException.class, () -> service.deregisterControl(id1));
        assertEquals(IJxfsConst.JXFS_E_OPEN, deregOpen.getErrorCode());

        // Close first control: device remains open until second closes
        int closeId1 = service.close(id1);
        assertEquals(0, service.closeHookCount.get());
        assertTrue(service.getStatus(id2).isOpen());
        assertEquals(IJxfsConst.JXFS_O_CLOSE, cb1.ocEvents.get(1).getOperationID());
        assertEquals(closeId1, cb1.ocEvents.get(1).getIdentificationID());

        // Close second control: physical close hook runs
        service.close(id2);
        assertEquals(1, service.closeHookCount.get());
        assertFalse(service.getStatus(id2).isOpen());

        service.deregisterControl(id1);
        service.deregisterControl(id2);
        assertEquals(0, service.getRegisteredControlCount());
    }

    @Test
    void claimAndRelease_enforcesRulesAndBroadcastsDistinctStatusEvents() throws JxfsException {
        service.initialize(deviceInfo);
        RecordingCallback cb1 = new RecordingCallback();
        RecordingCallback cb2 = new RecordingCallback();
        int id1 = service.registerControl("IJxfsBaseControl", cb1);
        int id2 = service.registerControl("IJxfsBaseControl", cb2);

        // Claim before open throws JXFS_E_CLOSED
        JxfsException closedEx = assertThrows(JxfsException.class, () -> service.claim("tag1", 0, id1));
        assertEquals(IJxfsConst.JXFS_E_CLOSED, closedEx.getErrorCode());

        service.open(id1);
        service.open(id2);

        // Invalid timeout throws JXFS_E_PARAMETER_INVALID
        JxfsException badTimeout = assertThrows(JxfsException.class, () -> service.claim("tag1", -2, id1));
        assertEquals(IJxfsConst.JXFS_E_PARAMETER_INVALID, badTimeout.getErrorCode());

        assertTrue(service.claim("tag1", 100, id1));
        assertTrue(service.getStatus(id1).isClaimed());

        // Both registered controls received JXFS_S_CLAIMED with distinct event objects
        assertEquals(1, cb1.statusEvents.size());
        assertEquals(1, cb2.statusEvents.size());
        assertEquals(IJxfsConst.JXFS_S_CLAIMED, cb1.statusEvents.get(0).getStatus());
        assertEquals(IJxfsConst.JXFS_S_CLAIMED, cb2.statusEvents.get(0).getStatus());
        assertNotSame(cb1.statusEvents.get(0), cb2.statusEvents.get(0));

        // Same control claiming again throws JXFS_E_CLAIMED
        JxfsException alreadyClaimed = assertThrows(JxfsException.class, () -> service.claim("tag1", 0, id1));
        assertEquals(IJxfsConst.JXFS_E_CLAIMED, alreadyClaimed.getErrorCode());

        // Different control attempting claim gets false (non-blocking Phase 2 scope)
        assertFalse(service.claim("tag2", 0, id2));

        // Close while claimed throws JXFS_E_CLAIMED
        JxfsException closeClaimed = assertThrows(JxfsException.class, () -> service.close(id1));
        assertEquals(IJxfsConst.JXFS_E_CLAIMED, closeClaimed.getErrorCode());

        // Release by non-owner throws JXFS_E_NOTCLAIMED
        JxfsException notOwner = assertThrows(JxfsException.class, () -> service.release(0, id2));
        assertEquals(IJxfsConst.JXFS_E_NOTCLAIMED, notOwner.getErrorCode());

        // Owner releases
        assertTrue(service.release(100, id1));
        assertFalse(service.getStatus(id1).isClaimed());
        assertEquals(IJxfsConst.JXFS_S_RELEASED, cb1.statusEvents.get(1).getStatus());
        assertEquals(IJxfsConst.JXFS_S_RELEASED, cb2.statusEvents.get(1).getStatus());

        // Now second control can claim
        assertTrue(service.claim("tag2", 0, id2));
    }

    @Test
    void getStatus_returnsDefensiveCopy() throws JxfsException {
        service.initialize(deviceInfo);
        int id = service.registerControl("IJxfsBaseControl", new RecordingCallback());

        JxfsStatus snapshot = service.getStatus(id);
        assertFalse(snapshot.isOpen());
        snapshot.setProperty("open", true);

        assertFalse(service.getStatus(id).isOpen());
    }

    @Test
    void connectionFailure_releasesClosesAndDeregistersControl() throws JxfsException {
        service.initialize(deviceInfo);
        RecordingCallback cb1 = new RecordingCallback();
        RecordingCallback cb2 = new RecordingCallback();
        int id1 = service.registerControl("IJxfsBaseControl", cb1);
        int id2 = service.registerControl("IJxfsBaseControl", cb2);

        service.open(id1);
        service.claim("tag1", 0, id1);

        service.connectionFailure(id1);

        assertEquals(1, service.closeHookCount.get());
        assertFalse(service.getStatus(id2).isOpen());
        assertFalse(service.getStatus(id2).isClaimed());
        assertEquals(IJxfsConst.JXFS_S_RELEASED, cb2.statusEvents.get(cb2.statusEvents.size() - 1).getStatus());

        JxfsException unreg = assertThrows(JxfsException.class, () -> service.open(id1));
        assertEquals(IJxfsConst.JXFS_E_UNREGISTERED, unreg.getErrorCode());
    }

    @Test
    void shutdown_broadcastsShutdownEventAndResetsService() throws JxfsException {
        service.initialize(deviceInfo);
        RecordingCallback cb1 = new RecordingCallback();
        RecordingCallback cb2 = new RecordingCallback();
        int id1 = service.registerControl("IJxfsBaseControl", cb1);
        service.registerControl("IJxfsBaseControl", cb2);
        service.open(id1);

        service.shutdown();

        assertEquals(1, service.shutdownHookCount.get());
        assertEquals(0, service.getRegisteredControlCount());
        assertEquals(IJxfsConst.JXFS_S_SHUTDOWN, cb1.statusEvents.get(0).getStatus());
        assertEquals(IJxfsConst.JXFS_S_SHUTDOWN, cb2.statusEvents.get(0).getStatus());

        JxfsException uninit = assertThrows(JxfsException.class, () -> service.getStatus(id1));
        assertEquals(IJxfsConst.JXFS_E_FAILURE, uninit.getErrorCode());
    }
}
