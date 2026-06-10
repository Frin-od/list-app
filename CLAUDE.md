# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A CRM (Customer Relationship Management) system built with Spring Boot 2.7 (backend) and Vue 3 (frontend). Features include customer management, AI-powered tag suggestions, marketing automation, SOP execution, and WeChat Work integration.

## Tech Stack

### Backend
- Spring Boot 2.7.18, Java 17
- Spring Security + JWT (stateless authentication)
- MyBatis Plus 3.5.5
- MySQL 8.0
- Caffeine cache (Redis fallback available)
- WeChat Work SDK (weixin-java-cp 4.6.0)

### Frontend
- Vue 3 + Vite 5
- Element Plus 2.6
- Pinia (state management)
- Tailwind CSS 4.3
- ECharts (charts)

## Port Restrictions (Strict)

- **Frontend**: Must run on port `3001` only
- **Backend**: Must run on port `8081` only
- Do NOT use any other ports for either frontend or backend services

## Hermes Agent Browser Tools

When working with this project, you have access to Hermes Agent's browser automation tools for web testing, scraping, and automation tasks.

### Quick Reference

```python
# Navigate to a URL
browser_navigate(url="https://example.com")

# Get page snapshot (find interactive elements)
browser_snapshot(full=False)  # Compact view
browser_snapshot(full=True)   # Full content

# Interact with elements
browser_click(ref="@e8")           # Click element
browser_type(ref="@e20", text="x") # Type text
browser_press(key="Enter")         # Press key

# Scroll and navigate
browser_scroll(direction="down")   # Scroll page
browser_back()                     # Go back

# Visual verification
browser_vision(question="What's on this page?")  # Screenshot + AI analysis

# Console and debugging
browser_console(expression="document.title")  # Run JavaScript
browser_get_images()                           # List all images
```

### Common Patterns

**Search and extract:**
```python
browser_navigate(url="https://www.google.com")
browser_snapshot()
browser_type(ref="@e20", text="search query")
browser_press(key="Enter")
results = browser_snapshot(full=True)
```

**Login flow:**
```python
browser_navigate(url="https://example.com/login")
browser_snapshot()
browser_type(ref="@e5", text="username")
browser_type(ref="@e7", text="password")
browser_click(ref="@e10")
browser_vision(question="Login successful?")
```

**Verify UI state:**
```python
result = browser_vision(question="Is the form displayed correctly?")
if "error" in result["analysis"].lower():
    print("UI issue detected!")
```

### Important Notes

1. **Element refs are dynamic** - Always call `browser_snapshot()` before interacting
2. **Use `full=True`** when you need to see all content, not just interactive elements
3. **Verify with vision** - Use `browser_vision()` to confirm visual state
4. **Handle loading** - Add `time.sleep()` after navigation if needed
5. **MCP versions timeout** - Use non-MCP tools (browser_navigate, not mcp_hermes_browser_navigate)
6. **UI verification rule** - When testing or verifying UI, ALWAYS use browser tools (browser_vision, browser_snapshot) if available. Visual verification with `browser_vision()` is preferred over code inspection alone for checking UI correctness.
7. **Documentation sync rule** - After completing each new feature, MUST automatically update PROJECT_STATUS.md and TECH_SPEC.md with corresponding sections.
8. **Doc-code conflict rule** - If documentation conflicts with code implementation, prioritize updating documentation and list changes in CHANGELOG.md.

For complete documentation, see: [HERMES_BROWSER_TOOLS_GUIDE.md](docs/HERMES_BROWSER_TOOLS_GUIDE.md)

## Development Commands

### Backend
```bash
cd backend
mvn spring-boot:run          # Start dev server (port 8081 ONLY)
mvn clean package -DskipTests # Build JAR
```

### Frontend
```bash
cd frontend
npm install                   # Install dependencies
npm run dev                   # Dev server (port 3001 ONLY, proxies /api to :8081)
npm run build                 # Build to ../backend/src/main/resources/static
```

### Database
```bash
mysql -u root -p < sql/init.sql
# Apply migrations from sql/migrations/ as needed
```

## Architecture

### Backend Structure
```
backend/src/main/java/com/example/crm/
├── config/          # Security, JWT, CORS, MyBatis Plus, Async config
├── controller/     # REST endpoints under /api/v1/*
├── service/         # Business logic interfaces
│   └── impl/        # Service implementations
├── dao/             # MyBatis Plus mappers
├── entity/          # JPA/MyBatis Plus entities
├── dto/             # Data transfer objects
├── vo/              # View objects
├── common/          # Result wrapper, enums, UserContext
├── exception/       # Global exception handling
└── async/           # Async task definitions
```

### Authentication Flow
1. `JwtAuthenticationFilter` extracts Bearer token from `Authorization` header
2. Token validated by `JwtUtil` (claims: username, role, expiration)
3. `SecurityContextHolder` populated with `UsernamePasswordAuthenticationToken`
4. Excluded paths: `/api/v1/auth/**`, `/api/v1/health`, `/api/v1/wecom/callback`
5. Frontend stores JWT in `localStorage` and sends via `Authorization: Bearer <token>` header

### API Design
- Base path: `/api/v1/`
- Response format: `{ "code": 200, "message": "success", "data": {...} }`
- Error format: `{ "code": 400/401/500, "message": "error text", "data": null }`

### Key Module Responsibilities

| Module | Purpose |
|--------|---------|
| `CustomerController/Service` | Customer CRUD, import/export, tagging |
| `TagController/Service` | Tag lifecycle, customer-tag associations |
| `AiSuggestionController/Service` | AI-powered tag suggestions, approval workflow |
| `MarketingController/Service` | Batch marketing, conversion prediction |
| `SopController/Service` | Standard Operating Procedures, automated follow-ups |
| `ChatRecordController/Service` | WeChat chat history import and management |
| `GraphController/Service` | Customer relationship graph visualization |
| `FollowTaskController/Service` | Scheduled follow-up task management |

### Frontend Structure
```
frontend/src/
├── api/            # Axios API modules
├── components/      # Reusable Vue components
│   ├── ai/         # AI-related components (OpportunityRadarPanel, AiTagModal)
│   ├── charts/     # ECharts wrappers
│   ├── common/     # Layout
│   ├── customer/   # Customer components
│   └── sop/        # SOP components
├── composables/     # Vue composables
├── router/         # Vue Router config with auth guard
├── store/          # Pinia stores (user, auth state)
├── utils/          # Helpers
└── views/          # Page components
```

## Configuration

### application.yml Profiles
- `local` (default): Mock payment enabled, debug logging
- `dev`: Development environment
- `prod`: Production (mock payment disabled)

### Key Config Values
```yaml
server.port: 8081  # Backend ONLY accepts this port
spring.datasource.url: jdbc:mysql://localhost:3306/crm_db
jwt.secret: <256-bit-key>
jwt.expiration-time: 86400000 (24h)
wechat-work: corp-id, secret, agent-id, callback-url
mock-pay.enabled: true (local/dev only)
ai.api-key: <DeepSeek API key>
```

## Database Schema

- Core tables: `customer`, `tag`, `customer_tag`, `user`, `chat_record`
- Feature tables: `ai_suggestion`, `follow_task`, `sop_message_template`, `customer_track`
- Migrations in `sql/migrations/` (numbered 001-015)
- Soft delete: `deleted` column (1=deleted, 0=active)

## Default Accounts

| Role | Username | Password |
|------|----------|----------|
| Admin | admin | 123456 |
| Manager | manager | 123456 |
| Specialist | specialist | 123456 |

## Testing

```bash
cd backend
mvn test                           # Run all tests
mvn test -Dtest=CustomerServiceTest # Run specific test class
```

## UI Design Guidelines (Strict)

**All UI development must strictly follow:** `docs/UI-design.md`

This document defines the "Scandinavian Interior" design system for this project. Key requirements:

### Design Principles
- **Theme**: Scandi/北欧风格 — light wood, soft whites, foggy grays, warm beige accents
- **Palette**: off-white (#F8F7F4), light gray (#E6E5E1), pale beige (#E9DDCE), light oak (#D7C5A3), graphite text (#2E2A26)
- **Feel**: Airy, functional, quietly cozy — no clutter, no heavy gloss

### Component Guidelines
- Cards: `rounded-2xl border border-amber-900/10 bg-white/90 shadow-sm hover:-translate-y-1`
- Buttons: `rounded-full px-5 py-3` with accent fill, gentle hover lift
- Chips: `rounded-full border border-amber-900/20 bg-white/70`
- Inputs: `rounded-xl border border-amber-900/10 bg-white shadow-inner/none`
- Motion: 160–220ms ease-out, minimal translate/opacity

### Accessibility Requirements
- Contrast ratio ≥ 4.5:1 for all text
- Focus rings visible on all interactive elements
- Hit targets ≥ 44px
- Logical tab order

### When Implementing UI
1. Read `docs/UI-design.md` before any frontend work
2. Apply color palette, typography, and spacing from the design doc
3. Use specified Tailwind helper classes
4. Test responsive behavior at mobile/tablet/desktop breakpoints

## Known Patterns

- `UserContext.getCurrentUser()` retrieves authenticated user from SecurityContext
- Async tasks use `@Async` with `CompletableFuture` return types
- AOP-based `TrackAspect` logs customer interactions automatically
- `Result.success(data)` / `Result.error(code, message)` for API responses
