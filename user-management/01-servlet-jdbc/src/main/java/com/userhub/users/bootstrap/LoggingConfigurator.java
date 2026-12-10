package com.userhub.users.bootstrap;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.core.joran.spi.JoranException;
import ch.qos.logback.core.status.Status;
import ch.qos.logback.core.status.StatusUtil;
import ch.qos.logback.core.util.StatusPrinter2;
import com.userhub.users.config.Profile;
import org.slf4j.ILoggerFactory;
import org.slf4j.LoggerFactory;

import java.net.URL;

public final class LoggingConfigurator {

    private static final String CONFIG_LOCATION = "logging/logback-%s.xml";

    private LoggingConfigurator() {
    }

    public static void configure(Profile profile, String appName, String logLevel, String logDir) {
        LoggerContext context = loggerContext();
        String resource = CONFIG_LOCATION.formatted(profile.id());
        URL url = LoggingConfigurator.class.getClassLoader().getResource(resource);
        if (url == null) {
            throw new IllegalStateException("Missing logging config on classpath: " + resource);
        }

        context.reset();
        context.putProperty("APP_NAME", appName);
        context.putProperty("LOG_LEVEL", logLevel);
        context.putProperty("LOG_DIR", logDir);

        JoranConfigurator configurator = new JoranConfigurator();
        configurator.setContext(context);
        try {
            configurator.doConfigure(url);
        } catch (JoranException e) {
            throw new IllegalStateException("Invalid logging config " + resource, e);
        }
        if (!context.isStarted()) {
            context.start();
        }

        new StatusPrinter2().printInCaseOfErrorsOrWarnings(context);
        if (new StatusUtil(context).getHighestLevel(0) >= Status.ERROR) {
            throw new IllegalStateException("Logging config " + resource + " has errors (see output above)");
        }
    }

    public static void shutdown() {
        loggerContext().stop();
    }

    private static LoggerContext loggerContext() {
        ILoggerFactory factory = LoggerFactory.getILoggerFactory();
        if (factory instanceof LoggerContext context) {
            return context;
        }
        throw new IllegalStateException("SLF4J is not bound to Logback but to " + factory.getClass().getName());
    }
}
