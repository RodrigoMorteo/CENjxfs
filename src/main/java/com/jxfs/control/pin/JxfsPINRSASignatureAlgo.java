package com.jxfs.control.pin;
/*
* This class provides properties and methods to query which type of RSA Signature algorithms is to be processed.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRSASignatureAlgo extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINRSASignatureAlgo();
    }
}