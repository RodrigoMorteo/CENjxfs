package com.jxfs.control.pin;
/*
* Data class that class contains data retrieved by the PIN device and which uniquely identifies the PIN device.
*/

import com.jxfs.general.JxfsType;

class JxfsPINExportId extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINExportId();
    }
}