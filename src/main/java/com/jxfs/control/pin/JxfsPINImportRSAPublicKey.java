package com.jxfs.control.pin;
/*
* Data class that contains class contains data required as input for importRSAPublicKey() operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINImportRSAPublicKey extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINImportRSAPublicKey();
    }
}