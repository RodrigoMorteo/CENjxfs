package com.jxfs.control.pin;
/*
* Data class that contains the result of a PINchip validation operation.
 */

import com.jxfs.general.JxfsType;

class JxfsPINChipValidationResult extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINChipValidationResult();
    }
}