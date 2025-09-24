package com.jxfs.control.pin;
/* 
* Data class containing input data for importKey() method
*/

import com.jxfs.general.JxfsType;

public class JxfsPINKeyToImport extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINKeyToImport();
    }
}