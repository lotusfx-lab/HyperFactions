# HyperFactions Agent Configuration

This file documents the available AI agents/models that can continue work on HyperFactions when the current context reaches usage limits.

## 🤖 Available Agents

### Primary Agent (Current)
- **Model**: Nemotron 3.5 Lightning Free
- **Session**: ses_current
- **Capabilities**: Full code generation, debugging, documentation, repository management
- **Status**: Active

### Backup Agents (On Capacity Limit)

#### Agent 1: Code Specialist
- **Trigger**: When current model hits token/usage limits
- **Purpose**: Continue code generation, fix compilation errors, implement new features
- **Key Capabilities**:
  - Java 8 bytecode compilation fixes
  - Gradle build configuration
  - API/service method implementation
  - Reflection/adapter patterns for platform compatibility
- **Usage**: Uncomment in workflow or request manually

#### Agent 2: Documentation Writer
- **Trigger**: When documentation tasks accumulate
- **Purpose**: Generate README, CONTRIBUTING, wikis, forum posts
- **Key Capabilities**:
  - Markdown formatting
  - Forum-ready content (Spigot/Modrinth/BuiltByBit)
  - JavaDoc generation
  - CHANGELOG creation
- **Usage**: Request when documentation tasks pile up

#### Agent 3: Test Engineer
- **Trigger**: When test coverage needs expansion
- **Purpose**: Write unit tests, integration tests, MockBukkit tests
- **Key Capabilities**:
  - JUnit 5 test generation
  - MockBukkit test scenarios
  - Storage integration test patterns
  - Test coverage analysis
- **Usage**: Request when test tasks accumulate

#### Agent 4: Documentation & Forum Specialist
- **Trigger**: When forum-ready content needed
- **Purpose**: Create Hangar/Spigot/Modrinth profiles, marketing content
- **Key Capabilities**:
  - Forum post formatting
  - Feature highlight extraction
  - Screenshot description generation
  - SEO-friendly content
- **Usage**: Request when forum submission needed

---

## 🔄 Agent Handoff Protocol

### When to Switch Agents
1. **Token Limit Reached**: Current agent reports "Free usage limit reached"
2. **Task Accumulation**: Too many pending tasks of same type
3. **Specialization Needed**: Different skill set required
4. **Time Constraints**: Current agent approaching timeout

### Handoff Procedure
1. Current agent provides summary of state and progress
2. New agent is invoked with `@agent` reference
3. Summary of context is preserved in session
4. New agent continues from where previous left off

### Context Preservation
- Always reference the session ID: `ses_XXXXXXX`
- Maintain list of completed/pending tasks
- Keep track of compilation status
- Note which modules need attention

---

## 📋 Current Project Status (As of Latest Agent)

### Completed Modules
- ✅ `:api` - 39 model classes, 15 storage contracts
- ✅ `:core` - 16 service implementations, Java 8 compatible
- ✅ `:storage` - JDBC module, 9/9 integration tests passing
- ✅ `:platform-bukkit` - Spigot 1.8.8 adapter
- ✅ `:platform-fabric` - Fabric API adapter
- ✅ Package rename: `dev.hyperfactions` → `me.lotusfx.hyperfactions`
- ✅ GitHub repository setup with full structure

### Pending Tasks (Agent-Handoff Ready)
- 🟡 16/20 language files completed (4/20 done)
- 🟡 GitHub Actions CI/CD pipeline configured
- 🟡 CONTRIBUTING.md created
- 🟡 README.md comprehensive documentation
- 🟡 GitHub Actions workflow CI/CD
- 🟡 JavaDoc generation for API
- 🟡 Forum profile content (Hangar/Spigot/Modrinth/BuiltByBit)
- 🟡 MockBukkit integration tests
- 🟡 Full CHANGELOG generation

### Known Limitations
- Paper 26.3 requires JDK 25 (separate build)
- Forge/NeoForge require versioned builds
- Snapshot APIs may churn

### Ready-to-Work Issues
1. Add remaining 16 language files
2. Generate full JavaDoc for API package
3. Create forum submission content
4. Expand test coverage
5. Create CHANGELOG from commit history

---

## 📞 How to Request Agent Assistance

To request agent help, simply state:
- "Continue with [task type]"
- Reference the session if needed
- Specify priority level

The system will automatically switch to the appropriate agent or provide guidance on next steps.

---

## 📁 Related Files
- `.github/workflows/ci.yml` - CI/CD pipeline configuration
- `.github/AGENTS.md` - This file (agent guidelines)
- `CODE_OF_CONDUCT.md` - Code of conduct (if added)
- `CHANGELOG.md` - Release notes (generated automatically or manually)
- `docs/` - Architecture and roadmap documentation
