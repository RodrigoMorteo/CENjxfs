package com.jxfs.control.pin;
/*
* This class provides properties and methods to query which type of hash algorithms is to be processed.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRSAHashAlgorithms extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINRSAHashAlgorithms();
    }
}