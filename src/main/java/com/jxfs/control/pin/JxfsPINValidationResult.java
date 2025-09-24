package com.jxfs.control.pin;
/*
* Data class that contains the result of a PIN validation operation.
*/

import com.jxfs.general.JxfsType;

class JxfsPINValidationResult extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINValidationResult();
    }
}