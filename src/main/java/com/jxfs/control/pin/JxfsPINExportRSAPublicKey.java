package com.jxfs.control.pin;
/*
* Data class that contains
information data that
specifies the RSA public key
to export.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINExportRSAPublicKey extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINExportRSAPublicKey();
    }
}