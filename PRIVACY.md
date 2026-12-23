# Anonet desktop and relay privacy

Updated 23 December 2026.

## Data on this computer

Anonet keeps settings, contact records, peer sightings and identity files under `~/.anonet`. The download folder is configurable. Transfer history is in memory for this session. The Logs view shows approved event descriptions, time, severity and component from a bounded in-memory session log. It omits raw exception messages, addresses, names, file paths, keys and fingerprints. Clipboard copies and exported files contain the displayed event information, which can reveal when transfers took place. An exported file remains where you save it.

A device password protects the active identity file when set. If you leave the password fields blank, the local profile contains the material needed for automatic unlock. Anyone able to copy that profile could use it. A device password does not encrypt contacts, preferences, downloads, previous identities or legacy key files. Protect your OS account, backups and storage.

The 12 recovery words can reproduce the identity. Keep them private. New portable backups encrypt the words and identity information with a separate password. Original v1 backup files contain recovery words in readable form and should be protected as carefully as the words. Protecting a new copy leaves older copies unchanged.

## Network visibility

- Nearby discovery broadcasts a signed handle, fingerprint, public key, available ports and timestamp. Other devices on the local network can associate these with a network address. A direct transfer reveals peer network addresses.
- The optional distributed directory shares signed discovery information with peers. Disabling publication cannot remove copies already received by someone else.
- Anonet registers the same public identity with every configured relay. Contact and presence searches can send the queried ID or fingerprint to each service. Automatic selection can try several relays before a transfer starts. Selecting a specific server limits that send to one relay. The other listeners stay connected. Operators can see source IP addresses, identity lookups and pairings, time and volume. A self-hosted operator controls the server and its logs. The supplied service forwards encrypted streams and does not provide a file mailbox.
- The transfer protocol exchanges public identity and temporary handshake data before sending encrypted file metadata. The recipient sees the sender fingerprint, filename and size before deciding. File bytes follow approval. A completed receipt refers to the transferred bytes. It offers no guarantee about the safety of a file's contents.

Verify the entire fingerprint with the other person. Contact cards contain public data and may be copied by anyone you send them to. Anonet does not promise anonymity.

## Scope

The desktop and relay do not require a central user account. Third-party hosting providers, network operators, the separate project website and repository hosts may apply their own data policies. The project is source-available under the non-commercial terms in [LICENSE](LICENSE).
