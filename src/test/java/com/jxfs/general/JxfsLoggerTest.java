
package com.jxfs.general;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JxfsLoggerTest {

    @Test
    void getInstance() {
        JxfsLogger logger1 = JxfsLogger.getInstance();
        JxfsLogger logger2 = JxfsLogger.getInstance();
        assertSame(logger1, logger2);
    }

    @Test
    void writeLog() {
        JxfsLogger logger = JxfsLogger.getInstance();
        logger.registerModule("test_module", "Test Module");
        // We can't easily assert that something was logged to slf4j without a more complex setup.
        // For now, we just call the method to ensure it doesn't throw an exception.
        assertDoesNotThrow(() -> logger.writeLog(this, "test_module", 1, "Test message"));
    }
}
