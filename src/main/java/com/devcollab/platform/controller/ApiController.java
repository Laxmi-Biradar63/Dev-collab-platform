package com.devcollab.platform.controller;

import com.devcollab.platform.dto.CodeExecutionRequest;
import com.devcollab.platform.dto.CodeExecutionResponse;
import com.devcollab.platform.dto.LoginRequest;
import com.devcollab.platform.dto.MatchResult;
import com.devcollab.platform.dto.ProjectRequest;
import com.devcollab.platform.entity.Message;
import com.devcollab.platform.entity.Project;
import com.devcollab.platform.entity.Application;
import com.devcollab.platform.entity.ProjectMessage;
import com.devcollab.platform.entity.User;
import com.devcollab.platform.repository.MessageRepository;
import com.devcollab.platform.repository.ApplicationRepository;
import com.devcollab.platform.repository.ProjectMessageRepository;
import com.devcollab.platform.repository.ProjectRepository;
import com.devcollab.platform.repository.UserRepository;
import com.devcollab.platform.service.MatchingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private MatchingService matchingService;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ProjectMessageRepository projectMessageRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    // --- User Endpoints ---

    @PostMapping("/login")
    public ResponseEntity<User> login(@RequestBody LoginRequest loginRequest) {
        Optional<User> userOptional = userRepository.findByEmail(loginRequest.getEmail());
        if (userOptional.isPresent() && userOptional.get().getPassword().equals(loginRequest.getPassword())) {
            return ResponseEntity.ok(userOptional.get());
        }
        return ResponseEntity.status(401).build();
    }

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @PostMapping("/users")
    public User createUser(@RequestBody User user) {
        return userRepository.save(user);
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        Optional<User> user = userRepository.findById(id);
        return user.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // --- Project Endpoints ---

    @GetMapping("/projects")
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    @PostMapping("/projects")
    public ResponseEntity<Project> createProject(@RequestBody ProjectRequest request) {
        Optional<User> creator = userRepository.findById(request.getCreatorId());
        if (creator.isEmpty()) return ResponseEntity.badRequest().build();

        Project project = new Project();
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setRequiredSkills(request.getRequiredSkills());
        project.setCreator(creator.get());
        project.setGithubLink(request.getGithubLink());
        project.setLinkedinLink(request.getLinkedinLink());
        
        return ResponseEntity.ok(projectRepository.save(project));
    }

    @PutMapping("/projects/{id}")
    public ResponseEntity<Project> updateProject(@PathVariable Long id, @RequestBody ProjectRequest request) {
        Optional<Project> projectOptional = projectRepository.findById(id);
        if (projectOptional.isEmpty()) return ResponseEntity.notFound().build();

        Project project = projectOptional.get();
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setRequiredSkills(request.getRequiredSkills());
        project.setGithubLink(request.getGithubLink());
        project.setLinkedinLink(request.getLinkedinLink());
        
        return ResponseEntity.ok(projectRepository.save(project));
    }

    @GetMapping("/projects/{id}")
    public ResponseEntity<Project> getProjectById(@PathVariable Long id) {
        Optional<Project> project = projectRepository.findById(id);
        return project.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/users/{userId}/projects")
    public List<Project> getProjectsByUserId(@PathVariable Long userId) {
        return projectRepository.findAll().stream()
                .filter(p -> p.getCreator() != null && p.getCreator().getId().equals(userId))
                .toList();
    }

    // --- Application Endpoints ---

    @PostMapping("/projects/{id}/apply")
    public ResponseEntity<Application> applyToProject(@PathVariable Long id, @RequestBody Application application) {
        Optional<Project> project = projectRepository.findById(id);
        if (project.isEmpty() || application.getUserId() == null) return ResponseEntity.badRequest().build();

        // Look up applicant name so the owner can see who applied
        Optional<User> applicant = userRepository.findById(application.getUserId());
        applicant.ifPresent(u -> application.setApplicantName(u.getName()));

        application.setProjectId(id);
        application.setProjectTitle(project.get().getTitle());
        application.setStatus("PENDING");
        return ResponseEntity.ok(applicationRepository.save(application));
    }

    @GetMapping("/projects/{id}/applications")
    public List<Application> getProjectApplications(@PathVariable Long id) {
        return applicationRepository.findByProjectId(id);
    }

    @PutMapping("/applications/{appId}/status")
    public ResponseEntity<Application> updateApplicationStatus(@PathVariable Long appId, @RequestBody String status) {
        Optional<Application> appOpt = applicationRepository.findById(appId);
        if (appOpt.isEmpty()) return ResponseEntity.notFound().build();
        
        Application app = appOpt.get();
        // The frontend might send "status" surrounded by quotes if using JSON.stringify directly, so let's clean it
        app.setStatus(status.replace("\"", "").trim());
        return ResponseEntity.ok(applicationRepository.save(app));
    }

    @GetMapping("/users/{id}/applications")
    public List<Application> getUserApplications(@PathVariable Long id) {
        return applicationRepository.findByUserId(id);
    }

    // --- Workspace Endpoints ---

    @GetMapping("/projects/{id}/messages")
    public List<ProjectMessage> getProjectMessages(@PathVariable Long id) {
        return projectMessageRepository.findByProjectIdOrderByTimestampAsc(id);
    }

    @PostMapping("/projects/{id}/messages")
    public ProjectMessage sendProjectMessage(@PathVariable Long id, @RequestBody ProjectMessage message) {
        message.setProjectId(id);
        return projectMessageRepository.save(message);
    }

    @PutMapping("/projects/{id}/notes")
    public ResponseEntity<Project> updateProjectNotes(@PathVariable Long id, @RequestBody String notes) {
        Optional<Project> projectOptional = projectRepository.findById(id);
        if (projectOptional.isEmpty()) return ResponseEntity.notFound().build();

        Project project = projectOptional.get();
        project.setSharedNotes(notes);
        return ResponseEntity.ok(projectRepository.save(project));
    }

    @PostMapping("/execute")
    public CodeExecutionResponse executeCode(@RequestBody CodeExecutionRequest request) {
        String lang = request.getLanguage();
        String code = request.getCode();
        
        try {
            Path tempDir = Files.createTempDirectory("devcollab_exec");
            ProcessBuilder pb = null;

            if ("java".equalsIgnoreCase(lang)) {
                // If it's a raw script without a class, wrap it
                if (!code.contains("class ")) {
                    code = "public class Main {\n  public static void main(String[] args) throws Exception {\n" + code + "\n  }\n}";
                }
                Path sourceFile = tempDir.resolve("Main.java");
                Files.writeString(sourceFile, code);
                // Use the exact java executable running this app to avoid PATH issues
                String javaHome = System.getProperty("java.home");
                String javaBin = javaHome + File.separator + "bin" + File.separator + "java";
                pb = new ProcessBuilder(javaBin, sourceFile.toAbsolutePath().toString());
            } else if ("python".equalsIgnoreCase(lang)) {
                Path sourceFile = tempDir.resolve("script.py");
                Files.writeString(sourceFile, code);
                pb = new ProcessBuilder("python", sourceFile.toAbsolutePath().toString());
            } else if ("javascript".equalsIgnoreCase(lang)) {
                Path sourceFile = tempDir.resolve("script.js");
                Files.writeString(sourceFile, code);
                pb = new ProcessBuilder("node", sourceFile.toAbsolutePath().toString());
            } else {
                return new CodeExecutionResponse(null, "Unsupported language: " + lang, false);
            }

            pb.directory(tempDir.toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // Read output
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            boolean success = process.waitFor() == 0;
            return new CodeExecutionResponse(output.toString(), null, success);

        } catch (Exception e) {
            return new CodeExecutionResponse(null, "Execution Exception: " + e.getMessage(), false);
        }
    }

    // --- Matching Endpoints ---

    @GetMapping("/projects/{id}/matches")
    public ResponseEntity<List<MatchResult>> getMatchesForProject(@PathVariable Long id) {
        Optional<Project> projectOptional = projectRepository.findById(id);
        if (projectOptional.isPresent()) {
            List<MatchResult> matches = matchingService.findMatchesForProject(projectOptional.get());
            return ResponseEntity.ok(matches);
        }
        return ResponseEntity.notFound().build();
    }

    // --- Messaging Endpoints ---

    @PostMapping("/messages")
    public Message sendMessage(@RequestBody Message message) {
        return messageRepository.save(message);
    }

    @GetMapping("/users/{id}/messages")
    public List<Message> getMessagesForUser(@PathVariable Long id) {
        // Fetch all messages where user is sender or receiver
        return messageRepository.findBySenderIdOrReceiverIdOrderByTimestampAsc(id, id);
    }
}
