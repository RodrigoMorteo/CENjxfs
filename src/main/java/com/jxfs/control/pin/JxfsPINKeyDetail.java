package com.jxfs.control.pin;
/*
* Data class containing information about a key from the device’s key table.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINKeyDetail extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINKeyDetail();
    }
}