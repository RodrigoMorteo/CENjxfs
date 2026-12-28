package com.jxfs.service;

/**
 * Abstract root alias for J/XFS Device Services.
 *
 * <p>Extends {@link AbstractJxfsBaseService} so existing subclasses (such as
 * {@link AJxfsAlarmService}) inherit the full CEN CWA 16008-1 base service implementation
 * without duplicating lifecycle or registration logic.</p>
 *
 * @see AbstractJxfsBaseService
 */
public abstract class JxfsBaseService extends AbstractJxfsBaseService {

    /**
     * Constructs a new base Device Service.
     */
    public JxfsBaseService() {
        super();
    }
}