# Anonet desktop repair plan

Scope is the Java desktop, discovery and transfer components, headless relay, tests and packaging. Issue numbers refer to the 23 December review.

1. **Recovery and safe storage** (F019–F030, F057). Preserve old profiles, stage and reopen replacements, protect portable backups and check identity continuity after restart.
2. **Delivery** (F031–F042, F073–F090). Consolidate desktop and internet sends around a pinned, consent-based encrypted file stream. Use outbound rendezvous through a deployable relay for carrier NAT. Test collisions, interruptions and concurrent sessions.
3. **Discovery** (F043–F072). Normalize identifiers, enforce freshness and capacity, test endpoint changes, restore contact persistence and make settings effective.
4. **Interface** (F001–F018, F091–F096). Design a transfer-first JavaFX workspace with a consistent stylesheet, verifiable recipient, clear outcomes, accessible controls and a separate diagnostic view. Inspect narrow and regular layouts using synthetic data.
5. **Release** (F097–F102). Compile and test, verify staged artifacts, document changes, deployment and required real-network checks. Record remaining limitations.

## Release criteria

A restored fingerprint survives reopening. A declined request creates no download. A wrong peer gets no file metadata. A successful receive preserves previous files. LAN and relayed downloads match their inputs. A route shown in the UI matches the transport in use. Before distribution, exercise the packaged app on each target platform and two devices behind separate mobile networks.

## Execution record

| Review items | Change delivered | Verification or remaining work |
| --- | --- | --- |
| F001–F018 | Send-first JavaFX layout, separate diagnostics, adaptive navigation, shared light and dark themes, numbered recovery and resizable forms. Settings actions stay visible. | Inspected JavaFX scene snapshots with synthetic data at 1024 × 740 and 600 × 550, plus setup and contact dialogs. Native display, file chooser and keyboard checks remain. |
| F019–F030 | Validate the replacement before writing, preserve existing profiles, verify key continuity and require passwords for new portable backups. Optional local password at creation, restore or from My identity. | Tests cover restart, partial profile, wrong password, incorrect words, existing files and password protection. Previous and legacy key files keep their existing protection. |
| F031–F042 | One authenticated file protocol for local and relayed streams. Check the selected fingerprint before metadata. Request consent, use a private partial file, publish without overwriting, then send a digest receipt. Per-transfer state and cancellation. | In-memory tests cover decline, mismatch, changed digest, empty files, partial cleanup, duplicate names and concurrent transfers. Local broadcast and physical network tests remain. |
| F043–F060 | Canonical IDs and contact cards, exact-key comparison, saved favorites, presence checks, real preferences, explicit route and independent headless hosting. | Tests cover formatted fingerprints, identity links, contact reload, failed saves, Windows-style paths and removing relay settings. The QR prototype is archived. |
| F061–F072 | Signed announcements, endpoint-specific requests, publication acknowledgments, bounded storage, IPv6 node lists, refreshed endpoints and distance ordering. | Unit tests exercise addresses, capacity and closest peers. Multi-host discovery under load still needs testing. |
| F073–F084, F089–F090 | Shared streaming file implementation, single UDP reader, ordered fragment acknowledgments and reassembly. Replaced the unpaired v1 relay with per-transfer connections and a dedicated TLS service. | Tests include a deliberately lost UDP acknowledgment, sizes 0, 1024, 1025, 65536 and 65537, and concurrent in-memory relay pairings. TCP, TLS and UDP loopback tests are included for CI. |
| F085–F088 | Corrected cell size and payload length handling. Retired the incompatible onion servers and inferred relay counts from the product. | The codec round trip passes. A complete anonymous multi-hop service is **not implemented**. A transfer uses direct LAN or one self-hosted relay chosen from an ordered list. |
| F091–F096 | Startup checks guard networking. Bounded, filtered diagnostics, session history, retries and separate views, profile handling and connection management. | Packaged startup check passed. The Logs screen and filtered export use fixed descriptions and exclude raw log messages. |
| F097–F102 | Aligned dependencies, removed duplicate packaging and the placeholder Android entry point, staged release inputs, enabled release tests and built a dedicated JDK-only server. | Built the Linux x64 app image and relay JAR, checked both and validated Compose. Windows, macOS and container runtime remain unverified. |

## Local verification

- Compiled 100 main and 22 test sources using JDK 25. Ran 105 JUnit Jupiter tests in 20 classes with no failures or skips. Direct compilation and the Jupiter engine were used because Maven's offline cache lacks compiler plugin dependencies.
- All four additional integration tests, including the two-server TLS test, reached a socket operation denied by the execution environment. Run `sh scripts/test-network.sh` on an unrestricted host. The Java CI and Linux release jobs include these tests.
- Verified encrypted delivery across partially overlapping relay lists using in-memory streams, including a separate TLS check with a disposable certificate. Tests cover priority, pinned sends, unavailable hosts, disjoint lists, listener shutdown and migration. Verified relay key loading with a disposable PKCS12 certificate and rejected an incorrect password. Verified that the standalone service requires only the Java base module. The Docker Compose configuration validates. The server has not been deployed.
- The JavaFX previews use simulated contacts, logs and transfer states. Checked the relay settings, diagnostics and logs in both themes, including adding, reordering, removing and validating server addresses, plus log pause, resume and filtering. Rendering used a headless test platform. No personal identity or transfer data was used.
- See [RELAY.md](RELAY.md) for server preparation and the remaining mobile-network acceptance test. Anonet v2 requires both desktops to run compatible software and share at least one reachable relay for internet transfers.
