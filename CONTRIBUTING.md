# Contributing to ANONET

ANONET welcomes outside contributions, including first-time open-source contributions. Small, focused pull requests are the easiest to review and merge.

## Before You Start

- Source headers reference a custom non-commercial, attribution, share-alike license.
- The repository now includes a matching root `LICENSE` file.
- Because commercial use is prohibited, this is source-available rather than OSI-open-source.

## Good Contribution Areas

- Improve `README.md`, onboarding docs, or architecture docs.
- Add or strengthen JUnit coverage for crypto, DHT, serialization, or network edge cases.
- Improve JavaFX UX in contacts, logs, settings, or transfer history.
- Harden NAT traversal, relay fallback, or DHT bootstrap behavior.
- Improve the `frontend/` landing page, content, or download/release wiring.
- Add repository health tooling such as CI, issue templates, or release workflows.

## Local Setup

### Java Desktop App

```powershell
.\mvnw.cmd javafx:run
```

### Java Tests

```powershell
.\mvnw.cmd test
```

### Java Package Build

```powershell
.\mvnw.cmd package
```

### Frontend

```powershell
cd frontend
npm install
npm run dev
```

### Headless Node via Docker

```powershell
# Prepare the two TLS files and ANONET_TLS_DIR as described in RELAY.md.
docker compose build
docker compose run --rm relay --check
docker compose up -d
```

## Codebase Map

- `src/main/java/com/anonet/anonetclient/ui`
  JavaFX application, setup wizard, settings, logs, contacts, history.
- `src/main/java/com/anonet/anonetclient/identity`
  Seed phrases, identity persistence, backup/restore, usernames, contact IDs.
- `src/main/java/com/anonet/anonetclient/crypto`
  Core cryptographic helpers.
- `src/main/java/com/anonet/anonetclient/crypto/session`
  Session establishment, authenticated key agreement, secure channels.
- `src/main/java/com/anonet/anonetclient/lan`
  Broadcast-based local peer discovery.
- `src/main/java/com/anonet/anonetclient/transfer`
  Encrypted TCP file transfer and peer trust helpers.
- `src/main/java/com/anonet/anonetclient/dht`
  Routing tables, peer announcements, lookup and bootstrap logic.
- `src/main/java/com/anonet/anonetclient/publicnet`
  NAT traversal, STUN-like discovery, reliable UDP, public transfer components.
- `src/main/java/com/anonet/anonetclient/relay`
  Relay protocol, client/server implementation, headless relay node.
- `src/main/java/com/anonet/anonetclient/onion`
  Experimental cell codecs. No active onion service.
- `frontend/`
  Next.js landing page and download site.

## Development Expectations

- Keep changes focused. Avoid mixing docs, frontend, and core networking work in one PR unless they are tightly related.
- Preserve protocol compatibility unless the PR clearly documents a protocol change.
- Add or update tests when changing crypto, parsing, DHT, serialization, or rate limiting behavior.
- Prefer improving existing architecture rather than introducing parallel patterns.
- Keep JavaFX UI work consistent with the current programmatic UI style. The project does not use FXML.
- Be careful with files under `~/.anonet/`; the app relies on them for identity, settings, contacts, and cached peer data.

## Pull Request Checklist

- Use a short descriptive branch name.
- Explain what changed and why.
- List the packages or areas affected.
- Include manual verification steps.
- Include screenshots if you changed desktop UI or frontend visuals.
- Mention protocol, port, persistence-format, or compatibility impacts explicitly.
- Keep the PR small enough that a maintainer can review it in one pass.

## First PR Suggestions

- Add missing documentation for a single package.
- Expand unit tests for `dht`, `identity`, or `crypto/session`.
- Improve error messages and user-facing copy in dialogs.
- Wire contributor-facing repo files such as issue templates, labels, or CI configuration.
- Clean up packaging and release instructions in the docs.

## Communication

- Open an issue or discussion before large refactors.
- If behavior is ambiguous, document the current behavior from code before changing it.
- If you find a security-sensitive issue, report it privately to the maintainer instead of opening a public exploit-style issue.

## Invitation

If you want to help shape ANONET, you are invited to contribute. Documentation fixes, tests, bug reports, protocol hardening, UI polish, and onboarding improvements are all useful contributions.
