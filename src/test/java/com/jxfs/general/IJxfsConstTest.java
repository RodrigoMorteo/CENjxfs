package com.jxfs.general;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IJxfsConstTest {

    @Test
    void generalConstantsAreAccessible() {
        assertEquals(1000, IJxfsConst.JXFSERR);
        assertEquals(2000, IJxfsConst.JXFSERREXT);
        assertEquals(900, IJxfsConst.JXFS_O_OPEN);
        assertEquals(901, IJxfsConst.JXFS_O_CLOSE);
    }

    @Test
    void firmwareConstantsAreAccessible() {
        assertEquals(902, IJxfsConst.JXFS_O_UPDATEFIRMWARE);
        assertEquals(903, IJxfsConst.OK_NEWER);
        assertEquals(904, IJxfsConst.OK_OLDER);
        assertEquals(905, IJxfsConst.OK_OTHER);
        assertEquals(906, IJxfsConst.NO_SOURCE);
        assertEquals(907, IJxfsConst.NO_MATCH);
        assertEquals(908, IJxfsConst.NO_SUPPORT);
    }

    @Test
    void levelConstantsAreAccessible() {
        assertEquals(909, IJxfsConst.JXFS_LEVEL_ACTIVE);
        assertEquals(910, IJxfsConst.JXFS_LEVEL_CONFIGURED);
        assertEquals(911, IJxfsConst.JXFS_LEVEL_WORKSTATION);
        assertEquals(912, IJxfsConst.JXFS_LEVEL_ALL);
    }

    @Test
    void offsetConstantsAreAccessible() {
        assertEquals(3000, IJxfsConst.JXFSDEVICE_OFFSET);
        assertEquals(3000, IJxfsConst.JXFS_PTR_OFFSET);
        assertEquals(4000, IJxfsConst.JXFS_MSD_OFFSET);
        assertEquals(5000, IJxfsConst.JXFS_PIN_OFFSET);
        assertEquals(5500, IJxfsConst.JXFS_ISO_OFFSET);
        assertEquals(6000, IJxfsConst.JXFS_CDR_OFFSET);
        assertEquals(7000, IJxfsConst.JXFS_ALM_OFFSET);
        assertEquals(8000, IJxfsConst.JXFS_TIO_OFFSET);
        assertEquals(9000, IJxfsConst.JXFS_CHK_OFFSET);
        assertEquals(10000, IJxfsConst.JXFS_SIU_OFFSET);
        assertEquals(11000, IJxfsConst.JXFS_DEP_OFFSET);
        assertEquals(12000, IJxfsConst.JXFS_CAM_OFFSET);
        assertEquals(13000, IJxfsConst.JXFS_VDM_OFFSET);
    }

    @Test
    void directIOOffsetIsAccessible() {
        assertEquals(30000, IJxfsConst.JXFSDIRECTIO_OFFSET);
    }

    @Test
    void logOffsetIsAccessible() {
        assertEquals(100, IJxfsConst.JXFS_LOG_USEROFFSET);
    }

    @Test
    void returnCodesAreAccessible() {
        assertEquals(0, IJxfsConst.JXFS_RC_SUCCESSFUL);
        assertEquals(1, IJxfsConst.JXFS_RC_UNSUCCESSFUL);
    }

    @Test
    void exceptionCodesAreAccessible() {
        assertEquals(1001, IJxfsConst.JXFS_E_UNREGISTERED);
        assertEquals(1002, IJxfsConst.JXFS_E_CLOSED);
        assertEquals(1003, IJxfsConst.JXFS_E_OPEN);
        assertEquals(1004, IJxfsConst.JXFS_E_CLAIMED);
        assertEquals(1005, IJxfsConst.JXFS_E_NOTCLAIMED);
        assertEquals(1006, IJxfsConst.JXFS_E_NOSERVICE);
        assertEquals(1007, IJxfsConst.JXFS_E_NOTREMOTE);
        assertEquals(1008, IJxfsConst.JXFS_E_NOCONTROL);
        assertEquals(1009, IJxfsConst.JXFS_E_DISABLED);
        assertEquals(1010, IJxfsConst.JXFS_E_ILLEGAL);
        assertEquals(1011, IJxfsConst.JXFS_E_NOHARDWARE);
        assertEquals(1012, IJxfsConst.JXFS_E_OFFLINE);
        assertEquals(1013, IJxfsConst.JXFS_E_NOEXIST);
        assertEquals(1014, IJxfsConst.JXFS_E_EXISTS);
        assertEquals(1015, IJxfsConst.JXFS_E_FAILURE);
        assertEquals(1016, IJxfsConst.JXFS_E_TIMEOUT);
        assertEquals(1017, IJxfsConst.JXFS_E_BUSY);
        assertEquals(1018, IJxfsConst.JXFS_E_PARAMETER_INVALID);
        assertEquals(1019, IJxfsConst.JXFS_E_REMOTE);
        assertEquals(1020, IJxfsConst.JXFS_E_IO);
        assertEquals(1021, IJxfsConst.JXFS_E_CANCELLED);
        assertEquals(1022, IJxfsConst.JXFS_E_NOT_SUPPORTED);
        assertEquals(1023, IJxfsConst.JXFS_E_FIRMWARE);
        assertEquals(1024, IJxfsConst.JXFS_E_SYSTEM);
        assertEquals(1025, IJxfsConst.JXFS_E_HARDWAREERROR);
    }

    @Test
    void statusConstantsAreAccessible() {
        assertEquals(1, IJxfsConst.JXFS_S_RELEASED);
        assertEquals(2, IJxfsConst.JXFS_S_CLAIMED);
        assertEquals(3, IJxfsConst.JXFS_S_HARDWAREERROR);
        assertEquals(4, IJxfsConst.JXFS_S_USERACTIONERROR);
        assertEquals(5, IJxfsConst.JXFS_S_WORKING);
        assertEquals(6, IJxfsConst.JXFS_S_SHUTDOWN);
        assertEquals(7, IJxfsConst.JXFS_S_POWERSAVEON);
        assertEquals(8, IJxfsConst.JXFS_S_POWERSAVEOFF);
        assertEquals(9, IJxfsConst.JXFS_S_SERVICE_STOPPED);
        assertEquals(10, IJxfsConst.JXFS_S_SERVICE_STARTED);
        assertEquals(11, IJxfsConst.JXFS_S_REMOTEFAILURE);
        assertEquals(12, IJxfsConst.JXFS_S_BIN_STATUS);
        assertEquals(13, IJxfsConst.JXFS_S_MEDIA_STATUS);
        assertEquals(14, IJxfsConst.JXFS_S_MANIPULATION);
        assertEquals(15, IJxfsConst.JXFS_S_NO_MANIPULATION);
    }

    @Test
    void generalConstantsAreAccessible2() {
        assertEquals(-1, IJxfsConst.JXFS_FOREVER);
        assertEquals(-1, IJxfsConst.JXFS_ALL);
        assertEquals(2, IJxfsConst.JXFS_VALID_CONTROLID);
    }

    @Test
    void aliasConstantsAreAccessible() {
        assertEquals(IJxfsConst.JXFS_E_CLOSED, IJxfsConst.JXFS_E_CLOSE);
        assertEquals(IJxfsConst.JXFS_E_CLOSED, IJxfsConst.JXFS_E_NOT_OPEN);
        assertEquals(IJxfsConst.JXFS_E_NOEXIST, IJxfsConst.JXFS_E_NO_EXIST);
    }

    @Test
    void mediaStatusConstantsAreAccessible() {
        assertEquals(0, IJxfsConst.JXFS_S_MEDIA_NOT_PRESENT);
        assertEquals(1, IJxfsConst.JXFS_S_MEDIA_EJECTED);
        assertEquals(2, IJxfsConst.JXFS_S_MEDIA_JAMMED);
        assertEquals(4, IJxfsConst.JXFS_S_MEDIA_PRESENT);
        assertEquals(8, IJxfsConst.JXFS_S_MEDIA_UNKNOWN);
        assertEquals(32, IJxfsConst.JXFS_S_MEDIA_RETRACTED);
        assertEquals(16, IJxfsConst.JXFS_S_MEDIA_NOTSUPPORTED);
    }

    @Test
    void mediaTransitionConstantsAreAccessible() {
        assertEquals(0, IJxfsConst.JXFS_S_MTR_INSERT);
        assertEquals(1, IJxfsConst.JXFS_S_MTR_TAKE);
        assertEquals(2, IJxfsConst.JXFS_S_MTR_EJECT);
        assertEquals(3, IJxfsConst.JXFS_S_MTR_REINSERT);
        assertEquals(4, IJxfsConst.JXFS_S_MTR_RETRACT);
        assertEquals(5, IJxfsConst.JXFS_S_MTR_NEXT);
        assertEquals(6, IJxfsConst.JXFS_S_MTR_JAM);
        assertEquals(7, IJxfsConst.JXFS_S_MTR_UNKNOWN);
        assertEquals(-1, IJxfsConst.JXFS_S_MTR_INVALID);
    }

    @Test
    void binStatusConstantsAreAccessible() {
        assertEquals(100, IJxfsConst.JXFS_S_BIN_FULL);
        assertEquals(101, IJxfsConst.JXFS_S_BIN_HIGH);
        assertEquals(102, IJxfsConst.JXFS_S_BIN_LOW);
        assertEquals(103, IJxfsConst.JXFS_S_BIN_EMPTY);
        assertEquals(104, IJxfsConst.JXFS_S_BIN_UNKNOWN);
        assertEquals(105, IJxfsConst.JXFS_S_BIN_UNSUPPORTED);
        assertEquals(106, IJxfsConst.JXFS_S_BIN_OK);
    }
}
