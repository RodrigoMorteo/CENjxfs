package com.jxfs.control.pin;
/*
* This class is used to export the public part of RSA keys.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINExportRSADESEncipheredPublicKey extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINExportRSADESEncipheredPublicKey();
    }
}