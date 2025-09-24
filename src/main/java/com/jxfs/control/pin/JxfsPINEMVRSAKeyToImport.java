package com.jxfs.control.pin;
/*
* Data class containing input data for importEMVRSAPublicKey() method, specially for RSA keys
*/

import com.jxfs.general.JxfsType;

public class JxfsPINEMVRSAKeyToImport extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINEMVRSAKeyToImport();
    }
}