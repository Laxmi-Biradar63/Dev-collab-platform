package com.devcollab.platform.service;

import com.devcollab.platform.dto.MatchResult;
import com.devcollab.platform.entity.Project;
import com.devcollab.platform.entity.User;
import com.devcollab.platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MatchingService {

    @Autowired
    private UserRepository userRepository;

    public List<MatchResult> findMatchesForProject(Project project) {
        List<User> allUsers = userRepository.findAll();
        List<String> requiredSkills = project.getRequiredSkills();
        
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return allUsers.stream()
                .map(u -> new MatchResult(u, 0))
                .collect(Collectors.toList());
        }

        List<MatchResult> results = new ArrayList<>();

        for (User user : allUsers) {
            // Don't match the creator to their own project
            if (user.getId().equals(project.getCreator() != null ? project.getCreator().getId() : null)) {
                continue;
            }

            List<String> userSkills = user.getSkills();
            if (userSkills == null || userSkills.isEmpty()) {
                results.add(new MatchResult(user, 0));
                continue;
            }

            int matchCount = 0;
            for (String reqSkill : requiredSkills) {
                // Case insensitive matching
                boolean hasSkill = userSkills.stream()
                    .anyMatch(us -> us.trim().equalsIgnoreCase(reqSkill.trim()));
                if (hasSkill) {
                    matchCount++;
                }
            }

            int score = (int) Math.round(((double) matchCount / requiredSkills.size()) * 100);
            
            // Only suggest users with at least 1 matching skill or if we want all
            if (score > 0) {
                results.add(new MatchResult(user, score));
            }
        }

        // Sort by highest match score descending
        results.sort((m1, m2) -> Integer.compare(m2.getMatchScore(), m1.getMatchScore()));
        
        return results;
    }
}
