package com.jxfs.general;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JxfsMediaStatusTest {

    @Test
    void defaultConstructor_isUnknown() {
        JxfsMediaStatus status = new JxfsMediaStatus();
        assertEquals(IJxfsConst.JXFS_S_MEDIA_UNKNOWN, status.getMediaState());
        assertTrue(status.isUnknown());
        assertFalse(status.isPresent());
        assertFalse(status.isNoMedia());
        assertFalse(status.isEjected());
        assertFalse(status.isJammed());
        assertFalse(status.isRetracted());
    }

    @Test
    void predicatesMatchConfiguredMediaState() {
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT).isNoMedia());
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_PRESENT).isPresent());
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_EJECTED).isEjected());
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_JAMMED).isJammed());
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_RETRACTED).isRetracted());
        assertTrue(new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_UNKNOWN).isUnknown());
    }

    @Test
    void getTransition_computesStandardStateDiagramTransitions() {
        JxfsMediaStatus notPresent = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT);
        JxfsMediaStatus present = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_PRESENT);
        JxfsMediaStatus ejected = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_EJECTED);
        JxfsMediaStatus retracted = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_RETRACTED);
        JxfsMediaStatus jammed = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_JAMMED);
        JxfsMediaStatus unknown = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_UNKNOWN);

        assertEquals(IJxfsConst.JXFS_S_MTR_INSERT, present.getTransition(notPresent));
        assertEquals(IJxfsConst.JXFS_S_MTR_EJECT, ejected.getTransition(present));
        assertEquals(IJxfsConst.JXFS_S_MTR_TAKE, notPresent.getTransition(ejected));
        assertEquals(IJxfsConst.JXFS_S_MTR_REINSERT, present.getTransition(ejected));
        assertEquals(IJxfsConst.JXFS_S_MTR_RETRACT, retracted.getTransition(present));
        assertEquals(IJxfsConst.JXFS_S_MTR_RETRACT, retracted.getTransition(ejected));
        assertEquals(IJxfsConst.JXFS_S_MTR_NEXT, notPresent.getTransition(retracted));
        assertEquals(IJxfsConst.JXFS_S_MTR_JAM, jammed.getTransition(present));
        assertEquals(IJxfsConst.JXFS_S_MTR_UNKNOWN, unknown.getTransition(present));

        assertEquals(IJxfsConst.JXFS_S_MTR_INVALID, present.getTransition(null));
        assertEquals(IJxfsConst.JXFS_S_MTR_INVALID, retracted.getTransition(notPresent));
        assertEquals(IJxfsConst.JXFS_S_MTR_INVALID, present.getTransition(new JxfsMediaStatus(999)));
    }

    @Test
    void copyEqualsHashCodeAndToString() {
        JxfsMediaStatus original = new JxfsMediaStatus(IJxfsConst.JXFS_S_MEDIA_PRESENT);
        JxfsMediaStatus copy = (JxfsMediaStatus) original.copy();

        assertNotSame(original, copy);
        assertEquals(original, copy);
        assertEquals(original.hashCode(), copy.hashCode());
        assertTrue(original.toString().startsWith("MediaStatus(4-ejPu)@"));

        copy.setMediaState(IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT);
        assertNotEquals(original, copy);
        assertTrue(original.isPresent());
    }
}
