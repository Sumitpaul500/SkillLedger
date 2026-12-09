package com.skilledger.mentor;

import com.skilledger.model.User;
import com.skilledger.model.UserSkill;
import com.skilledger.repository.UserSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Candidate Ranking Engine (P3)
 *
 * Transparent, heuristic-based mentor scoring. No ML model is claimed.
 * Factors and weights:
 *  - Skill match (exact):            50 points
 *  - Proficiency level bonus:        0-10 points (EXPERT=10, ADVANCED=7, INTERMEDIATE=4, BEGINNER=1)
 *  - Rating score (0-5 → 0-30 pts):  30 points max
 *  - Total reviews bonus:            0-10 points (log scale, capped at 10)
 */
@Service
public class CandidateRankingService {

    private final UserSkillRepository userSkillRepository;

    public CandidateRankingService(UserSkillRepository userSkillRepository) {
        this.userSkillRepository = userSkillRepository;
    }

    @Transactional(readOnly = true)
    public List<RankedCandidate> rankCandidatesForSkill(UUID skillId, UUID excludeUserId) {
        List<UserSkill> teachingSkills = userSkillRepository.findMentorsTeachingSkill(skillId);

        return teachingSkills.stream()
                .filter(us -> !us.getUser().getId().equals(excludeUserId))
                .map(us -> {
                    double score = computeScore(us);
                    return new RankedCandidate(us.getUser(), us, score);
                })
                .sorted(Comparator.comparingDouble(RankedCandidate::getScore).reversed())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RankedCandidate> rankAllMentors(UUID excludeUserId, String query) {
        List<UserSkill> all = userSkillRepository.findAllTeachingSkills();

        return all.stream()
                .filter(us -> !us.getUser().getId().equals(excludeUserId))
                .filter(us -> query == null || query.isBlank() ||
                              us.getSkill().getName().toLowerCase().contains(query.toLowerCase()) ||
                              us.getUser().getFullName().toLowerCase().contains(query.toLowerCase()))
                .map(us -> new RankedCandidate(us.getUser(), us, computeScore(us)))
                .sorted(Comparator.comparingDouble(RankedCandidate::getScore).reversed())
                .collect(Collectors.toList());
    }

    private double computeScore(UserSkill us) {
        double score = 50.0; // base score for matching skill

        // Proficiency bonus
        score += switch (us.getProficiencyLevel()) {
            case EXPERT -> 10.0;
            case ADVANCED -> 7.0;
            case INTERMEDIATE -> 4.0;
            case BEGINNER -> 1.0;
        };

        // Rating bonus (0-5 mapped to 0-30)
        if (us.getUser().getRatingAverage() != null) {
            double rating = us.getUser().getRatingAverage().doubleValue();
            score += (rating / 5.0) * 30.0;
        }

        // Review count bonus (log scale, capped at 10)
        int reviewCount = us.getUser().getTotalReviews() != null ? us.getUser().getTotalReviews() : 0;
        if (reviewCount > 0) {
            score += Math.min(10.0, Math.log(reviewCount + 1) * 3.0);
        }

        return score;
    }

    public static class RankedCandidate {
        private final User user;
        private final UserSkill teachingSkill;
        private final double score;

        public RankedCandidate(User user, UserSkill teachingSkill, double score) {
            this.user = user;
            this.teachingSkill = teachingSkill;
            this.score = score;
        }

        public User getUser() { return user; }
        public UserSkill getTeachingSkill() { return teachingSkill; }
        public double getScore() { return score; }
    }
}
