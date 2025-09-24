package com.jxfs.control.pin;
/*
* Data class that class contains data required as output for exportCertificate() operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINExportCertificate extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINExportCertificate();
    }
}