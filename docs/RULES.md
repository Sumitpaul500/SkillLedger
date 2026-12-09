# SkillLedger — Engineering Rules & Constraints

## 1. Core Architectural Rules

1. **REQUESTED ≠ BOOKED**: A session request submitted by a learner starts in `PENDING` status. It MUST NOT lock time slots or consume learner credits.
2. **MENTOR ACCEPTANCE REQUIRED**: ACSE Engine slot locks and credit pre-authorization escrow trigger ONLY when a mentor explicitly accepts a pending request.
3. **DUAL CANCELLATION CAPABILITY**: Both the Learner and the Mentor have authorization to cancel a `CONFIRMED` or `PENDING` session.
4. **ATOMIC CREDIT REFUND**: Session cancellation MUST atomically release the mentor's slot in `mentor_slot_reservations`, return reserved credits to the learner's `available_credits`, and insert a `REFUND` transaction entry into `ledger_transactions`.
5. **IDEMPOTENT SETTLEMENT**: Session completion settlements use a unique `transaction_id` constraint (`SETTLE-{sessionId}`) to prevent double-crediting.
6. **PERSISTENT SKILL LEVELS**: Every user skill record must store an explicit proficiency level (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`) in the database.
7. **REAL CATEGORY FILTERING**: Category filtering MUST query actual DB relationships across all 14 supported categories.
8. **CENTRALIZED THEME TOKENS**: UI styling MUST use semantic CSS Custom Variables supporting both Light Mode and Dark Mode without hardcoding scattered theme values.
