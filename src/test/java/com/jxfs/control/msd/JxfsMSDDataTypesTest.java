package com.jxfs.control.msd;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class JxfsMSDDataTypesTest {

    @Test
    void tracksAndTrackSelection_copyAndEquality() {
        JxfsMSDTracks all = new JxfsMSDTracks(true, true, true);
        JxfsMSDTracks none = new JxfsMSDTracks(false, false, false);

        assertTrue(all.allTracks());
        assertFalse(all.noTracks());
        assertTrue(none.noTracks());
        assertFalse(none.allTracks());
        assertEquals(all, all.copy());
        assertEquals(all.hashCode(), all.copy().hashCode());

        JxfsMSDTrackSelection selection = new JxfsMSDTrackSelection(false, false, false);
        selection.setTrack1();
        selection.setTrack2();
        assertTrue(selection.isTrack1());
        assertTrue(selection.isTrack2());
        assertFalse(selection.isTrack3());

        assertTrue(selection.copy() instanceof JxfsMSDTrackSelection);
        assertEquals(selection, selection.copy());

        selection.setAllTracks();
        assertTrue(selection.allTracks());
        selection.setNoTracks();
        assertTrue(selection.noTracks());
    }

    @Test
    void readData_defensivelyCopiesBytesAndSummarizesTracksRead() {
        byte[] t1 = "B1234567890^DOE/JANE^2912".getBytes(StandardCharsets.US_ASCII);
        byte[] t2 = "1234567890=2912101".getBytes(StandardCharsets.US_ASCII);

        JxfsMSDReadData data = new JxfsMSDReadData(
            t1,
            t2,
            null,
            IJxfsMSDConst.JXFS_MSD_TRACK_OK,
            IJxfsMSDConst.JXFS_MSD_TRACK_OK,
            IJxfsMSDConst.JXFS_MSD_TRACK_NOT_READ
        );

        // Mutating caller array must not affect internal state
        t1[0] = 'X';
        assertEquals((byte) 'B', data.getTrack1()[0]);

        // Mutating returned array must not affect internal state
        byte[] retrieved = data.getTrack2();
        retrieved[0] = '9';
        assertEquals((byte) '1', data.getTrack2()[0]);

        assertNull(data.getTrack3());
        assertEquals(new JxfsMSDTracks(true, true, false), data.getTracksRead());

        JxfsMSDReadData copy = (JxfsMSDReadData) data.copy();
        assertNotSame(data, copy);
        assertEquals(data, copy);
        assertEquals(data.hashCode(), copy.hashCode());
    }
}
