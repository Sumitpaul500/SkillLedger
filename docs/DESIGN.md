# SkillLedger — Design System & Visual Architecture

## 1. Design System Philosophy

SkillLedger's visual design is built around **human-centered community learning aesthetics** rather than generic AI dark-only glowing dashboards.

Key UI principles:
- **Clean Structural Hierarchy**: Distinct cards, typography scale, clear action buttons.
- **Dual Light Mode & Dark Mode Support**: Centralized CSS Custom Variables (`--bg-main`, `--bg-card`, `--border-color`, `--text-main`, `--primary-accent`).
- **14 Skill Category Filters**: Literature, Technology, Business, Design, Languages, Science, Mathematics, Music, Sports & Wellness, Finance, Marketing, Photography, Communication, Programming.
- **Skill Level Badges**: Clear proficiency badges (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`) integrated into mentor cards and profile onboarding.

---

## 2. Color Tokens

| Semantic Token | Light Mode Value | Dark Mode Value | Usage |
| :--- | :--- | :--- | :--- |
| `--bg-main` | `#f8fafc` (Slate 50) | `#090d16` (Deep Slate) | Global App Background |
| `--bg-card` | `#ffffff` (White) | `#1f2937` (Gray 800) | Surface Cards & Panels |
| `--border-color` | `#e2e8f0` (Slate 200) | `#374151` (Gray 700) | Component Borders |
| `--text-main` | `#0f172a` (Slate 900) | `#f9fafb` (Gray 50) | Primary Headlines & Labels |
| `--text-muted` | `#64748b` (Slate 500) | `#9ca3af` (Gray 400) | Subtitles & Timestamps |
| `--primary-accent` | `#4f46e5` (Indigo 600) | `#6366f1` (Indigo 500) | Primary Action Buttons & Active Tabs |
| `--emerald-accent` | `#059669` (Emerald 600) | `#10b981` (Emerald 500) | Credit Balances & Completed States |
| `--amber-accent` | `#d97706` (Amber 600) | `#f59e0b` (Amber 500) | Pending Request Badges & Escrow |

---

## 3. Core Component Designs

### 3.1 Mentor Discovery Cards (`Explore.jsx`)
- Avatar initial badge + Full Name + Headline.
- ACSE Score badge (`85.0 - 100.0 pts`).
- Category badge + Teaching skills list with explicit **Skill Level** (`Java • EXPERT`, `Creative Writing • ADVANCED`).
- Rating average + Total reviews count.
- Hourly credit rate (`1 Credit / hr`).
- **[Send Session Request]** action button.

### 3.2 Request & Session Management (`Sessions.jsx`)
- **Learner View**: Tabs for `ALL`, `PENDING`, `CONFIRMED`, `SETTLED`, `REJECTED`, `CANCELLED`.
- **Mentor View (Incoming Requests)**: Pending requests display learner notes and offer one-click **[Accept & Lock Slot (ACSE)]** and **[Decline Request]** buttons with optional response messages.
- **Dual Cancellation**: Both Learner and Mentor can cancel confirmed sessions, triggering an immediate credit refund and alert toast.

### 3.3 Skill Onboarding (`Onboarding.jsx`)
- Post-signup multi-skill selection form.
- Allows configuring skills to **Teach** and skills to **Learn** with category and proficiency level selection.
