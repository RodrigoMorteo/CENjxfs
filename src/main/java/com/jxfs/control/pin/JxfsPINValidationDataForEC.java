package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
* Data class for PIN verification using EUROCHEQUE specification.
*/
public class JxfsPINValidationDataForEC extends JxfsPINValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINValidationDataForEC();
    }
}