package com.jxfs.control.pin;
/*
* Data class that class contains data required as input for generateRSAKeyPair() operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINGenerateRSAKeyPair extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINGenerateRSAKeyPair();
    }
}
