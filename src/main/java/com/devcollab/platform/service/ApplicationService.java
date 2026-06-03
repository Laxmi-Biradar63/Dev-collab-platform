package com.devcollab.platform.service;

import org.springframework.stereotype.Service;
import java.util.List;
import com.devcollab.platform.entity.Application;
import com.devcollab.platform.repository.ApplicationRepository;

@Service
public class ApplicationService {

    private final ApplicationRepository repo;

    public ApplicationService(ApplicationRepository repo) {
        this.repo = repo;
    }

    public Application apply(Application app) {
        app.setStatus("PENDING");
        return repo.save(app);
    }

    public List<Application> getByProject(Long projectId) {
        return repo.findByProjectId(projectId);
    }

    public List<Application> getByUser(Long userId) {
        return repo.findByUserId(userId);
    }
}