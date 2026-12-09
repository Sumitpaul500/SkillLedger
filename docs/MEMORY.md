# SkillLedger — Project Memory & Architectural Change Log

## 1. Architectural Log & Major Milestone Updates

### Milestone 1: Core System Scaffolding (Phase 0 - 2)
- Scaffolded Spring Boot 3.2 backend with JPA entities, pessimistic locking repositories, global exception handler, and JWT security filter chain.
- Scaffolded Vite + React 18 frontend with Redux Toolkit slices (`auth`, `credit`, `session`).

### Milestone 2: ACSE Concurrency Engine & Idempotent Settlement (Phase 3 - 5)
- Implemented two-layer slot protection in `AcseSlotReservationService` (`SERIALIZABLE` range isolation + `UNIQUE(mentor_id, start_time, end_time)` constraint).
- Implemented credit escrow pre-authorization (`available_credits` $\to$ `reserved_credits`) and insert-first idempotent settlement (`UNIQUE(transaction_id)`).

### Milestone 3: LinkedIn-Style Session Request, Acceptance & Refund Engine (Master Prompt Expansion)
- **Session Request Shift**: Replaced automatic instant booking with a LinkedIn-style request flow. Learner sends request $\to$ Status `PENDING` (no credit/slot lock).
- **Mentor Acceptance & ACSE Trigger**: Mentor receives request in **Incoming Requests** dashboard and clicks **ACCEPT** or **DECLINE**. Accepting triggers ACSE slot lock and credit escrow pre-auth (`PENDING` $\to$ `CONFIRMED`).
- **Dual Cancellation & Refund**: Both Learner and Mentor can cancel confirmed sessions. Cancellation releases the mentor's slot, refunds reserved credits back to learner's available balance, and logs a `REFUND` entry in `LedgerTransaction`.
- **Expanded Mentor Dataset**: Seeded 14 categories (`Literature`, `Technology`, `Business`, `Design`, `Languages`, `Science`, `Mathematics`, `Music`, `Sports & Wellness`, `Finance`, `Marketing`, `Photography`, `Communication`, `Programming`), 21 skills, and 15 diverse mentors with proficiency levels (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`).
- **Signup Onboarding**: Added post-signup `/onboarding` page for multi-skill configuration.
- **Light & Dark Mode**: Created dual theme system using semantic CSS variables and Tailwind classes.
- **Documentation Integrity**: Updated all 6 markdown files (`ARCHITECTURE.md`, `DESIGN.md`, `PRODUCT.md`, `RULES.md`, `TASKS.md`, `MEMORY.md`).

---

## 2. Key Verification Command Summary
- Maven Compile: `mvn clean compile -q`
- Backend Run: `mvn spring-boot:run -q` (Port 8080)
- Frontend Dev: `npm run dev` (Port 5174)
- Verification script test results: **100% Passed (Request -> Accept -> ACSE Lock -> Refund -> Ledger Log)**
