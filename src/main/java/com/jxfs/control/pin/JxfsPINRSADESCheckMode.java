package com.jxfs.control.pin;
/*
* This class specifies the mode that was used to create the check value.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRSADESCheckMode extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINRSADESCheckMode();
    }
}