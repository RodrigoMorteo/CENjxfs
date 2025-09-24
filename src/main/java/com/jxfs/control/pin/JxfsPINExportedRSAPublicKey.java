package com.jxfs.control.pin;
/*
* data returned on JxfsOperationCompleteEvent of the exportRSAPublicKey() operation
*/

import com.jxfs.general.JxfsType;

class JxfsPINExportedRSAPublicKey extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINExportedRSAPublicKey();
    }
}