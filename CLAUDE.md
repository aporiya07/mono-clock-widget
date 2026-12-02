# CLAUDE.md

Instructions for Claude Code in this repository. The full project guide, covering architecture,
commands and gotchas, is in AGENTS.md and is imported here:

@AGENTS.md

## Claude-specific notes

- After any visual change, build, install on the connected phone, take a screenshot and look at
  it before reporting. Describe what changed in plain words.
- Changes are usually small visual tweaks (colour, size, position, font weight). Change the
  relevant constant in `ClockWidgetProvider.java` rather than restructuring the drawing code.
- If `gradlew` can't download Gradle (offline or sandboxed), use a locally cached Gradle 8.14
  distribution from `~/.gradle/wrapper/dists/` instead.
- Don't commit `local.properties`, build output or APKs. `.gitignore` covers them.
