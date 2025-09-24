package com.jxfs.control.pin;
/* 
* Data class that defines the conditions for PIN keypad input operations.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINReadMode extends JxfsType {

    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINReadMode();
    }
}