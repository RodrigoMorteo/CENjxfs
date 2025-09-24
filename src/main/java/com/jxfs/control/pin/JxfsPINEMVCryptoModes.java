package com.jxfs.control.pin;
/*
* Encryption modes selector class. 
Indicates for each encryption mode if it is selected or not.
Properties are read only.it is only for EMV RSA keys
*/

import com.jxfs.general.JxfsType;

public class JxfsPINEMVCryptoModes extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINEMVCryptoModes();
    }
}