package com.jxfs.control.pin;
/*
* Data class that contains result data from initialization of security module.
*/

import com.jxfs.general.JxfsType;

class JxfsPINInitialization extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINInitialization();
    }
}