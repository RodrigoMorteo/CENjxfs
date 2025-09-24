package com.jxfs.control.pin;
/*
* Data class that contains input data for encrypt/decrypt operations.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINCryptoData extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINCryptoData();
    }
}