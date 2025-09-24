package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
* Data class for PIN verification using VISA specification.
*/
public class JxfsPINValidationDataForVISA extends JxfsPINValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINValidationDataForVISA();
    }
}
