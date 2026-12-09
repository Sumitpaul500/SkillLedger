# SkillLedger — System Architecture Specification

## 1. System Overview

**SkillLedger** is a computer-implemented peer-to-peer skill credit exchange and collaborative learning platform. It allows users to trade knowledge on a time-credit standard:
- **1 hour of teaching = 1 credit earned**
- **1 credit spent = 1 hour of learning**

Users operate under a unified **Dual-Role Model**, acting as a learner for one topic while acting as a mentor for another using a single user account.

The platform is powered by **ACSE (Adaptive Conflict-Free Session Allocation and Idempotent Credit Settlement Engine)**, a backend concurrency and transactional subsystem designed to eliminate distributed race conditions, prevent slot contention, automatically reroute upon booking collisions, atomically hold/release credit pre-authorizations, and enforce idempotent financial settlements.

---

## 2. Updated Session Request & Acceptance Architecture

```mermaid
sequenceDiagram
    autonumber
    actor Learner
    participant Frontend
    participant SessionService
    actor Mentor
    participant ACSE_Engine
    participant Database

    Learner->>Frontend: Select Mentor, Skill, Time & Send Request
    Frontend->>SessionService: POST /api/sessions/request
    SessionService->>Database: Save Session (Status: PENDING)
    SessionService-->>Mentor: Notify: New Session Request Received
    Note over Learner,Mentor: No slot locks or credit holds occur in PENDING state

    alt Mentor Rejects Request
        Mentor->>SessionService: POST /api/sessions/{id}/reject
        SessionService->>Database: Update Session (Status: REJECTED)
        SessionService-->>Learner: Notify: Request Declined (Zero Credit/Slot Impact)
    else Mentor Accepts Request
        Mentor->>SessionService: POST /api/sessions/{id}/accept
        SessionService->>ACSE_Engine: Trigger Slot Reservation (SERIALIZABLE + UNIQUE Constraint)
        
        alt Slot Collision / Overlap Detected
            ACSE_Engine-->>SessionService: SlotConflictException
            SessionService->>Database: Update Session (Status: FAILED)
            SessionService-->>Mentor: Error: Slot collision, lock failed
        else Slot Secured
            ACSE_Engine->>Database: Reserve Slot in mentor_slot_reservations
            SessionService->>ACSE_Engine: Trigger Credit Pre-Auth (Pessimistic Lock)
            ACSE_Engine->>Database: available_credits -= 1, reserved_credits += 1
            SessionService->>Database: Update Session (Status: CONFIRMED)
            SessionService-->>Learner: Notify: Request Accepted & Session Confirmed!
        end
    end

    alt Dual Cancellation (Learner or Mentor)
        actor Participant
        Participant->>SessionService: POST /api/sessions/{id}/cancel
        SessionService->>ACSE_Engine: Release Slot & Refund Reserved Credits
        ACSE_Engine->>Database: reserved_credits -= 1, available_credits += 1
        ACSE_Engine->>Database: Log LedgerTransaction (Type: REFUND)
        SessionService->>Database: Update Session (Status: CANCELLED)
        SessionService-->>OtherParticipant: Notify: Session Cancelled & Credits Refunded
    end
```

---

## 3. Technology Stack & Theme System

| Layer | Technology | Specifications |
| :--- | :--- | :--- |
| **Frontend UI** | **React 18** + **Vite** | Modern SPA with fast HMR and responsive views |
| **Styling & Theme** | **Tailwind CSS** + **CSS Variables** | Dual Light & Dark Mode theme system with semantic tokens |
| **State Management** | **Redux Toolkit** (`@reduxjs/toolkit`) | Centralized state slices for Auth, Credits, Sessions, Mentors |
| **Backend Core** | **Java 17+ / Spring Boot 3.x** | Enterprise modular monolith with transactional security |
| **Security & Auth** | **Spring Security 6** + **JWT** | Stateless token authentication with BCrypt hashing |
| **Relational DB** | **PostgreSQL / H2** | 14 skill categories, 21 skills, skill levels (`BEGINNER` $\to$ `EXPERT`) |

---

## 4. Database Entity Relationship (ER) Model

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    USERS ||--o{ USER_SKILLS : teaches_or_learns
    USERS ||--o{ AVAILABILITIES : defines
    USERS ||--|| CREDIT_ACCOUNTS : owns
    USERS ||--o{ SESSIONS : books_as_learner
    USERS ||--o{ SESSIONS : provides_as_mentor
    USERS ||--o{ REVIEWS : writes_review
    USERS ||--o{ NOTIFICATIONS : receives

    SKILL_CATEGORIES ||--o{ SKILLS : contains
    SKILLS ||--o{ USER_SKILLS : categorized_under

    SESSIONS ||--o| MENTOR_SLOT_RESERVATIONS : holds_slot
    SESSIONS ||--o| CREDIT_RESERVATIONS : preauthorizes
    SESSIONS ||--o{ LEDGER_TRANSACTIONS : settles_through

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        text headline
        decimal rating_average
        int total_reviews
    }

    USER_SKILLS {
        uuid id PK
        uuid user_id FK
        uuid skill_id FK
        varchar skill_type
        varchar proficiency_level
    }

    SKILL_CATEGORIES {
        uuid id PK
        varchar name UK
        varchar slug UK
    }

    SESSIONS {
        uuid id PK
        varchar booking_reference UK
        uuid learner_id FK
        uuid mentor_id FK
        uuid skill_id FK
        varchar status
        text learner_notes
        text mentor_response_notes
    }
```
