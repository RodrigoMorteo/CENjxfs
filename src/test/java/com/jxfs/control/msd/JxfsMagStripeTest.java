package com.jxfs.control.msd;

import SampleVendor.VendorDeviceService;
import SampleVendor.VirtualMagStripeService;
import com.jxfs.control.IJxfsBaseControl;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import com.jxfs.general.IJxfsConst;
import com.jxfs.general.JxfsConfiguration;
import com.jxfs.general.JxfsDeviceInformation;
import com.jxfs.general.JxfsDeviceManager;
import com.jxfs.general.JxfsLocalDeviceInformation;
import com.jxfs.general.JxfsMediaStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Vector;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit and integration tests for the Magnetic Stripe Device (MSD) stack:
 * {@link JxfsMagStripe}, {@link com.jxfs.service.AbstractJxfsMagStripeService},
 * {@link VirtualMagStripeService}, and {@link JxfsDeviceManager} discovery.
 */
class JxfsMagStripeTest {

    private JxfsMagStripe control;
    private VirtualMagStripeService service;
    private JxfsLocalDeviceInformation info;

    @BeforeEach
    void setUp() throws JxfsException {
        control = new JxfsMagStripe();
        service = new VirtualMagStripeService();
        info = new JxfsLocalDeviceInformation("msd1", "msd1@Host", "Virtual MSD", "msd1");
        service.initialize(info);
    }

    @AfterEach
    void tearDown() {
        if (control != null) {
            control.shutdown();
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
    void registerService_rejectsNonMsdService() throws JxfsException {
        VendorDeviceService genericService = new VendorDeviceService();
        genericService.initialize(info);

        JxfsException ex = assertThrows(
            JxfsException.class,
            () -> control.registerService(genericService, info)
        );
        assertEquals(IJxfsConst.JXFS_E_NOSERVICE, ex.getErrorCode());
    }

    @Test
    void properties_enforcesOpenGuardExceptDeviceType() throws JxfsException {
        assertEquals(
            IJxfsConst.JXFS_E_UNREGISTERED,
            assertThrows(JxfsException.class, () -> control.getDeviceType()).getErrorCode()
        );

        control.registerService(service, info);

        // deviceType is available prior to open() per CWA 14923-3
        assertEquals(
            IJxfsMSDConst.JXFS_MSD_TYPE_SWIPE | IJxfsMSDConst.JXFS_MSD_TYPE_DIP,
            control.getDeviceType()
        );

        // mediaStatus and track capabilities require open()
        assertEquals(
            IJxfsConst.JXFS_E_CLOSED,
            assertThrows(JxfsException.class, () -> control.getMediaStatus()).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_CLOSED,
            assertThrows(JxfsException.class, () -> control.getSupportedReadTracks()).getErrorCode()
        );
        assertEquals(
            IJxfsConst.JXFS_E_CLOSED,
            assertThrows(JxfsException.class, () -> control.getSupportedWriteTracks()).getErrorCode()
        );

        control.open();
        assertTrue(control.getMediaStatus().isNoMedia());
        assertTrue(control.getSupportedReadTracks().allTracks());
        assertTrue(control.getSupportedWriteTracks().allTracks());
    }

    @Test
    void readAndWriteValidation_rejectsNullEmptyAndUnsupportedTracks() throws JxfsException {
        VirtualMagStripeService track2Only = new VirtualMagStripeService(
            IJxfsMSDConst.JXFS_MSD_TYPE_SWIPE,
            new JxfsMSDTracks(false, true, false),
            new JxfsMSDTracks(false, true, false)
        );
        track2Only.initialize(info);
        control.registerService(track2Only, info);
        control.open();

        assertEquals(
            IJxfsConst.JXFS_E_PARAMETER_INVALID,
            assertThrows(JxfsException.class, () -> control.readData(null)).getErrorCode()
        );
        assertEquals(
            IJxfsMSDConst.JXFS_E_MSD_NOTRACKS,
            assertThrows(
                JxfsException.class,
                () -> control.readData(new JxfsMSDTrackSelection(false, false, false))
            ).getErrorCode()
        );
        assertEquals(
            IJxfsMSDConst.JXFS_E_MSD_NOTSUPPORTEDTRACK,
            assertThrows(
                JxfsException.class,
                () -> control.readData(new JxfsMSDTrackSelection(true, true, false))
            ).getErrorCode()
        );

        assertEquals(
            IJxfsConst.JXFS_E_PARAMETER_INVALID,
            assertThrows(JxfsException.class, () -> control.writeData(null, false)).getErrorCode()
        );

        Vector<byte[]> tooMany = new Vector<>();
        tooMany.add(new byte[] {1});
        tooMany.add(new byte[] {2});
        tooMany.add(new byte[] {3});
        tooMany.add(new byte[] {4});
        assertEquals(
            IJxfsConst.JXFS_E_PARAMETER_INVALID,
            assertThrows(JxfsException.class, () -> control.writeData(tooMany, false)).getErrorCode()
        );

        Vector<byte[]> allNull = new Vector<>();
        allNull.add(null);
        allNull.add(null);
        assertEquals(
            IJxfsMSDConst.JXFS_E_MSD_NOTRACKS,
            assertThrows(JxfsException.class, () -> control.writeData(allNull, false)).getErrorCode()
        );

        Vector<byte[]> unsupportedWrite = new Vector<>();
        unsupportedWrite.add("TRACK1".getBytes(StandardCharsets.US_ASCII));
        assertEquals(
            IJxfsMSDConst.JXFS_E_MSD_NOTSUPPORTEDTRACK,
            assertThrows(JxfsException.class, () -> control.writeData(unsupportedWrite, false)).getErrorCode()
        );
    }

    @Test
    void readData_handlesNoMediaFullReadPartialReadAndMediaStatusEvents() throws Exception {
        control.registerService(service, info);

        CountDownLatch mediaPresentLatch = new CountDownLatch(1);
        CountDownLatch mediaRemovedLatch = new CountDownLatch(1);
        AtomicReference<JxfsStatusEvent> presentEventRef = new AtomicReference<>();

        control.addStatusListener(event -> {
            if (event.getStatus() == IJxfsMSDConst.JXFS_S_MSD_MEDIA_STATUS) {
                JxfsMediaStatus ms = (JxfsMediaStatus) event.getDetails();
                if (ms.isPresent()) {
                    presentEventRef.set(event);
                    mediaPresentLatch.countDown();
                } else if (ms.isNoMedia()) {
                    mediaRemovedLatch.countDown();
                }
            }
        });

        control.open();

        // 1. Read with no card -> JXFS_E_MSD_NOMEDIA
        CountDownLatch noMediaLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> eventRef = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_READDATA) {
                eventRef.set(e);
                noMediaLatch.countDown();
            }
        });

        int id1 = control.readData(new JxfsMSDTrackSelection(true, true, false));
        assertTrue(noMediaLatch.await(2, TimeUnit.SECONDS));
        assertSame(control, eventRef.get().getSource());
        assertEquals(id1, eventRef.get().getIdentificationID());
        assertEquals(IJxfsMSDConst.JXFS_E_MSD_NOMEDIA, eventRef.get().getResult());

        // 2. Insert card with Track 1 & Track 2 (Track 3 blank)
        byte[] t1 = "B4111111111111111^DOE/JOHN^2912".getBytes(StandardCharsets.US_ASCII);
        byte[] t2 = "4111111111111111=2912101".getBytes(StandardCharsets.US_ASCII);
        service.insertCard(t1, t2, null);

        assertTrue(mediaPresentLatch.await(2, TimeUnit.SECONDS));
        assertSame(control, presentEventRef.get().getSource());
        assertTrue(control.getMediaStatus().isPresent());

        // 3. Read Tracks 1 & 2 -> JXFS_RC_SUCCESSFUL
        CountDownLatch successLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> successEvent = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_READDATA && e.getIdentificationID() != id1) {
                successEvent.set(e);
                successLatch.countDown();
            }
        });

        int id2 = control.readData(new JxfsMSDTrackSelection(true, true, false));
        assertTrue(successLatch.await(2, TimeUnit.SECONDS));
        assertEquals(id2, successEvent.get().getIdentificationID());
        assertEquals(IJxfsConst.JXFS_RC_SUCCESSFUL, successEvent.get().getResult());
        JxfsMSDReadData readData = (JxfsMSDReadData) successEvent.get().getData();
        assertArrayEquals(t1, readData.getTrack1());
        assertArrayEquals(t2, readData.getTrack2());
        assertNull(readData.getTrack3());
        assertEquals(new JxfsMSDTracks(true, true, false), readData.getTracksRead());

        // 4. Read all 3 tracks (Track 3 is blank) -> JXFS_E_MSD_READFAILURE with partial data
        CountDownLatch partialLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> partialEvent = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_READDATA
                    && e.getIdentificationID() != id1
                    && e.getIdentificationID() != id2) {
                partialEvent.set(e);
                partialLatch.countDown();
            }
        });

        control.readData(new JxfsMSDTrackSelection(true, true, true));
        assertTrue(partialLatch.await(2, TimeUnit.SECONDS));
        assertEquals(IJxfsMSDConst.JXFS_E_MSD_READFAILURE, partialEvent.get().getResult());
        JxfsMSDReadData partialData = (JxfsMSDReadData) partialEvent.get().getData();
        assertEquals(IJxfsMSDConst.JXFS_MSD_TRACK_OK, partialData.getTrack1Status());
        assertEquals(IJxfsMSDConst.JXFS_MSD_TRACK_OK, partialData.getTrack2Status());
        assertEquals(IJxfsMSDConst.JXFS_MSD_TRACK_NO_DATA, partialData.getTrack3Status());

        // 5. Remove card -> status event
        service.removeCard();
        assertTrue(mediaRemovedLatch.await(2, TimeUnit.SECONDS));
        assertTrue(control.getMediaStatus().isNoMedia());
    }

    @Test
    void writeData_writesTracksAndHonorsNewCardFlag() throws Exception {
        control.registerService(service, info);
        control.open();
        service.insertCard(null, null, null);

        byte[] newT2 = "5555444433332222=2810".getBytes(StandardCharsets.US_ASCII);
        Vector<byte[]> writeVec = new Vector<>();
        writeVec.add(null);
        writeVec.add(newT2);

        // newCard=true while card already present -> JXFS_E_CANCELLED per CWA 14923-3
        CountDownLatch cancelLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> cancelEvent = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_WRITEDATA && cancelEvent.get() == null) {
                cancelEvent.set(e);
                cancelLatch.countDown();
            }
        });
        control.writeData(writeVec, true);
        assertTrue(cancelLatch.await(2, TimeUnit.SECONDS));
        assertEquals(IJxfsConst.JXFS_E_CANCELLED, cancelEvent.get().getResult());

        // newCard=false -> writes Track 2 and returns JxfsMSDTracks(false, true, false)
        CountDownLatch writeLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> writeEvent = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_WRITEDATA
                    && e.getIdentificationID() != cancelEvent.get().getIdentificationID()) {
                writeEvent.set(e);
                writeLatch.countDown();
            }
        });
        control.writeData(writeVec, false);
        assertTrue(writeLatch.await(2, TimeUnit.SECONDS));
        assertEquals(IJxfsConst.JXFS_RC_SUCCESSFUL, writeEvent.get().getResult());
        assertEquals(new JxfsMSDTracks(false, true, false), writeEvent.get().getData());

        // Subsequent readData returns the newly written Track 2
        CountDownLatch readLatch = new CountDownLatch(1);
        AtomicReference<JxfsOperationCompleteEvent> readEvent = new AtomicReference<>();
        control.addOperationCompleteListener(e -> {
            if (e.getOperationID() == IJxfsMSDConst.JXFS_O_MSD_READDATA) {
                readEvent.set(e);
                readLatch.countDown();
            }
        });
        control.readData(new JxfsMSDTrackSelection(false, true, false));
        assertTrue(readLatch.await(2, TimeUnit.SECONDS));
        assertEquals(IJxfsConst.JXFS_RC_SUCCESSFUL, readEvent.get().getResult());
        assertArrayEquals(newT2, ((JxfsMSDReadData) readEvent.get().getData()).getTrack2());
    }

    @Test
    void claimExclusivity_blocksOtherControlFromReadingOrWriting() throws Exception {
        JxfsMagStripe control2 = new JxfsMagStripe();
        try {
            control.registerService(service, info);
            control2.registerService(service, info);
            control.open();
            control2.open();

            assertTrue(control.claim(500));

            JxfsException readBlocked = assertThrows(
                JxfsException.class,
                () -> control2.readData(new JxfsMSDTrackSelection(false, true, false))
            );
            assertEquals(IJxfsConst.JXFS_E_CLAIMED, readBlocked.getErrorCode());

            Vector<byte[]> vec = new Vector<>();
            vec.add("DATA".getBytes(StandardCharsets.US_ASCII));
            JxfsException writeBlocked = assertThrows(
                JxfsException.class,
                () -> control2.writeData(vec, false)
            );
            assertEquals(IJxfsConst.JXFS_E_CLAIMED, writeBlocked.getErrorCode());
        } finally {
            control2.shutdown();
        }
    }

    @Test
    void deviceManagerDiscovery_returnsTypedMsdControl(@TempDir Path tempDir) throws Exception {
        File cfg = tempDir.resolve("jxfs-msd.properties").toFile();
        try (FileWriter w = new FileWriter(cfg)) {
            w.write("workstation.name=MSDWorkstation\n");
            w.write("device.msdReader.type=MSD\n");
            w.write("device.msdReader.service=SampleVendor.VirtualMagStripeService\n");
            w.write("device.msdReader.control=com.jxfs.control.msd.JxfsMagStripe\n");
            w.write("device.msdReader.description=Lobby Swipe Reader\n");
            w.write("device.pinPad.type=PIN\n");
            w.write("device.pinPad.service=SampleVendor.VendorDeviceService\n");
            w.write("device.pinPad.control=com.jxfs.control.JxfsBaseControl\n");
            w.write("device.pinPad.description=PIN Pad\n");
        }
        System.setProperty("jxfs.config.file", cfg.getAbsolutePath());
        resetSingleton(JxfsConfiguration.class);
        resetSingleton(JxfsDeviceManager.class);

        JxfsDeviceManager dm = JxfsDeviceManager.getReference();
        try {
            Vector<JxfsDeviceInformation> msdList =
                dm.getDeviceListFor(IJxfsMagStripeControl.class, IJxfsConst.JXFS_LEVEL_CONFIGURED);
            assertEquals(1, msdList.size());
            assertEquals("msdReader", msdList.get(0).getLocalDeviceName());

            IJxfsBaseControl resolved = dm.getDevice(IJxfsMagStripeControl.class);
            assertTrue(resolved instanceof IJxfsMagStripeControl);
            IJxfsMagStripeControl msdControl = (IJxfsMagStripeControl) resolved;
            assertEquals("msdReader", msdControl.getDeviceName());
            assertEquals(
                IJxfsMSDConst.JXFS_MSD_TYPE_SWIPE | IJxfsMSDConst.JXFS_MSD_TYPE_DIP,
                msdControl.getDeviceType()
            );

            CountDownLatch openLatch = new CountDownLatch(1);
            msdControl.addOperationCompleteListener(e -> {
                if (e.getOperationID() == IJxfsConst.JXFS_O_OPEN) {
                    openLatch.countDown();
                }
            });
            msdControl.open();
            assertTrue(openLatch.await(2, TimeUnit.SECONDS));
            assertTrue(msdControl.getSupportedReadTracks().allTracks());
            assertEquals("SampleVendor Virtual MSD msdReader", msdControl.getPhysicalDeviceName());
        } finally {
            dm.shutdown();
        }
    }
}
