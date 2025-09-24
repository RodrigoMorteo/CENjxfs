package com.jxfs.control.pin;
/*
* Data class that contains result data from an import key operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINKeyVerificationData extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINKeyVerificationData();
    }
}