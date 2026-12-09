package com.skilledger.config;

import com.skilledger.model.*;
import com.skilledger.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedDatabase(
            UserRepository userRepo,
            SkillCategoryRepository categoryRepo,
            SkillRepository skillRepo,
            UserSkillRepository userSkillRepo,
            CreditAccountRepository creditRepo,
            LedgerTransactionRepository ledgerRepo,
            AvailabilityRepository availRepo,
            PasswordEncoder encoder
    ) {
        return args -> {
            if (categoryRepo.count() > 0) {
                log.info("Database already seeded, skipping DataSeeder execution.");
                return;
            }

            log.info("Seeding SkillLedger database with 14 categories and 15 diverse mentors...");

            // --- 14 SKILL CATEGORIES ---
            SkillCategory lit = categoryRepo.save(new SkillCategory("Literature", "literature", "Creative writing, poetry, essay craft, and storytelling", "BookOpen"));
            SkillCategory tech = categoryRepo.save(new SkillCategory("Technology", "technology", "Software, web, cloud computing, and databases", "Code"));
            SkillCategory bus = categoryRepo.save(new SkillCategory("Business", "business", "Strategy, product management, and entrepreneurship", "Briefcase"));
            SkillCategory des = categoryRepo.save(new SkillCategory("Design", "design", "UI/UX, Figma, vector design, and design systems", "Palette"));
            SkillCategory lang = categoryRepo.save(new SkillCategory("Languages", "languages", "Foreign language learning and conversational practice", "Globe"));
            SkillCategory sci = categoryRepo.save(new SkillCategory("Science", "science", "Physics, chemistry, astronomy, and biotechnology", "Atom"));
            SkillCategory math = categoryRepo.save(new SkillCategory("Mathematics", "mathematics", "Calculus, linear algebra, statistics, and discrete math", "Binary"));
            SkillCategory mus = categoryRepo.save(new SkillCategory("Music", "music", "Acoustic guitar, piano, composition, and audio production", "Music"));
            SkillCategory spo = categoryRepo.save(new SkillCategory("Sports & Wellness", "sports-wellness", "Chess strategy, yoga, fitness, and mindfulness", "Activity"));
            SkillCategory fin = categoryRepo.save(new SkillCategory("Finance", "finance", "Personal finance, stock markets, valuation, and accounting", "TrendingUp"));
            SkillCategory mkt = categoryRepo.save(new SkillCategory("Marketing", "marketing", "Digital marketing, SEO, growth hacking, and content strategy", "Megaphone"));
            SkillCategory pho = categoryRepo.save(new SkillCategory("Photography", "photography", "Portrait lighting, composition, and Lightroom editing", "Camera"));
            SkillCategory com = categoryRepo.save(new SkillCategory("Communication", "communication", "Public speaking, business negotiation, and presentation", "MessageSquare"));
            SkillCategory prg = categoryRepo.save(new SkillCategory("Programming", "programming", "C++, Rust, Data Structures & Algorithms, and System Design", "Terminal"));

            // --- SKILLS ---
            // Literature
            Skill creativeWriting = skillRepo.save(new Skill("Creative Writing", "creative-writing", "Crafting fiction, novels, and narrative storytelling", lit));
            Skill poetry = skillRepo.save(new Skill("Poetry & Metaphor", "poetry", "Meter, cadence, and poetic imagery", lit));
            Skill essayWriting = skillRepo.save(new Skill("Essay Writing", "essay-writing", "Persuasive argumentation and structured essay composition", lit));

            // Technology & Programming
            Skill java = skillRepo.save(new Skill("Java & Spring Boot", "java", "Enterprise backend development with Java 17 and Spring Boot", tech));
            Skill python = skillRepo.save(new Skill("Python", "python", "Python automation, data analysis, and script engineering", tech));
            Skill react = skillRepo.save(new Skill("React.js", "reactjs", "Modern frontend web applications with React hooks and Redux", tech));
            Skill dsa = skillRepo.save(new Skill("Data Structures & Algorithms", "dsa", "Binary trees, dynamic programming, and problem solving", prg));
            Skill rust = skillRepo.save(new Skill("Rust Systems Programming", "rust", "Memory-safe systems development with Rust", prg));

            // Design
            Skill figma = skillRepo.save(new Skill("Figma & UI/UX", "figma", "Prototyping, design tokens, and user experience research", des));
            Skill designSystems = skillRepo.save(new Skill("Design Systems", "design-systems", "Building scalable component libraries and tokens", des));

            // Languages
            Skill spanish = skillRepo.save(new Skill("Spanish", "spanish", "Conversational and business Spanish fluency", lang));
            Skill french = skillRepo.save(new Skill("French", "french", "French grammar, vocabulary, and dialogue", lang));
            Skill assamese = skillRepo.save(new Skill("Assamese", "assamese", "Native Assamese language instruction and literature", lang));

            // Science & Mathematics
            Skill physics = skillRepo.save(new Skill("Quantum Physics", "quantum-physics", "Fundamentals of quantum mechanics and wave equations", sci));
            Skill calculus = skillRepo.save(new Skill("Calculus & Linear Algebra", "calculus", "Multivariable calculus and matrix transformations", math));

            // Music & Sports
            Skill guitar = skillRepo.save(new Skill("Acoustic Guitar", "guitar", "Chords, fingerpicking techniques, and rhythm", mus));
            Skill chess = skillRepo.save(new Skill("Chess Strategy", "chess", "Opening repertoires, tactics, and endgame mastery", spo));

            // Business & Finance & Marketing
            Skill productMgmt = skillRepo.save(new Skill("Product Management", "product-mgmt", "Roadmapping, user stories, and product analytics", bus));
            Skill personalFinance = skillRepo.save(new Skill("Personal Finance & Investing", "finance-investing", "Index funds, budgeting, and portfolio allocation", fin));
            Skill seo = skillRepo.save(new Skill("SEO & Digital Growth", "seo-growth", "Search engine optimization and content growth engines", mkt));

            // Communication & Photography
            Skill publicSpeaking = skillRepo.save(new Skill("Public Speaking", "public-speaking", "Stage confidence, vocal delivery, and keynote prep", com));
            Skill photography = skillRepo.save(new Skill("Portrait Photography", "photography", "Camera settings, lighting angles, and post-processing", pho));

            // --- 15 DIVERSE MENTORS ---

            // 1. Alice Chen (Technology / Programming)
            User alice = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "alice@skilledger.io", "Alice Chen", "Senior Full-Stack Architect | Ex-Tech Lead", 15, 4.9, 24);
            userSkillRepo.save(new UserSkill(alice, java, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(alice, react, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(alice, figma, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, alice, DayOfWeek.MONDAY, "10:00", "16:00");
            addAvail(availRepo, alice, DayOfWeek.WEDNESDAY, "14:00", "18:00");

            // 2. Bob Martinez (Design / Photography)
            User bob = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "bob@skilledger.io", "Bob Martinez", "Staff Product Designer | Figma Mentor", 9, 4.8, 18);
            userSkillRepo.save(new UserSkill(bob, figma, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(bob, designSystems, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(bob, photography, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.INTERMEDIATE));
            userSkillRepo.save(new UserSkill(bob, react, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, bob, DayOfWeek.TUESDAY, "13:00", "17:00");
            addAvail(availRepo, bob, DayOfWeek.THURSDAY, "13:00", "17:00");

            // 3. Eleanor Vance (Literature)
            User eleanor = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "eleanor@skilledger.io", "Eleanor Vance", "Published Author & Creative Writing Coach", 12, 5.0, 31);
            userSkillRepo.save(new UserSkill(eleanor, creativeWriting, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(eleanor, poetry, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(eleanor, essayWriting, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(eleanor, french, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.INTERMEDIATE));
            addAvail(availRepo, eleanor, DayOfWeek.MONDAY, "09:00", "13:00");
            addAvail(availRepo, eleanor, DayOfWeek.FRIDAY, "15:00", "19:00");

            // 4. Carol Thompson (Languages)
            User carol = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "carol@skilledger.io", "Carol Thompson", "Polyglot & Language Acquisition Specialist", 20, 4.9, 42);
            userSkillRepo.save(new UserSkill(carol, spanish, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(carol, french, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(carol, assamese, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.INTERMEDIATE));
            userSkillRepo.save(new UserSkill(carol, creativeWriting, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, carol, DayOfWeek.WEDNESDAY, "10:00", "14:00");
            addAvail(availRepo, carol, DayOfWeek.SATURDAY, "11:00", "15:00");

            // 5. David Kim (Music & Production)
            User dave = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "dave@skilledger.io", "David Kim", "Session Guitarist & Audio Producer", 7, 4.7, 15);
            userSkillRepo.save(new UserSkill(dave, guitar, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(dave, rust, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, dave, DayOfWeek.TUESDAY, "16:00", "20:00");

            // 6. Marcus Aurelius (Sports & Chess)
            User marcus = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "marcus@skilledger.io", "Marcus Vance", "FIDE Master & Chess Strategy Coach", 18, 5.0, 56);
            userSkillRepo.save(new UserSkill(marcus, chess, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(marcus, calculus, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.INTERMEDIATE));
            addAvail(availRepo, marcus, DayOfWeek.MONDAY, "14:00", "18:00");

            // 7. Dr. Sophia Al-Mansoor (Science & Physics)
            User sophia = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "sophia@skilledger.io", "Dr. Sophia Al-Mansoor", "Astrophysicist & Quantum Educator", 14, 4.9, 29);
            userSkillRepo.save(new UserSkill(sophia, physics, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(sophia, calculus, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(sophia, python, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.INTERMEDIATE));
            addAvail(availRepo, sophia, DayOfWeek.THURSDAY, "10:00", "14:00");

            // 8. Rahul Sharma (Mathematics & Algo)
            User rahul = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "rahul@skilledger.io", "Rahul Sharma", "Competitive Programmer & Algo Coach", 11, 4.8, 33);
            userSkillRepo.save(new UserSkill(rahul, dsa, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(rahul, calculus, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(rahul, rust, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.INTERMEDIATE));
            addAvail(availRepo, rahul, DayOfWeek.FRIDAY, "14:00", "18:00");

            // 9. Vikram Roy (Finance & Investing)
            User vikram = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "vikram@skilledger.io", "Vikram Roy", "Chartered Financial Analyst & Investor", 16, 4.9, 38);
            userSkillRepo.save(new UserSkill(vikram, personalFinance, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(vikram, productMgmt, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, vikram, DayOfWeek.SATURDAY, "10:00", "14:00");

            // 10. Jessica Miller (Marketing & SEO)
            User jessica = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "jessica@skilledger.io", "Jessica Miller", "Growth Marketing Lead", 10, 4.7, 21);
            userSkillRepo.save(new UserSkill(jessica, seo, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(jessica, figma, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.INTERMEDIATE));
            addAvail(availRepo, jessica, DayOfWeek.WEDNESDAY, "15:00", "19:00");

            // 11. Arunjyoti Das (Literature & Assamese)
            User arun = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "arun@skilledger.io", "Arunjyoti Das", "Assamese Literature Scholar & Writer", 14, 4.9, 27);
            userSkillRepo.save(new UserSkill(arun, assamese, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(arun, creativeWriting, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            userSkillRepo.save(new UserSkill(arun, essayWriting, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            addAvail(availRepo, arun, DayOfWeek.SUNDAY, "10:00", "15:00");

            // 12. Maya Lin (Communication & Stage)
            User maya = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "maya@skilledger.io", "Maya Lin", "TEDx Speaker & Executive Speech Coach", 22, 5.0, 64);
            userSkillRepo.save(new UserSkill(maya, publicSpeaking, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(maya, productMgmt, UserSkill.SkillType.LEARN, UserSkill.ProficiencyLevel.BEGINNER));
            addAvail(availRepo, maya, DayOfWeek.TUESDAY, "09:00", "13:00");

            // 13. Lucas Thorne (Programming / Rust)
            User lucas = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "lucas@skilledger.io", "Lucas Thorne", "Rust Core Contributor & Systems Engineer", 13, 4.8, 19);
            userSkillRepo.save(new UserSkill(lucas, rust, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(lucas, dsa, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            addAvail(availRepo, lucas, DayOfWeek.THURSDAY, "14:00", "18:00");

            // 14. Sarah Jenkins (Business & Product)
            User sarah = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "sarah@skilledger.io", "Sarah Jenkins", "VP of Product | Startup Founder", 19, 4.9, 45);
            userSkillRepo.save(new UserSkill(sarah, productMgmt, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(sarah, publicSpeaking, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            addAvail(availRepo, sarah, DayOfWeek.FRIDAY, "10:00", "14:00");

            // 15. Antonio Rossi (Photography)
            User antonio = createUser(userRepo, creditRepo, ledgerRepo, encoder,
                    "antonio@skilledger.io", "Antonio Rossi", "National Geographic Travel Photographer", 15, 4.9, 39);
            userSkillRepo.save(new UserSkill(antonio, photography, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.EXPERT));
            userSkillRepo.save(new UserSkill(antonio, spanish, UserSkill.SkillType.TEACH, UserSkill.ProficiencyLevel.ADVANCED));
            addAvail(availRepo, antonio, DayOfWeek.SATURDAY, "14:00", "18:00");

            log.info("Seeding complete: 14 categories, 21 skills, 15 mentors created.");
        };
    }

    private User createUser(UserRepository userRepo, CreditAccountRepository creditRepo,
                            LedgerTransactionRepository ledgerRepo,
                            PasswordEncoder encoder, String email, String name, String headline,
                            int credits, double ratingAvg, int reviewsCount) {
        User user = new User(email, encoder.encode("password123"), name);
        user.setHeadline(headline);
        user.setRatingAverage(BigDecimal.valueOf(ratingAvg));
        user.setTotalReviews(reviewsCount);
        user = userRepo.save(user);

        CreditAccount account = new CreditAccount(user, credits);
        creditRepo.save(account);

        LedgerTransaction tx = new LedgerTransaction(
                "BONUS-WELCOME-" + user.getId(), user, null,
                LedgerTransaction.TransactionType.BONUS, credits, credits,
                "Welcome bonus credits"
        );
        ledgerRepo.save(tx);

        return user;
    }

    private void addAvail(AvailabilityRepository availRepo, User user, DayOfWeek day, String start, String end) {
        Availability a = new Availability();
        a.setUser(user);
        a.setDayOfWeek(day);
        a.setStartTime(LocalTime.parse(start));
        a.setEndTime(LocalTime.parse(end));
        a.setActive(true);
        availRepo.save(a);
    }
}
