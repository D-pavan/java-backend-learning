package com.userhub.users.web.controller.health;

import com.userhub.users.service.health.HealthService;
import com.userhub.users.web.controller.base.BaseController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class HealthController extends BaseController {

    private final transient HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        writeJson(resp, HttpServletResponse.SC_OK, healthService.check());
    }
}
