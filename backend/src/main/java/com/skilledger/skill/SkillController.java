package com.skilledger.skill;

import com.skilledger.common.ApiResponse;
import com.skilledger.model.Skill;
import com.skilledger.model.SkillCategory;
import com.skilledger.repository.SkillCategoryRepository;
import com.skilledger.repository.SkillRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SkillController {

    private final SkillRepository skillRepository;
    private final SkillCategoryRepository categoryRepository;

    public SkillController(SkillRepository skillRepository, SkillCategoryRepository categoryRepository) {
        this.skillRepository = skillRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<SkillCategory>>> getAllCategories() {
        return ResponseEntity.ok(ApiResponse.ok(categoryRepository.findAll()));
    }

    @GetMapping("/skills")
    public ResponseEntity<ApiResponse<List<Skill>>> getAllSkills(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) UUID categoryId) {
        List<Skill> skills;
        if (query != null && !query.isBlank()) {
            skills = skillRepository.searchSkills(query);
        } else if (categoryId != null) {
            skills = skillRepository.findByCategoryId(categoryId);
        } else {
            skills = skillRepository.findAll();
        }
        return ResponseEntity.ok(ApiResponse.ok(skills));
    }

    @GetMapping("/skills/{id}")
    public ResponseEntity<ApiResponse<Skill>> getSkillById(@PathVariable UUID id) {
        return skillRepository.findById(id)
                .map(skill -> ResponseEntity.ok(ApiResponse.ok(skill)))
                .orElse(ResponseEntity.notFound().build());
    }
}
