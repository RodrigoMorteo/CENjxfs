package com.jxfs.control.pin;
/*
* Data class that contains information about the type of verification to compute for the RSA key to import.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINEMVRSAIntegrityAlgorithm extends JxfsType{
    @Override
    public JxfsType copy() {
        return new JxfsPINEMVRSAIntegrityAlgorithm();
    }
}