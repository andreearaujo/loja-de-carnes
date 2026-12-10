package br.com.carnes.service;

import org.jboss.logging.Logger;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

@Provider
@Priority(Priorities.USER)
public class RequestAuditFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger(RequestAuditFilter.class);
    private static final String START_TIME_PROPERTY = RequestAuditFilter.class.getName() + ".startTime";

    @Override
    public void filter(ContainerRequestContext requestContext) {
        requestContext.setProperty(START_TIME_PROPERTY, System.nanoTime());
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Object startTime = requestContext.getProperty(START_TIME_PROPERTY);
        String message = String.format("%s %s -> %d",
                requestContext.getMethod(),
                requestContext.getUriInfo().getPath(),
                responseContext.getStatus());
        if (startTime instanceof Long) {
            long elapsedMillis = (System.nanoTime() - (Long) startTime) / 1_000_000;
            message += String.format(" (%d ms)", elapsedMillis);
        }

        if (responseContext.getStatus() >= 500) {
            LOG.error(message);
        } else if (responseContext.getStatus() >= 400) {
            LOG.warn(message);
        } else {
            LOG.info(message);
        }
    }
}
