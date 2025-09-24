package com.jxfs.control.pin;
/*
* This class contains information about the imported RSA DES enciphered public key.
*/

import com.jxfs.general.JxfsType;

class JxfsPINRSADESKeyVerificationData extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINRSADESKeyVerificationData();
    }
}
