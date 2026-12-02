# Manual Installation & Environment Guide — RestoOS

**Document Status:** `ACTION REQUIRED` *(Environment actions only; 0 failed skill downloads)*  
**Last Updated:** 2026-12-02  

---

## 1. Global Skill Downloads
**No manual skill installation is required.** All 16 global skills and 10 project-local skills were verified and installed cleanly.

## 2. Required Owner Environment Actions Before `IMP-1.1`
1. **Start Docker Desktop:**
   - Currently `docker info` fails to connect (`npipe:////./pipe/dockerDesktopLinuxEngine`). Launch **Docker Desktop** and wait until the engine is running before starting `IMP-1.1` (required for `compose.yaml` PostgreSQL 16 and Testcontainers).
2. **Verify / Prioritise Java 21 on System `PATH` (Recommended):**
   - `JAVA_HOME` is correctly set to `C:\Program Files\Java\jdk-21`, but `C:\Redhat.OpenJDk.11\java-11\java-1.8.0-openjdk-1.8.0.392-1.b08.redhat.windows.x86_64\bin` currently appears ahead of JDK 21 on `PATH`.
   - Move `%JAVA_HOME%\bin` (or `C:\Program Files\Java\jdk-21\bin`) above the RedHat JDK 1.8 entry in Windows Environment Variables → `Path`, then open a new terminal and verify:
     ```powershell
     java -version
     javac -version
     ```
3. **Reload / Start a New Antigravity Session:**
   - Allows Antigravity to discover the 16 newly installed global skills and 10 `.agents/skills/restoos-*` workspace skills.
4. **Deferred (`IMP-2.x` Browser Testing Only — Do Not Run Now):**
   - When browser E2E testing begins later, `playwright-cli` runtime can be installed if needed (or Antigravity's built-in `browser` subagent can be used).

