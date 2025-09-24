package com.jxfs.control.pin;
/*
* This class provides properties and methods to query which RSA algorithm are supported by the secure PIN device service.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRSAAlgorithm extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINRSAAlgorithm();
    }
}