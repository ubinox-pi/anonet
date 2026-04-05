# ANONET

ANONET is a Java/JavaFX desktop application for encrypted peer-to-peer file transfer. The repository also includes a headless relay/onion node entry point and a Next.js marketing site for downloads and project presentation.

Community contributions are welcome. If you want to help, start with `CONTRIBUTING.md`.

> Important licensing note
>
> This repository now includes a root `LICENSE` file aligned with the existing non-commercial, attribution, share-alike headers. That means the project is source-available, but it is still not OSI-open-source because commercial use remains prohibited.

## What This Repository Contains

- A Java 25 desktop client built with JavaFX and programmatic UI construction.
- A decentralized identity system based on deterministic EC keys and 12-word seed phrases.
- LAN peer discovery and encrypted TCP file transfer.
- DHT-based username announcements and peer lookup.
- NAT detection and UDP hole punching infrastructure.
- Relay fallback and onion relay primitives for harder network environments.
- Contact storage, trust-on-first-use peer memory, transfer history, and in-app log viewing.
- A Next.js 16 frontend with animated landing-page sections and download CTAs.

## Current Feature Snapshot

- Identity creation, seed phrase recovery, fingerprint display, and backup/restore flows.
- Contact management with username-based lookup and local persistence.
- LAN discovery on UDP broadcast plus encrypted file transfer on TCP.
- DHT discovery and announcement flow for `username#DISCRIMINATOR` identities.
- Optional relay node mode and onion relay mode exposed through desktop settings.
- Public-network connection classes exist in `publicnet/`, but the desktop UX is still most clearly centered around LAN transfer, DHT lookup, contacts, and node/relay monitoring.

## Architecture Overview

| Area | Purpose |
| --- | --- |
| `com.anonet.anonetclient.ui` | JavaFX desktop UI, setup wizard, settings, logs, contacts, transfer history |
| `com.anonet.anonetclient.identity` | Seed phrases, deterministic identities, backup/restore, QR generation, usernames |
| `com.anonet.anonetclient.crypto` | Base cryptographic helpers |
| `com.anonet.anonetclient.crypto.session` | ECDH session setup, HKDF, secure channels, authenticated ephemeral keys |
| `com.anonet.anonetclient.lan` | LAN peer broadcast/listen/orchestration |
| `com.anonet.anonetclient.transfer` | Encrypted TCP file transfer, handshake helpers, known peer trust store |
| `com.anonet.anonetclient.dht` | Kademlia-style routing, announcements, bootstrap discovery, lookup logic |
| `com.anonet.anonetclient.publicnet` | STUN-like discovery, NAT traversal, reliable UDP, public transfer components |
| `com.anonet.anonetclient.relay` | Relay protocol, relay node, relay client, public relay manager, headless node main |
| `com.anonet.anonetclient.onion` | Onion cells, circuit building, relay hops, onion relay server |
| `com.anonet.anonetclient.contacts` | Contact model, verification, import/export, JSON persistence |
| `com.anonet.anonetclient.logging` | In-memory log storage, export, filtering, UI integration |

## Repository Layout

```text
anonet-client/
+-- src/main/java/            # Desktop app, networking stack, protocols, crypto
+-- src/test/java/            # JUnit 5 tests
+-- src/main/resources/       # App icons
+-- frontend/                 # Next.js landing site
+-- Dockerfile                # Headless relay/onion node container
+-- pom.xml                   # Maven build for the Java client/node
+-- mvnw / mvnw.cmd           # Maven wrapper
`-- CONTRIBUTING.md           # Contribution guide
```

## Entry Points

- Desktop client: `com.anonet.anonetclient.Launcher`
- JavaFX application class: `com.anonet.anonetclient.ui.AnonetApplication`
- Headless relay/onion node: `com.anonet.anonetclient.relay.RelayServerMain`
- Frontend homepage: `frontend/src/app/page.tsx`

## Local Development

### Requirements

- JDK 25
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- Node.js and npm for the frontend
- Docker if you want to run the headless node container

### Run the Desktop Client

```powershell
.\mvnw.cmd javafx:run
```

### Run the Java Tests

```powershell
.\mvnw.cmd test
```

### Build the Java Artifact

```powershell
.\mvnw.cmd package
```

### Run the Frontend

```powershell
cd frontend
npm install
npm run dev
```

### Build the Headless Node Container

```powershell
docker build -t anonet-node .
docker run --rm -p 51821:51821 -p 51822:51822 -p 51823:51823 anonet-node
```

## Runtime Data

By default the desktop app writes runtime data under `~/.anonet/`, including:

- identity keys and seed-hash metadata
- contacts
- settings
- known peer fingerprints
- downloaded files
- cached DHT bootstrap nodes

## Network Ports

| Port | Protocol | Purpose |
| --- | --- | --- |
| `51819` | UDP | LAN DHT bootstrap discovery |
| `51820` | UDP | LAN discovery and default DHT node port |
| `51821` | TCP | Encrypted file transfer receiver |
| `51821` | UDP | Default local NAT traversal socket |
| `51822` | TCP | Relay protocol |
| `51823` | TCP | Onion relay |

## Test Coverage Snapshot

The repository currently includes:

- `94` production Java source files under `src/main/java`
- `10` test classes under `src/test/java`
- `66` JUnit tests covering crypto utilities, session channels, deterministic identity, seed phrases, DHT structures, rate limiting, and transfer metadata

## Frontend Notes

The `frontend/` directory is a standalone Next.js landing page with:

- animated hero, features, FAQ, architecture, and download sections
- platform-specific download buttons
- repository/source links
- Tailwind CSS v4 and Framer Motion-based styling

## Contributing

ANONET is at a good stage for outside help, especially in:

- documentation cleanup and onboarding
- test coverage expansion
- DHT and public-network reliability
- JavaFX UX polish
- frontend/content improvements
- packaging, CI, and release automation

If you want to contribute, read `CONTRIBUTING.md` first. First-time contributors are welcome.
