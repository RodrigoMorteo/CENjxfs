package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
* Data class for PIN verification using DES algorithm.
*/
public class JxfsPINValidationDataForDES extends JxfsPINValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINValidationDataForDES();
    }
}