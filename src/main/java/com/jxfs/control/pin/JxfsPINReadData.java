package com.jxfs.control.pin;
/*
* Data class that contains the information provided to the application when an input operation completes 
*/

import com.jxfs.general.JxfsType;

class JxfsPINReadData extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINReadData();
    }
}