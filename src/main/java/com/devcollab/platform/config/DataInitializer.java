package com.devcollab.platform.config;

import com.devcollab.platform.entity.Project;
import com.devcollab.platform.entity.User;
import com.devcollab.platform.repository.ProjectRepository;
import com.devcollab.platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() == 0) {
            // Seed Developers (name, email, password, title, bio, skills)
            User alice = new User("Alice Frontend", "alice@example.com", "password", "Senior UI Developer", "Passionate about creating beautiful, accessible, and fast web experiences.", Arrays.asList("JavaScript", "React", "CSS", "HTML", "TypeScript"));
            User bob = new User("Bob Backend", "bob@example.com", "password", "Java Specialist", "Building robust microservices and scalable architectures.", Arrays.asList("Java", "Spring Boot", "SQL", "Microservices"));
            User charlie = new User("Charlie Fullstack", "charlie@example.com", "password", "Full Stack Engineer", "I love connecting the dots between databases and the DOM.", Arrays.asList("Java", "React", "Node.js", "MongoDB", "Spring Boot"));
            User diana = new User("Diana Data", "diana@example.com", "password", "Data Scientist", "Turning raw data into actionable insights.", Arrays.asList("Python", "Machine Learning", "SQL", "Pandas"));
            
            userRepository.saveAll(Arrays.asList(alice, bob, charlie, diana));

            // Seed Projects
            Project ecommerce = new Project("NextGen E-commerce UI", "We are rebuilding our storefront to be ultra-fast and responsive.", Arrays.asList("React", "TypeScript", "CSS"), bob, "https://github.com/bob/ecommerce", "https://linkedin.com/in/bob");
            Project apiGateway = new Project("High-throughput API Gateway", "Need a robust Java backend for routing and rate-limiting.", Arrays.asList("Java", "Spring Boot", "Microservices"), alice, "https://github.com/alice/gateway", null);
            Project analyticsDashboard = new Project("Real-time Analytics Dashboard", "A full-stack project requiring a solid backend and a dynamic frontend.", Arrays.asList("Java", "React", "SQL"), diana, null, "https://linkedin.com/in/diana");

            projectRepository.saveAll(Arrays.asList(ecommerce, apiGateway, analyticsDashboard));
            
            System.out.println("✅ Database seeded with built-in developers and projects!");
        }
    }
}
