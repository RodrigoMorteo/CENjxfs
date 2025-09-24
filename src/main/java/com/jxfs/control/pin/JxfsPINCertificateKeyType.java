package com.jxfs.control.pin;
/*
* Data class that class contains data required as input for exportCertificate() operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINCertificateKeyType extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINCertificateKeyType();
    }
}