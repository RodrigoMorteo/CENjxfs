package com.jxfs.control.pin;
/*
* This class specifies the key length that was loaded.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRSADESLength extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINRSADESLength();
    }
}