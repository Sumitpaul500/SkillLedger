package com.skilledger.review;

import com.skilledger.common.ApiResponse;
import com.skilledger.exception.InvalidOperationException;
import com.skilledger.exception.ResourceNotFoundException;
import com.skilledger.model.*;
import com.skilledger.profile.ProfileService;
import com.skilledger.repository.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final ProfileService profileService;

    public ReviewController(ReviewRepository reviewRepository,
                            SessionRepository sessionRepository,
                            UserRepository userRepository,
                            ProfileService profileService) {
        this.reviewRepository = reviewRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.profileService = profileService;
    }

    private UUID getCurrentUserId(Authentication auth) {
        String email = ((UserDetails) auth.getPrincipal()).getUsername();
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Review>> submitReview(
            Authentication auth,
            @RequestBody Map<String, Object> body) {

        UUID reviewerId = getCurrentUserId(auth);
        UUID sessionId = UUID.fromString((String) body.get("sessionId"));
        int rating = (Integer) body.get("rating");
        String comment = (String) body.getOrDefault("comment", "");
        String feedbackTags = (String) body.getOrDefault("feedbackTags", "");

        if (rating < 1 || rating > 5) {
            throw new InvalidOperationException("Rating must be between 1 and 5");
        }

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        if (!session.getLearner().getId().equals(reviewerId)) {
            throw new InvalidOperationException("Only the learner can submit a review for this session");
        }

        if (session.getStatus() != Session.SessionStatus.COMPLETED &&
            session.getStatus() != Session.SessionStatus.SETTLED) {
            throw new InvalidOperationException("Reviews can only be submitted for completed sessions");
        }

        if (reviewRepository.existsBySessionIdAndReviewerId(sessionId, reviewerId)) {
            throw new InvalidOperationException("You have already submitted a review for this session");
        }

        User reviewer = userRepository.findById(reviewerId).orElseThrow();
        User mentor = session.getMentor();

        Review review = new Review(session, reviewer, mentor, rating, feedbackTags, comment);
        Review saved = reviewRepository.save(review);

        // Recalculate mentor average rating
        Double newAvg = reviewRepository.findAverageRatingByTargetUserId(mentor.getId());
        Long totalCount = reviewRepository.countByTargetUserId(mentor.getId());
        profileService.recalculateRating(mentor.getId(), newAvg, totalCount);

        return ResponseEntity.ok(ApiResponse.ok("Review submitted", saved));
    }

    @GetMapping("/mentor/{mentorId}")
    public ResponseEntity<ApiResponse<List<Review>>> getMentorReviews(@PathVariable UUID mentorId) {
        List<Review> reviews = reviewRepository.findByTargetUserIdOrderByCreatedAtDesc(mentorId);
        return ResponseEntity.ok(ApiResponse.ok(reviews));
    }
}
