package com.skilledger.profile;

import com.skilledger.common.ApiResponse;
import com.skilledger.model.*;
import com.skilledger.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ProfileController {

    private final ProfileService profileService;
    private final UserRepository userRepository;

    public ProfileController(ProfileService profileService, UserRepository userRepository) {
        this.profileService = profileService;
        this.userRepository = userRepository;
    }

    private UUID getCurrentUserId(Authentication auth) {
        String email = ((UserDetails) auth.getPrincipal()).getUsername();
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    @GetMapping("/profiles/me")
    public ResponseEntity<ApiResponse<User>> getMyProfile(Authentication auth) {
        UUID userId = getCurrentUserId(auth);
        User user = profileService.getProfile(userId);
        return ResponseEntity.ok(ApiResponse.ok(user));
    }

    @GetMapping("/profiles/{userId}")
    public ResponseEntity<ApiResponse<User>> getPublicProfile(@PathVariable UUID userId) {
        User user = profileService.getProfile(userId);
        return ResponseEntity.ok(ApiResponse.ok(user));
    }

    @PutMapping("/profiles/me")
    public ResponseEntity<ApiResponse<User>> updateProfile(
            Authentication auth,
            @Valid @RequestBody UpdateProfileRequest request) {
        UUID userId = getCurrentUserId(auth);
        User updated = profileService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", updated));
    }

    @GetMapping("/profiles/me/skills")
    public ResponseEntity<ApiResponse<List<UserSkill>>> getMySkills(Authentication auth) {
        UUID userId = getCurrentUserId(auth);
        return ResponseEntity.ok(ApiResponse.ok(profileService.getUserSkills(userId)));
    }

    @PostMapping("/profiles/me/skills")
    public ResponseEntity<ApiResponse<UserSkill>> addSkill(
            Authentication auth,
            @RequestBody Map<String, String> body) {
        UUID userId = getCurrentUserId(auth);
        UUID skillId = UUID.fromString(body.get("skillId"));
        UserSkill.SkillType type = UserSkill.SkillType.valueOf(body.get("skillType"));
        UserSkill.ProficiencyLevel level = body.containsKey("proficiencyLevel")
                ? UserSkill.ProficiencyLevel.valueOf(body.get("proficiencyLevel"))
                : UserSkill.ProficiencyLevel.INTERMEDIATE;

        UserSkill saved = profileService.addUserSkill(userId, skillId, type, level);
        return ResponseEntity.ok(ApiResponse.ok("Skill added", saved));
    }

    @DeleteMapping("/profiles/me/skills/{userSkillId}")
    public ResponseEntity<ApiResponse<Void>> removeSkill(
            Authentication auth,
            @PathVariable UUID userSkillId) {
        UUID userId = getCurrentUserId(auth);
        profileService.removeUserSkill(userId, userSkillId);
        return ResponseEntity.ok(ApiResponse.ok("Skill removed", null));
    }

    @GetMapping("/availability/my")
    public ResponseEntity<ApiResponse<List<Availability>>> getMyAvailability(Authentication auth) {
        UUID userId = getCurrentUserId(auth);
        return ResponseEntity.ok(ApiResponse.ok(profileService.getAvailability(userId)));
    }

    @GetMapping("/availability/{userId}")
    public ResponseEntity<ApiResponse<List<Availability>>> getUserAvailability(@PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.ok(profileService.getAvailability(userId)));
    }

    @PostMapping("/availability")
    public ResponseEntity<ApiResponse<Availability>> addAvailability(
            Authentication auth,
            @RequestBody Map<String, String> body) {
        UUID userId = getCurrentUserId(auth);
        Availability avail = new Availability();
        avail.setDayOfWeek(DayOfWeek.valueOf(body.get("dayOfWeek")));
        avail.setStartTime(LocalTime.parse(body.get("startTime")));
        avail.setEndTime(LocalTime.parse(body.get("endTime")));
        Availability saved = profileService.addAvailability(userId, avail);
        return ResponseEntity.ok(ApiResponse.ok("Availability slot added", saved));
    }

    @PutMapping("/availability/{availabilityId}")
    public ResponseEntity<ApiResponse<Availability>> updateAvailability(
            Authentication auth,
            @PathVariable UUID availabilityId,
            @RequestBody Map<String, String> body) {
        UUID userId = getCurrentUserId(auth);
        DayOfWeek day = DayOfWeek.valueOf(body.get("dayOfWeek"));
        LocalTime start = LocalTime.parse(body.get("startTime"));
        LocalTime end = LocalTime.parse(body.get("endTime"));
        Availability updated = profileService.updateAvailability(userId, availabilityId, day, start, end);
        return ResponseEntity.ok(ApiResponse.ok("Availability slot updated", updated));
    }

    @DeleteMapping("/availability/{availabilityId}")
    public ResponseEntity<ApiResponse<Void>> removeAvailability(
            Authentication auth,
            @PathVariable UUID availabilityId) {
        UUID userId = getCurrentUserId(auth);
        profileService.removeAvailability(userId, availabilityId);
        return ResponseEntity.ok(ApiResponse.ok("Availability removed", null));
    }
}
