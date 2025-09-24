package com.jxfs.control.pin;
/* 
* This class contains information about the imported RSA Public key.
*/

import com.jxfs.general.JxfsType;

class JxfsPINRSAKeyVerificationData extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINRSAKeyVerificationData();
    }
}