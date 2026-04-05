# ANONET Privacy Policy

Last updated: April 5, 2026

## Summary

ANONET is designed to minimize centralized data collection. The desktop application does not require an account, does not depend on a central cloud storage provider for file transfer, and is intended to keep identity secrets under the user's control.

## What the Desktop Application Stores Locally

By default, ANONET stores application data under `~/.anonet/`, including:

- local identity keys
- seed-hash metadata used for identity recovery validation
- settings
- contacts
- known peer records
- cached DHT bootstrap nodes
- downloaded files

This data is stored on the local machine controlled by the user.

## What ANONET Sends Over the Network

Depending on the feature in use, ANONET may send:

- LAN discovery messages containing your fingerprint and optional DHT port
- DHT peer announcements containing your username, fingerprint, public key, timestamp, and port candidates
- encrypted file transfer traffic
- NAT traversal traffic used to discover external address mappings and attempt peer-to-peer connectivity
- relay traffic when direct peer-to-peer connection fails

## What ANONET Does Not Intend To Do

The desktop application is designed not to:

- require user accounts
- require central file storage for peer-to-peer file transfer
- embed advertising networks
- embed centralized telemetry by default

## Important Privacy Limits

ANONET improves privacy, but privacy is not absolute.

- If you connect directly to another peer without onion routing, the peer may be able to learn your network address.
- Relay nodes and network observers may still see connection metadata such as timing, IP addresses, or relay usage, even when payload content is encrypted.
- DHT announcements are part of peer discovery and intentionally publish limited identity and reachability information needed for the network to function.
- Anyone with access to your device or your `~/.anonet/` directory may access locally stored application data.
- Anyone who obtains your seed phrase can recover your identity.

## Seed Phrases and Backups

Your seed phrase is sensitive secret material. You are responsible for protecting it.

- Do not share it.
- Do not post it online.
- Prefer offline or otherwise secure backup storage.

## Website and Repository

This repository also contains a website frontend. If you deploy that site using third-party hosting, CDN, analytics, or monitoring providers, those providers may collect data under their own policies. This privacy policy describes the ANONET project and application behavior from the repository as provided, not every third-party hosting environment.

## Open Source Status

The repository source is available for review and contribution, but the current license prohibits commercial use. That makes the project source-available rather than OSI-open-source.

## Changes

This policy may change as the project evolves. Material updates should be reflected in this file and, when appropriate, in the website privacy page.
