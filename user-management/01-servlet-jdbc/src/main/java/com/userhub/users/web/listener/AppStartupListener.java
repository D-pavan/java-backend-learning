package com.userhub.users.web.listener;

import com.userhub.users.bootstrap.AppBootstrap;
import com.userhub.users.web.registration.WebAppRegistrar;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppStartupListener implements ServletContextListener {

    private AppBootstrap bootstrap;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            bootstrap = new AppBootstrap().start();
        } catch (ExceptionInInitializerError e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new IllegalStateException("Startup failed: " + cause.getMessage(), cause);
        }

        try {
            WebAppRegistrar.register(event.getServletContext(), bootstrap.context());
        } catch (RuntimeException e) {
            bootstrap.stop();
            throw e;
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (bootstrap != null) {
            bootstrap.stop();
        }
    }
}
