package com.jxfs.control.pin;
/*
* Data class that contains computed PIN block.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINBlock extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINBlock();
    }
}