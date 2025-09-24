package com.jxfs.control.pin;
/*
* This class provides properties and methods to query which exponent value of the RSA key pair to be generated.
*/

import com.jxfs.general.JxfsType;

class JxfsPINRSAExponent extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINRSAExponent();
    }
}