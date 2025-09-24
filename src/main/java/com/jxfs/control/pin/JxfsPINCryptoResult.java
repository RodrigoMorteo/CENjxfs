package com.jxfs.control.pin;
/*
* Data class that contains result data from cryptographic operations.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINCryptoResult extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINCryptoResult();
    }
}