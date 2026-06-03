package com.devcollab.platform.controller;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.devcollab.platform.entity.Application;
import com.devcollab.platform.service.ApplicationService;

@RestController
@RequestMapping("/applications")
@CrossOrigin
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping("/user/{userId}")
    public List<Application> getUserApps(@PathVariable Long userId) {
        return service.getByUser(userId);
    }
}