package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
*  Data class for creating a PIN offset.
*/
public class JxfsPINOffsetData extends JxfsPINValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINOffsetData();
    }
}