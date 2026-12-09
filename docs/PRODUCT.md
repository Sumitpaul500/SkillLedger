# SkillLedger — Product Specification & User Journeys

## 1. Product Vision

**SkillLedger** is a decentralized peer-to-peer learning ecosystem where users trade knowledge using a time-backed credit standard. 1 hour of teaching earns 1 credit, which can be spent learning any skill from another mentor.

---

## 2. Updated User Journeys

### 2.1 Learner Journey: Requesting a Session
1. **Explore Mentors**: Learner browses mentors filtered by 14 categories (`Literature`, `Technology`, `Business`, `Design`, `Languages`, `Science`, `Mathematics`, `Music`, `Sports`, `Finance`, `Marketing`, `Photography`, `Communication`, `Programming`).
2. **View Skill Levels**: Learner sees mentor proficiency levels (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`).
3. **Send Session Request**: Learner selects date, time, and sends a request $\rightarrow$ Status is **`PENDING`**. No credits or time slots are locked yet.
4. **Notification**: Learner receives notification when the mentor responds.
   - If **ACCEPTED**: ACSE Engine locks the slot, places 1 Credit in escrow, and session becomes **`CONFIRMED`**.
   - If **REJECTED**: Request status becomes **`REJECTED`** with zero credit movement.
5. **Session Cancellation**: If either participant cancels, 1 Credit is atomically refunded to the learner's available balance and logged as a `REFUND` in the audit ledger.

### 2.2 Mentor Journey: Managing Incoming Requests
1. **Incoming Requests Tab**: Mentor sees new incoming session requests with requested skill, level, time, and learner message.
2. **Action Buttons**: Mentor clicks **[Accept Request]** or **[Decline Request]**.
3. **ACSE Execution**: Accepting triggers automatic ACSE slot validation and credit hold.
4. **Session Completion**: Upon completing the session, mentor clicks **[Complete & Settle]** to receive 1 Credit transferred to their available balance.

---

## 3. Skill Onboarding Journey
- Post-signup onboarding collects the user's primary goal (`Learn`, `Teach`, `Both`).
- Users can add multiple skills they offer to teach or want to learn, along with categories and proficiency levels.
- Skills persist to the user profile and power the candidate ranking engine.
