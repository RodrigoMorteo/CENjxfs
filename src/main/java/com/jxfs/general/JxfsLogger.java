package com.jxfs.general;

import com.jxfs.events.IJxfsErrorLogListener;
import com.jxfs.events.IJxfsLogListener;
import java.util.Date;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JxfsLogger {
    private static final JxfsLogger INSTANCE = new JxfsLogger();
    private final ConcurrentHashMap<String, String> modules = new ConcurrentHashMap();
    private static final Logger defaultLogger = LoggerFactory.getLogger("CEN/Jxfs");

    private final ConcurrentHashMap<Integer, IJxfsLogListener> logListeners = new ConcurrentHashMap<>();
    private int nextLogListenerId = 1;
    private final ConcurrentHashMap<Integer, IJxfsErrorLogListener> errorLogListeners = new ConcurrentHashMap<>();
    private int nextErrorLogListenerId = 1;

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
        String threadName = Thread.currentThread().getName();
        Date timestamp = new Date();
        if (logger.isErrorEnabled()) {
            String finalMessage = String.format("ERROR [issuer=%s, origin=%s, errorCode=%d, extendedErrorCode=%d]: %s. Hint: %s. More info: %s", issuer.getClass().getSimpleName(), origin, errorCode, extendedErrorCode, message, hintText, help_url);
            logger.error(finalMessage);
            for (IJxfsErrorLogListener listener : errorLogListeners.values()) {
                listener.errorLogOccurred(issuer.getClass().getSimpleName(), origin, errorCode, extendedErrorCode, message, hintText, help_url, threadName, timestamp);
            }
            return true;
        } else {
            return false;
        }
    }

    public boolean writeLog(Object issuer, String origin, int level, String message) {
        Logger logger = this.getLogger(origin);
        String threadName = Thread.currentThread().getName();
        Date timestamp = new Date();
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

        for (IJxfsLogListener listener : logListeners.values()) {
            listener.logOccurred(issuer.getClass().getSimpleName(), origin, level, message, threadName, timestamp);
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

    public synchronized JxfsId addErrorLogListener(IJxfsErrorLogListener listener) {
        int id = nextErrorLogListenerId++;
        errorLogListeners.put(id, listener);
        return new JxfsId(id, listener.getDescription());
    }

    public synchronized JxfsId addLogListener(IJxfsLogListener listener) {
        int id = nextLogListenerId++;
        logListeners.put(id, listener);
        return new JxfsId(id, listener.getDescription());
    }

    public synchronized boolean removeErrorLogListener(int listenerId) {
        return errorLogListeners.remove(listenerId) != null;
    }

    public synchronized boolean removeLogListener(int listenerId) {
        return logListeners.remove(listenerId) != null;
    }

    public Vector<IJxfsErrorLogListener> getErrorLogListeners() {
        return new Vector<>(errorLogListeners.values());
    }

    public Vector<IJxfsLogListener> getLogListeners() {
        return new Vector<>(logListeners.values());
    }

    public IJxfsErrorLogListener getErrorLogListener(int listenerId) {
        return errorLogListeners.get(listenerId);
    }

    public IJxfsLogListener getLogListener(int listenerId) {
        return logListeners.get(listenerId);
    }

    public void shutdown() {
        this.modules.clear();
        this.logListeners.clear();
        this.errorLogListeners.clear();
    }
}
