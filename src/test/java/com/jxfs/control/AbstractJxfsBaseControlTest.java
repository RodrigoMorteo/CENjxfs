
package com.jxfs.control;

import com.jxfs.events.IJxfsOperationCompleteListener;
import com.jxfs.events.JxfsOperationCompleteEvent;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class AbstractJxfsBaseControlTest {

    @Test
    void eventDispatching() throws Exception {
        AbstractJxfsBaseControl control = new AbstractJxfsBaseControl() {};
        AtomicBoolean eventFired = new AtomicBoolean(false);

        IJxfsOperationCompleteListener listener = e -> eventFired.set(true);

        control.addOperationCompleteListener(listener);

        JxfsOperationCompleteEvent event = new JxfsOperationCompleteEvent(control, 1, 1, 1);
        control.fireOperationCompleteEvent(event);

        // Give the dispatcher thread some time to process the event
        Thread.sleep(100);

        assertTrue(eventFired.get());

        control.shutdown();
    }
}
