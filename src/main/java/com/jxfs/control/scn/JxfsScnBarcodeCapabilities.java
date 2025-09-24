package com.jxfs.control.scn;
/*
* Defines the specific bar code data acquiring capabilities of the scanner device 
*/

import com.jxfs.general.JxfsType;

public class JxfsScnBarcodeCapabilities extends JxfsType {
//6.1.2.3

    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsScnBarcodeCapabilities();
    }
}