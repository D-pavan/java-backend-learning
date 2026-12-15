package com.userhub.users;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/** Deployed as a WAR: Tomcat starts Spring through SpringBootServletInitializer. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class UserHubApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(UserHubApplication.class);
    }
}
