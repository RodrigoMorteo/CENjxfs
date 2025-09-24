package com.jxfs.control.pin;
/*
* PIN function descriptor keys selector class. 
* Indicates for each function descriptor key if it is selected or not.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINFDKeysSelection extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINFDKeysSelection();
    }
}