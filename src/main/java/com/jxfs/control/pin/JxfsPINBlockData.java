package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
* Data class for creating a PIN block.
*/
public class JxfsPINBlockData extends JxfsPINValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINBlockData();
    }
}