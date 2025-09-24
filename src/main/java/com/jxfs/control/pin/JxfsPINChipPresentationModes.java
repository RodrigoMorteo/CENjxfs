package com.jxfs.control.pin;
/*
* PIN chip presentation algorithms selector class.
* Indicates which presentation algorithms for chip PIN validation are supported.
*/

import com.jxfs.general.JxfsType;

class JxfsPINChipPresentationModes extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINChipPresentationModes();
    }
}