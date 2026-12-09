package com.skilledger.profile;

import com.skilledger.exception.ResourceNotFoundException;
import com.skilledger.model.*;
import com.skilledger.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final UserSkillRepository userSkillRepository;
    private final SkillRepository skillRepository;
    private final AvailabilityRepository availabilityRepository;

    public ProfileService(UserRepository userRepository,
                          UserSkillRepository userSkillRepository,
                          SkillRepository skillRepository,
                          AvailabilityRepository availabilityRepository) {
        this.userRepository = userRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillRepository = skillRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Transactional(readOnly = true)
    public User getProfile(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    @Transactional(readOnly = true)
    public User getProfileByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    @Transactional
    public User updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (request.getFullName() != null) user.setFullName(request.getFullName().trim());
        if (request.getHeadline() != null) user.setHeadline(request.getHeadline().trim());
        if (request.getBio() != null) user.setBio(request.getBio().trim());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl().trim());
        if (request.getTimezone() != null && !request.getTimezone().isBlank()) {
            try {
                java.time.ZoneId.of(request.getTimezone().trim());
                user.setTimezone(request.getTimezone().trim());
            } catch (Exception e) {
                throw new com.skilledger.exception.InvalidOperationException("Invalid timezone: " + request.getTimezone());
            }
        }

        return userRepository.save(user);
    }

    @Transactional
    public UserSkill addUserSkill(UUID userId, UUID skillId, UserSkill.SkillType skillType,
                                  UserSkill.ProficiencyLevel proficiencyLevel) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found: " + skillId));

        // Idempotent: return existing if duplicate
        return userSkillRepository.findByUserIdAndSkillIdAndSkillType(userId, skillId, skillType)
                .orElseGet(() -> userSkillRepository.save(
                        new UserSkill(user, skill, skillType, proficiencyLevel)));
    }

    @Transactional
    public void removeUserSkill(UUID userId, UUID userSkillId) {
        UserSkill userSkill = userSkillRepository.findById(userSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("UserSkill not found: " + userSkillId));
        if (!userSkill.getUser().getId().equals(userId)) {
            throw new com.skilledger.exception.InvalidOperationException("Cannot remove another user's skill");
        }
        userSkillRepository.delete(userSkill);
    }

    @Transactional(readOnly = true)
    public List<UserSkill> getUserSkills(UUID userId) {
        return userSkillRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Availability> getAvailability(UUID userId) {
        return availabilityRepository.findByUserIdAndActiveTrue(userId);
    }

    @Transactional
    public Availability addAvailability(UUID userId, Availability availability) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        validateAvailabilitySlot(userId, availability, null);
        availability.setUser(user);
        return availabilityRepository.save(availability);
    }

    @Transactional
    public Availability updateAvailability(UUID userId, UUID availabilityId, java.time.DayOfWeek dayOfWeek,
                                           java.time.LocalTime startTime, java.time.LocalTime endTime) {
        Availability avail = availabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found: " + availabilityId));
        if (!avail.getUser().getId().equals(userId)) {
            throw new com.skilledger.exception.InvalidOperationException("Cannot modify another user's availability");
        }
        avail.setDayOfWeek(dayOfWeek);
        avail.setStartTime(startTime);
        avail.setEndTime(endTime);
        validateAvailabilitySlot(userId, avail, availabilityId);
        return availabilityRepository.save(avail);
    }

    private void validateAvailabilitySlot(UUID userId, Availability candidate, UUID excludeId) {
        if (!candidate.getEndTime().isAfter(candidate.getStartTime())) {
            throw new com.skilledger.exception.InvalidOperationException("Availability end time must be after start time.");
        }
        List<Availability> existing = availabilityRepository.findByUserIdAndActiveTrue(userId);
        boolean overlaps = existing.stream()
                .filter(a -> excludeId == null || !a.getId().equals(excludeId))
                .anyMatch(a -> a.getDayOfWeek() == candidate.getDayOfWeek() &&
                               a.getStartTime().isBefore(candidate.getEndTime()) &&
                               a.getEndTime().isAfter(candidate.getStartTime()));
        if (overlaps) {
            throw new com.skilledger.exception.InvalidOperationException(
                    "This availability slot overlaps with an existing slot on " + candidate.getDayOfWeek() + ".");
        }
    }

    @Transactional
    public void removeAvailability(UUID userId, UUID availabilityId) {
        Availability avail = availabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found: " + availabilityId));
        if (!avail.getUser().getId().equals(userId)) {
            throw new com.skilledger.exception.InvalidOperationException("Cannot modify another user's availability");
        }
        avail.setActive(false);
        availabilityRepository.save(avail);
    }

    @Transactional
    public void recalculateRating(UUID targetUserId, Double newAverage, Long totalCount) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (newAverage != null) {
            user.setRatingAverage(BigDecimal.valueOf(newAverage));
        }
        if (totalCount != null) {
            user.setTotalReviews(totalCount.intValue());
        }
        userRepository.save(user);
    }
}
