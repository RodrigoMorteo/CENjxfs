package com.jxfs.control.pin;
/*
* Data class that contains computed PIN offset.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINOffset extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINOffset();
    }
}