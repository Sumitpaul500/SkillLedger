package com.skilledger.mentor;

import com.skilledger.common.ApiResponse;
import com.skilledger.exception.ResourceNotFoundException;
import com.skilledger.model.User;
import com.skilledger.model.UserSkill;
import com.skilledger.repository.UserRepository;
import com.skilledger.repository.UserSkillRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/mentors")
public class MentorController {

    private final CandidateRankingService rankingService;
    private final UserRepository userRepository;
    private final UserSkillRepository userSkillRepository;

    public MentorController(CandidateRankingService rankingService,
                            UserRepository userRepository,
                            UserSkillRepository userSkillRepository) {
        this.rankingService = rankingService;
        this.userRepository = userRepository;
        this.userSkillRepository = userSkillRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MentorCardDto>>> discoverMentors(
            @RequestParam(required = false) UUID skillId,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String query,
            Authentication auth) {

        UUID currentUserId = auth != null
                ? userRepository.findByEmail(((UserDetails) auth.getPrincipal()).getUsername())
                              .map(User::getId).orElse(null)
                : null;

        List<CandidateRankingService.RankedCandidate> candidates;
        if (skillId != null) {
            candidates = rankingService.rankCandidatesForSkill(skillId, null);
        } else {
            candidates = rankingService.rankAllMentors(null, query);
        }

        if (categoryId != null) {
            candidates = candidates.stream()
                    .filter(c -> c.getTeachingSkill().getSkill().getCategory() != null &&
                                 c.getTeachingSkill().getSkill().getCategory().getId().equals(categoryId))
                    .collect(Collectors.toList());
        }

        // Deduplicate mentors (may appear multiple times for multiple taught skills)
        Map<UUID, MentorCardDto> seen = new LinkedHashMap<>();
        for (CandidateRankingService.RankedCandidate c : candidates) {
            UUID uid = c.getUser().getId();
            if (!seen.containsKey(uid)) {
                seen.put(uid, toCardDto(c));
            } else {
                MentorCardDto existing = seen.get(uid);
                existing.getTeachingSkills().add(skillSummary(c.getTeachingSkill()));
            }
        }

        return ResponseEntity.ok(ApiResponse.ok(new ArrayList<>(seen.values())));
    }

    @GetMapping("/{mentorId}")
    public ResponseEntity<ApiResponse<MentorProfileDto>> getMentorProfile(@PathVariable UUID mentorId) {
        User mentor = userRepository.findById(mentorId)
                .orElseThrow(() -> new ResourceNotFoundException("Mentor not found: " + mentorId));
        List<UserSkill> teachSkills = userSkillRepository.findByUserIdAndSkillType(mentorId, UserSkill.SkillType.TEACH);
        return ResponseEntity.ok(ApiResponse.ok(toProfileDto(mentor, teachSkills)));
    }

    private MentorCardDto toCardDto(CandidateRankingService.RankedCandidate c) {
        User u = c.getUser();
        MentorCardDto dto = new MentorCardDto();
        dto.setId(u.getId());
        dto.setFullName(u.getFullName());
        dto.setHeadline(u.getHeadline());
        dto.setAvatarUrl(u.getAvatarUrl());
        dto.setRatingAverage(u.getRatingAverage() != null ? u.getRatingAverage().doubleValue() : 5.0);
        dto.setTotalReviews(u.getTotalReviews() != null ? u.getTotalReviews() : 0);
        dto.setRankScore(c.getScore());
        dto.setHourlyCreditRate(c.getTeachingSkill().getHourlyCreditRate());
        dto.setTeachingSkills(new ArrayList<>(List.of(skillSummary(c.getTeachingSkill()))));
        return dto;
    }

    private Map<String, Object> skillSummary(UserSkill us) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", us.getSkill().getId());
        map.put("name", us.getSkill().getName());
        map.put("slug", us.getSkill().getSlug());
        map.put("proficiencyLevel", us.getProficiencyLevel().name());
        if (us.getSkill().getCategory() != null) {
            map.put("categoryId", us.getSkill().getCategory().getId().toString());
            map.put("categoryName", us.getSkill().getCategory().getName());
            map.put("categorySlug", us.getSkill().getCategory().getSlug());
        }
        return map;
    }

    private MentorProfileDto toProfileDto(User mentor, List<UserSkill> teachSkills) {
        MentorProfileDto dto = new MentorProfileDto();
        dto.setId(mentor.getId());
        dto.setFullName(mentor.getFullName());
        dto.setHeadline(mentor.getHeadline());
        dto.setBio(mentor.getBio());
        dto.setAvatarUrl(mentor.getAvatarUrl());
        dto.setRatingAverage(mentor.getRatingAverage() != null ? mentor.getRatingAverage().doubleValue() : 5.0);
        dto.setTotalReviews(mentor.getTotalReviews() != null ? mentor.getTotalReviews() : 0);
        dto.setTeachingSkills(teachSkills.stream().map(this::skillSummary).collect(Collectors.toList()));
        dto.setMemberSince(mentor.getCreatedAt());
        return dto;
    }
}
