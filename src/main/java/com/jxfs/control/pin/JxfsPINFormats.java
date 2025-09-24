package com.jxfs.control.pin;
/*
* PIN formats selector class.
* Indicates for each PIN format if it is selected or not.
* Properties are read only.
*/

import com.jxfs.general.JxfsType;

class JxfsPINFormats extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINFormats();
    }
}