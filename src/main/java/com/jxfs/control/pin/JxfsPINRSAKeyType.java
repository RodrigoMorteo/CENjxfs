package com.jxfs.control.pin;
/* 
* This class specifies the private signature to use.
*/

import com.jxfs.general.JxfsType;

class JxfsPINRSAKeyType extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINRSAKeyType();
    }
}