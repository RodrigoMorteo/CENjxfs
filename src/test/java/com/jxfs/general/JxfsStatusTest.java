package com.jxfs.general;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JxfsStatusTest {

    @Test
    void constructor_createsInstanceWithAllFalse() {
        JxfsStatus status = new JxfsStatus();
        assertFalse(status.isOpen());
        assertFalse(status.isClaimPending());
        assertFalse(status.isClaimed());
        assertFalse(status.isBusy());
        assertFalse(status.isHardwareError());
        assertFalse(status.isUserActionError());
        assertFalse(status.isPowerSave());
        assertFalse(status.isManipulated());
    }

    @Test
    void setProperty_setsOpen() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("open", true);
        assertTrue(status.isOpen());
    }

    @Test
    void setProperty_setsClaimPending() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("claimPending", true);
        assertTrue(status.isClaimPending());
    }

    @Test
    void setProperty_setsClaimed() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("claimed", true);
        assertTrue(status.isClaimed());
    }

    @Test
    void setProperty_setsBusy() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("busy", true);
        assertTrue(status.isBusy());
    }

    @Test
    void setProperty_setsHardwareError() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("hardwareError", true);
        assertTrue(status.isHardwareError());
    }

    @Test
    void setProperty_setsUserActionError() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("userActionError", true);
        assertTrue(status.isUserActionError());
    }

    @Test
    void setProperty_setsPowerSave() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("powerSave", true);
        assertTrue(status.isPowerSave());
    }

    @Test
    void setProperty_setsManipulated() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("manipulated", true);
        assertTrue(status.isManipulated());
    }

    @Test
    void setProperty_throwsExceptionForUnknownProperty() {
        JxfsStatus status = new JxfsStatus();
        assertThrows(IllegalArgumentException.class, () -> status.setProperty("unknown", true));
    }

    @Test
    void isWorking_returnsTrueWhenNotHardwareErrorAndOpen() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("open", true);
        assertTrue(status.isWorking());
    }

    @Test
    void isWorking_returnsFalseWhenHardwareError() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("hardwareError", true);
        assertFalse(status.isWorking());
    }

    @Test
    void isWorking_returnsFalseWhenNotOpen() {
        JxfsStatus status = new JxfsStatus();
        assertFalse(status.isWorking());
    }

    @Test
    void copy_createsDeepCopy() {
        JxfsStatus original = new JxfsStatus();
        original.setProperty("open", true);
        original.setProperty("claimed", true);
        original.setProperty("hardwareError", true);

        JxfsType copied = original.copy();
        assertTrue(copied instanceof JxfsStatus);
        JxfsStatus copy = (JxfsStatus) copied;

        assertTrue(copy.isOpen());
        assertTrue(copy.isClaimed());
        assertTrue(copy.isHardwareError());

        // Modify copy, original should not change
        copy.setProperty("open", false);
        assertTrue(original.isOpen());
    }

    @Test
    void equals_returnsTrueForIdenticalObjects() {
        JxfsStatus status1 = new JxfsStatus();
        status1.setProperty("open", true);
        status1.setProperty("claimed", true);

        JxfsStatus status2 = new JxfsStatus();
        status2.setProperty("open", true);
        status2.setProperty("claimed", true);

        assertTrue(status1.equals(status2));
    }

    @Test
    void equals_returnsFalseForDifferentObjects() {
        JxfsStatus status1 = new JxfsStatus();
        status1.setProperty("open", true);

        JxfsStatus status2 = new JxfsStatus();
        status2.setProperty("open", false);

        assertFalse(status1.equals(status2));
    }

    @Test
    void equals_returnsFalseForNull() {
        JxfsStatus status = new JxfsStatus();
        assertFalse(status.equals(null));
    }

    @Test
    void equals_returnsFalseForDifferentClass() {
        JxfsStatus status = new JxfsStatus();
        assertFalse(status.equals(new Object()));
    }

    @Test
    void equals_returnsTrueForSameInstance() {
        JxfsStatus status = new JxfsStatus();
        assertTrue(status.equals(status));
    }

    @Test
    void hashCode_isConsistent() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("open", true);
        int hash1 = status.hashCode();
        int hash2 = status.hashCode();
        assertEquals(hash1, hash2);
    }

    @Test
    void toString_containsStatusInfo() {
        JxfsStatus status = new JxfsStatus();
        status.setProperty("open", true);
        String str = status.toString();
        assertNotNull(str);
        assertTrue(str.contains("open=true"));
    }
}
