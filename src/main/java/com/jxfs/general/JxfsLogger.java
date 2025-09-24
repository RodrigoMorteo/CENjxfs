package com.jxfs.general;

import com.jxfs.events.IJxfsErrorLogListener;
import com.jxfs.events.IJxfsLogListener;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JxfsLogger {
    private static final JxfsLogger INSTANCE = new JxfsLogger();
    private final ConcurrentHashMap<String, String> modules = new ConcurrentHashMap();
    private static final Logger defaultLogger = LoggerFactory.getLogger("CEN/Jxfs");

    private JxfsLogger() {
    }

    public static JxfsLogger getInstance() {
        return INSTANCE;
    }

    /** @deprecated */
    @Deprecated
    static JxfsLogger getReference() {
        return getInstance();
    }

    public boolean registerModule(String origin, String description) {
        if (origin != null && !origin.trim().isEmpty()) {
            return this.modules.putIfAbsent(origin, description) == null;
        } else {
            return false;
        }
    }

    public boolean deregisterModule(String origin) {
        if (origin != null) {
            return this.modules.remove(origin) != null;
        } else {
            return false;
        }
    }

    public boolean writeErrorLog(Object issuer, String origin, long errorCode, long extendedErrorCode, String message, String hintText, String help_url) {
        Logger logger = this.getLogger(origin);
        if (logger.isErrorEnabled()) {
            String finalMessage = String.format("ERROR [issuer=%s, origin=%s, errorCode=%d, extendedErrorCode=%d]: %s. Hint: %s. More info: %s", issuer.getClass().getSimpleName(), origin, errorCode, extendedErrorCode, message, hintText, help_url);
            logger.error(finalMessage);
            return true;
        } else {
            return false;
        }
    }

    public boolean writeLog(Object issuer, String origin, int level, String message) {
        Logger logger = this.getLogger(origin);
        String finalMessage = String.format("LOG [issuer=%s, origin=%s, level=%d]: %s", issuer.getClass().getSimpleName(), origin, level, message);
        if (level >= 1 && level <= 9) {
            logger.info(finalMessage);
        } else if (level >= 10 && level <= 99) {
            logger.debug(finalMessage);
        } else if (level >= 100) {
            logger.trace(finalMessage);
        } else {
            logger.warn("Unknown log level {} for message: {}", level, finalMessage);
        }

        return true;
    }

    public boolean isLogActive(String origin, int level) {
        Logger logger = this.getLogger(origin);
        if (level >= 1 && level <= 9) {
            return logger.isInfoEnabled();
        } else if (level >= 10 && level <= 99) {
            return logger.isDebugEnabled();
        } else if (level >= 100) {
            return logger.isTraceEnabled();
        } else {
            return false;
        }
    }

    private Logger getLogger(String origin) {
        return origin != null && this.modules.containsKey(origin) ? LoggerFactory.getLogger(origin) : defaultLogger;
    }

    public JxfsId addErrorLogListener(IJxfsErrorLogListener listener) {
        return null;
    }

    public JxfsId addLogListener(IJxfsLogListener listener) {
        return null;
    }

    public boolean removeErrorLogListener(int listenerId) {
        return false;
    }

    public boolean removeLogListener(int listenerId) {
        return false;
    }

    public Vector getErrorLogListeners() {
        return null;
    }

    public Vector getLogListeners() {
        return null;
    }

    public IJxfsErrorLogListener getErrorLogListener(int listenerId) {
        return null;
    }

    public IJxfsErrorLogListener getLogListener(int listenerId) {
        return null;
    }

    public void shutdown() {
        this.modules.clear();
    }
}
