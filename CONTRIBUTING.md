# HyperFactions Contributing Guide

## 🎉 Thank You for Contributing!

We love your passion for improving HyperFactions! Please take a few minutes to read through these guidelines to make the contribution process smooth and enjoyable.

---

## 📋 Code of Conduct

Be respectful and considerate of others. Harassment, bigotry, or exclusionary behavior will not be tolerated.

---

## 🌿 Getting Started

### 1. Fork the Repository
```bash
git fork https://github.com/lotusfx-lab/HyperFactions.git
```

### 2. Clone Your Fork
```bash
git clone https://github.com/YOUR-USERNAME/HyperFactions.git
cd HyperFactions
```

### 3. Set Up Development Environment
```bash
# Install Gradle if not already installed
# See: https://gradle.org/install/

# Build the project to verify your environment
./gradlew build

# Run tests to ensure everything works
./gradlew test
```

### 4. Create a Branch
```bash
git checkout -b feature/your-feature-name
# Or for fixes:
git checkout -b fix/bug-description
```

---

## 🛠️ Development Guidelines

### Code Standards
- All core modules must compile with `./gradlew :core:compileJava` using Java 8 target
- Follow existing code patterns and naming conventions
- Add meaningful JavaDoc comments for public APIs
- Add unit tests for new services and functionality
- Keep the API backward-compatible where possible

### Git Commit Guidelines
```
# Format: <type>: <description>

# Types:
- feat:     New feature
- fix:      Bug fix
- docs:     Documentation changes
- style:    Code style/formatting
- refactor: Code refactoring
- test:     Adding tests
- chore:    Routine tasks

# Example:
feat: add new quest: "Miner" with diamond mining objective
fix: fix claim protection edge case at world border
docs: update README with Fabric build instructions
```

### Commit Message Format
```
<type>: <description>

# Optional:
# - body: longer description
# - footer: breaking changes or issue references
```

---

## 📦 Adding New Features

### Adding a New Command
1. Add the command entry in `core/src/main/resources/config.yml` under `permissions:` or `action-map:`
2. Add handler in `core/src/main/java/.../command/CommandServiceImpl.java`
3. Add YAML override in `core/src/main/resources/commands.yml` (optional)
4. Test with `./gradlew :core:test`

### Adding a New Quest
1. Add quest definition in `core/src/main/resources/quests.yml`
2. Ensure quest objectives and rewards are properly defined
3. Test quest start/progress/claim flow
4. Add translation if needed (see Languages section)

### Adding a New Upgrade
1. Add upgrade definition in `core/src/main/resources/upgrades.yml`
2. Ensure base cost, cost multiplier, and effects are properly set
3. Test purchase flow with economy
4. Add translation if needed

### Adding a New Language
1. Create file: `api/src/main/resources/languages/<code>.yml`
2. Translate all keys from the English default
3. Add the language code to `Settings.java` if needed
4. Test with `/lang <code>` in-game

---

## 🐛 Bug Reports

### Before Submitting
- Search existing issues to avoid duplicates
- Ensure you're on the latest version
- Include server version and Java version
- Include step-by-step reproduction steps

### Bug Report Template
```markdown
**Describe the bug**
A clear and concise description of what the bug is.

**Server Version**
e.g., Spigot 1.20.1

**Plugin Version**
e.g., v2.0.0

**Steps to Reproduce**
1. Do this
2. Do that
3. Observe error

**Expected Behavior**
What should happen instead

**Logs/Console Output**
Paste relevant log output (use pastebin if long)
```

---

## 🚀 Pull Request Process

### 1. Update Documentation
- Update README.md if API changes
- Update CHANGELOG.md (if applicable)
- Add/Update language files if new strings introduced

### 2. Ensure Tests Pass
```bash
./gradlew test
# All tests must pass before PR submission
```

### 3. Build Verification
```bash
./gradlew build
# All modules must build successfully
```

### 4. PR Template
Use the default PR template provided by GitHub. Include:
- Description of changes
- Reason for changes
- Testing performed
- Screenshots (if UI changes)

### 5. Maintainer Review
- Wait for maintainer feedback
- Address any requested changes
- Once approved, PR will be merged

---

## 📬 Communication Channels

- **GitHub Discussions**: General questions, ideas, help
- **GitHub Issues**: Bug reports, feature requests
- **GitHub Projects**: Project board and kanban
- **Email**: For private/secure communication

---

## 🙏 Recognizing Contributors

All contributors will be recognized in:
- **README.md** - Contributors section
- **CHANGELOG.md** - Per-release credits
- **GitHub**: Authorship is tracked automatically
- **Discord/Server**: If applicable, role or tag

---

## 🚫 Things to Avoid

- ❌ Breaking changes without deprecation period
- ❌ Hardcoding values that should be configurable
- ❌ Comments in `dev.hyperfactions` package (now `me.lotusfx.hyperfactions`)
- ❌ Skipping tests for new features
- ❌ Large commits without logical grouping
- ❌ Ignoring Java 8 bytecode compatibility

---

## ✅ Pre-Submission Checklist

- [ ] Code compiles: `./gradlew build`
- [ ] Tests pass: `./gradlew test`
- [ ] JavaDoc exists for all public API methods
- [ ] No `dev.hyperfactions` references remain (package renamed)
- [ ] Documentation updated (README, if needed)
- [ ] Test coverage maintained/improved
- [ ] Follow existing code patterns
- [ ] Commit messages follow format
- [ ] Branch named appropriately (`feature/...` or `fix/...`)
```

---

## 🙏 Thank You!

Thank you for contributing to HyperFactions! Your help makes this plugin better for everyone. 🎉
