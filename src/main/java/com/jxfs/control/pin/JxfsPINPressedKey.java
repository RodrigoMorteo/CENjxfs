package com.jxfs.control.pin;
/*
* Data class that contains information about a key pressed during an input operation.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINPressedKey extends JxfsType {
    @Override
    public JxfsType copy() {
        return new JxfsPINPressedKey();
    }
}