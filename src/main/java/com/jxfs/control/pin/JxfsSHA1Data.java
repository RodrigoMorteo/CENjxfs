package com.jxfs.control.pin;
/*
* Data class that contains information to compute a SHA 1 digest or the result of the computation. 
*/

import com.jxfs.general.JxfsType;

public class JxfsSHA1Data extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsSHA1Data();
    }
}