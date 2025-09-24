package com.jxfs.control.pin;
/*
* Encyption modes selector class. 
* Indicates for each encryption mode if it is selected or not.
* Properties are read only.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINCryptoModes extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINCryptoModes();
    }
}