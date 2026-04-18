
package com.jxfs.control;

import com.jxfs.control.pin.JxfsPINFKeySet;
import com.jxfs.events.IJxfsEventNotification;
import com.jxfs.events.IJxfsIntermediateListener;
import com.jxfs.events.IJxfsOperationCompleteListener;
import com.jxfs.events.IJxfsStatusListener;
import com.jxfs.events.JxfsEvent;
import com.jxfs.events.JxfsException;
import com.jxfs.events.JxfsIntermediateEvent;
import com.jxfs.events.JxfsOperationCompleteEvent;
import com.jxfs.events.JxfsStatusEvent;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

public abstract class AbstractJxfsBaseControl implements IJxfsEventNotification {
	Vector supportedFDKeys;  
	JxfsPINFKeySet supportedFKeys;  //TODO: CHECK implementation
	boolean inputRawSupported;
	boolean inputCookedSupported;
	boolean beepOnPressSupported; 
	boolean eventOnStartSupported;

    private final List<IJxfsOperationCompleteListener> operationCompleteListeners = new CopyOnWriteArrayList<>();
    private final List<IJxfsIntermediateListener> intermediateListeners = new CopyOnWriteArrayList<>();
    private final List<IJxfsStatusListener> statusListeners = new CopyOnWriteArrayList<>();

    private final BlockingQueue<JxfsEvent> eventQueue = new LinkedBlockingQueue<>();
    private final Thread dispatcherThread;

    public AbstractJxfsBaseControl() {
        dispatcherThread = new Thread(this::dispatchEventLoop);
        dispatcherThread.setDaemon(true);
        dispatcherThread.start();
    }

    private void dispatchEventLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                JxfsEvent event = eventQueue.take();
                if (event instanceof JxfsOperationCompleteEvent) {
                    for (IJxfsOperationCompleteListener listener : operationCompleteListeners) {
                        listener.operationCompleteOccurred((JxfsOperationCompleteEvent) event);
                    }
                } else if (event instanceof JxfsIntermediateEvent) {
                    for (IJxfsIntermediateListener listener : intermediateListeners) {
                        listener.intermediateOccurred((JxfsIntermediateEvent) event);
                    }
                } else if (event instanceof JxfsStatusEvent) {
                    for (IJxfsStatusListener listener : statusListeners) {
                        listener.statusOccurred((JxfsStatusEvent) event);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void addOperationCompleteListener(IJxfsOperationCompleteListener listener) {
        operationCompleteListeners.add(listener);
    }

    public void removeOperationCompleteListener(IJxfsOperationCompleteListener listener) {
        operationCompleteListeners.remove(listener);
    }

    public void addIntermediateListener(IJxfsIntermediateListener listener) {
        intermediateListeners.add(listener);
    }

    public void removeIntermediateListener(IJxfsIntermediateListener listener) {
        intermediateListeners.remove(listener);
    }

    public void addStatusListener(IJxfsStatusListener listener) {
        statusListeners.add(listener);
    }

    public void removeStatusListener(IJxfsStatusListener listener) {
        statusListeners.remove(listener);
    }

    @Override
    public void fireIntermediateEvent(JxfsIntermediateEvent e) throws JxfsException {
        eventQueue.add(e);
    }

    @Override
    public void fireOperationCompleteEvent(JxfsOperationCompleteEvent e) throws JxfsException {
        eventQueue.add(e);
    }

    @Override
    public void fireStatusEvent(JxfsStatusEvent e) throws JxfsException {
        eventQueue.add(e);
    }

    public void shutdown() {
        dispatcherThread.interrupt();
    }
}
