# SkillLedger

> **An AI-Assisted Peer-to-Peer Skill Credit and Collaborative Learning Platform**  
> Powered by **ACSE** — *Adaptive Conflict-Free Session Allocation and Idempotent Credit Settlement Engine*

---

## 🌟 Overview

**SkillLedger** is a decentralized knowledge-sharing platform where time is the universal currency:
- **1 hour of teaching = 1 credit earned**
- **1 credit spent = 1 hour of learning**

A single user account can simultaneously act as a **Learner** (booking sessions to acquire new skills) and as a **Mentor** (offering sessions to earn credits).

SkillLedger solves the concurrency, conflict, and settlement challenges inherent to distributed peer-to-peer booking platforms through its proprietary engine, **ACSE**.

---

## ⚙️ Core Technical Features (ACSE Subsystem)

1. **Exact-Slot Concurrency Protection**: Database-level constraint `UNIQUE(mentor_id, time_slot_start, time_slot_end)` eliminates double-booking race conditions without check-then-act vulnerabilities.
2. **Overlap-Slot Conflict Detection**: Range overlap validation queries executed under serializable transaction isolation or row locking to prevent partial time-slot overlaps.
3. **Automatic Mentor Rerouting**: When a booking collision occurs, the Candidate Ranking Engine automatically selects the next best qualified mentor without forcing manual user intervention.
4. **Atomic Credit Pre-Authorization & Rollback**: Credits move seamlessly from `available_credits` to `reserved_credits` during booking and are restored atomically upon cancellation or allocation failure.
5. **Idempotent Credit Settlement**: Financial ledger postings are guarded by `UNIQUE(transaction_id)` with an insert-first pattern, ensuring network retries never apply double payouts.
6. **Transparent Candidate Ranking**: Heuristic scoring engine evaluating verified skills, reputation score, and verified availability windows.

---

## 🛠️ Technology Stack

- **Frontend**: React 18, Vite, React Router, Redux Toolkit, Tailwind CSS, Lucide Icons, Axios
- **Backend**: Java 17+, Spring Boot 3.x, Spring Security 6, Spring Data JPA, Jakarta Validation
- **Database**: PostgreSQL / H2 relational storage with strict relational constraints and transaction isolation
- **Security**: Stateless JWT Authentication, BCrypt Password Hashing, Role-Based Access Control

---

## 📁 Repository Structure & Documentation

```text
SkillLedger/
├── docs/
│   ├── ARCHITECTURE.md    # Detailed system, database, and ACSE architecture
│   ├── DESIGN.md          # UI/UX design specifications for all 15 screens
│   ├── PRODUCT.md         # Product vision, personas, and scope definition
│   ├── RULES.md           # 24 core engineering rules and standards
│   ├── TASKS.md           # Dependency-aware task tree
│   └── MEMORY.md          # Long-term engineering memory & progress tracking
├── backend/               # Spring Boot 3.x backend application
└── frontend/              # React 18 + Vite + Tailwind CSS frontend application
```

---

## 🚀 Quickstart & Development

### Backend Setup (Spring Boot)
```bash
cd backend
# Set JAVA_HOME to JDK 17+ (e.g. JDK 21)
mvn clean test
mvn spring-boot:run
```

### Frontend Setup (React + Vite)
```bash
cd frontend
npm install
npm run dev
```

---

## 🤝 Sharing with Friends / Multi-User Testing

By default, running locally uses a **per-machine H2 file database** (`backend/data/skilledgerdb`), so each computer has its own separate database.  
If you share this repo via GitHub and want **you and your friend on different computers** to see each other's profiles and book sessions together:

1. Create a free shared PostgreSQL database (e.g., [Neon](https://neon.tech) or [Supabase](https://supabase.com)).
2. Both you and your friend set the **same** database credentials in your `.env` (or environment variables):
   ```env
   DB_URL=jdbc:postgresql://<host>:5432/<dbname>?sslmode=require
   DB_DRIVER=org.postgresql.Driver
   DB_DIALECT=org.hibernate.dialect.PostgreSQLDialect
   DB_USERNAME=<user>
   DB_PASSWORD=<password>
   ```
3. Restart both backends. Also ensure the user has added at least one **Teach** skill in `/onboarding` or `/profile` so they appear in **Explore Mentors**.

---

## 📧 Email Notifications Configuration

SkillLedger sends real transactional emails for booking requests, acceptances, rejections, reschedules, cancellations, completions, and scheduled reminders (24h, 1h, 10m), with database-backed delivery logging (`email_logs`), deduplication, and automatic retries.

Configure **one** of the following in your backend environment (see `.env.example`):

1. **Resend (Recommended)**:
   - Sign up at [resend.com](https://resend.com), verify your sender domain, and create an API key.
   - Set `RESEND_API_KEY=re_...` and `MAIL_FROM=SkillLedger <noreply@yourdomain.com>`.
2. **SMTP (Brevo, Gmail App Password, Mailtrap, etc.)**:
   - Leave `RESEND_API_KEY` empty and set `SMTP_HOST`, `SMTP_PORT` (usually `587`), `SMTP_USER`, `SMTP_PASS`, and `MAIL_FROM`.

---

## 🎥 Live Video Sessions Configuration (Jitsi Meet)

When a mentor accepts a booking, SkillLedger provisions a unique, cryptographically random Jitsi Meet room (`skilledger-<ref>-<token>`). Access is enforced on the backend via `GET /api/sessions/{id}/join` (participant-only + time window `[startTime - 10m, endTime + 15m]`).

- By default, `JITSI_DOMAIN=meet.jit.si` is used with embedded controls (camera, mic, screen share, leave) and an external tab fallback.
- For custom or self-hosted Jitsi, set `JITSI_DOMAIN=your-jitsi-domain.com`.

---

## ⏰ Server-Side Reminder Scheduler

`SessionScheduler` runs every 60 seconds via Spring `@EnableScheduling`:
- Dispatches **24-hour**, **1-hour**, and **10-minute** email + in-app reminders for `CONFIRMED` / `IN_PROGRESS` sessions.
- Persists sent reminders in `session_reminder_logs` (`UNIQUE(session_id, reminder_type)`) so server restarts never lose state or send duplicates.
- Resets reminder logs automatically when a session is rescheduled.
- Expires past-due `PENDING` / `RESCHEDULE_REQUESTED` requests to `EXPIRED`.

---

## 🚀 Production Deployment

1. Provision a PostgreSQL database and set `DB_URL`, `DB_DRIVER=org.postgresql.Driver`, `DB_DIALECT=org.hibernate.dialect.PostgreSQLDialect`, `DB_USERNAME`, `DB_PASSWORD`.
2. Set `JWT_SECRET`, `APP_FRONTEND_URL`, `CORS_ORIGINS`, `SEED_ENABLED=false`, and email credentials (`RESEND_API_KEY` or `SMTP_*`).
3. Build the backend JAR: `mvn -f backend/pom.xml clean package` and run `java -jar backend/target/skilledger-backend-1.0.0-SNAPSHOT.jar`.
4. Build the frontend: `cd frontend && npm run build` and serve `frontend/dist/` behind Nginx/Vercel/Cloudflare with `/api` proxied to the backend (or set `VITE_API_BASE_URL`).

---

## 📄 License & Intellectual Property
Based on the patent specification: *SkillLedger: Computer-Implemented System for Concurrent Session Resource Allocation and Idempotent Credit Settlement (ACSE)*.
