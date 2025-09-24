package com.jxfs.control.pin;
/*
* Data class that class contains the type, primary or secondary, of certificate exported from the encryptor.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINCertificateType extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINCertificateType();
    }
}