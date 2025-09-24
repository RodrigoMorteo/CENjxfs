package com.jxfs.control.pin;

import com.jxfs.general.JxfsType;
/*
* Data class for PIN chip validation mode Clear. Used as parameter in validatePINChip() method.
*/
public class JxfsPINChipValidationDataClear extends JxfsPINChipValidationData {
    @Override
    public JxfsType copy() {
        return new JxfsPINChipValidationDataClear();
    }
}