package com.jxfs.control.pin;
/*
* PIN validation algorithms selector class. Indicates for each PIN validation algorithm if it is selected or not.
* Properties are read only.
*/

import com.jxfs.general.JxfsType;

class JxfsPINValidationAlgorithms extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINValidationAlgorithms();
    }
}