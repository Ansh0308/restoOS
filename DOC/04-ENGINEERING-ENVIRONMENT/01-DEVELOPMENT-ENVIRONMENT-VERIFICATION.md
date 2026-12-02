# Development Environment Verification — RestoOS

**Document Status:** `VERIFIED` *(Observed command output on 2026-12-02)*  
**Last Updated:** 2026-12-02  

---

## 1. Observed Local Environment

| Tool | Command Run | Observed Result | Readiness |
|---|---|---|---|
| **Java (`JAVA_HOME`)** | `$env:JAVA_HOME` | `C:\Program Files\Java\jdk-21` (`C:\Program Files\Java\jdk-21\bin\java.exe` exists) | **JDK 21 Present** |
| **Active `java` / `javac` on PATH** | `java -version`, `javac -version`, `where.exe java` | **`openjdk version "1.8.0_392"`** (`C:\Redhat.OpenJDk.11\java-11\java-1.8.0-openjdk-1.8.0.392-1.b08.redhat.windows.x86_64\bin\java.exe` appears **ahead** of JDK 21 on PATH) | **ACTION NEEDED** (`mvnw` uses `JAVA_HOME`, but PATH should still put `%JAVA_HOME%\bin` first) |
| **Docker & Compose** | `docker --version`, `docker compose version` | `Docker version 29.7.2`, `Docker Compose version v5.5.0` | **CLI Installed** |
| **Docker Engine Daemon** | `docker info --format '{{.ServerVersion}}'` | `failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine` | **Daemon Stopped** *(Start Docker Desktop before `IMP-1.1`)* |
| **Git** | `git --version` | `git version 2.46.2.windows.1` | **Ready** |
| **Python** | `python --version` | `Python 3.14.3` | **Ready** (supports `ui-ux-pro-max`) |
| **Node.js** | `node --version` | `v24.14.0` | **Ready** (supports `playwright-cli` if enabled later) |
| **Global Maven** | `mvn --version` | Not installed globally | **Expected** — RestoOS will use **Maven Wrapper (`mvnw` / `mvnw.cmd`)** in `IMP-1.1` |

## 2. Owner Environment Actions Before `IMP-1.1`
1. **Start Docker Desktop** so Testcontainers (`postgres:16-alpine`) and `compose.yaml` can run.
2. **Optional / Recommended:** Move `C:\Program Files\Java\jdk-21\bin` above `C:\Redhat.OpenJDk.11\...` in Windows System `PATH` so `java -version` also reports Java 21 in all shells.

