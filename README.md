# Anonet

Anonet is a JavaFX desktop app for sending a file to another person on your local network or over a self-hosted internet relay. A transfer starts with a verified peer identity, requires the recipient's approval and finishes with a receipt for the checked file.

**Use v2 on both desktops and the relay.** The wire protocol changed. Existing recovery words and original key files are supported. Keep your original profile and 12 recovery words safe before migrating. See [REPAIR-PLAN.md](REPAIR-PLAN.md) for the changes and verification status.

## Run the desktop

On Linux x64, launch `dist/Anonet/bin/Anonet` if you have the local app image. It includes a Java runtime. For a source checkout use a graphical desktop, JDK 25 and the Maven wrapper. On Windows use `mvnw.cmd` in place of `sh mvnw`.

```sh
sh mvnw test
sh mvnw javafx:run
```

For a platform-specific runnable JAR use `sh mvnw clean package`. Run the shaded `target/anonet-client-*.jar` with Java 25. The `--check` option runs startup checks without opening a GUI. The initial Maven build needs access to the repositories for missing dependencies.

## Send your first file

1. Choose a display name, write down the 12 words in order and confirm the requested words. Set a device password to require it at startup. **Restore existing identity** accepts words or a backup.
2. For LAN, open Anonet on the other device on the same network. For different networks, deploy a [self-hosted relay](RELAY.md) and add at least one shared address under **Settings → Internet relays** on both desktops.
3. Add your recipient using their full ID or contact card. Compare the entire fingerprint over an independent channel. A name is a label.
4. Drop a file onto **Send** or use **Browse files**. Check the person and the displayed route. On the other desktop accept or decline the request.
5. **Transfers** shows progress, receipt, failure reason, cancel and retry. Existing files keep their names. A repeated download gets a numbered suffix. **Diagnostics** shows the local listener, each relay connection and the directory state.

## Use several relay servers

Choose **Settings → Internet relays**, enter a hostname and port and click **Add relay**. You can also paste a comma-separated list. Choose **Move up** to change priority or **Remove** to drop an address. Click **Save changes**. Removing all addresses switches off internet transfers. An existing single address becomes the first entry.

The client listens on all configured relays at once. **Automatic relay selection** tries online servers in order until one connects to the recipient. Selecting a particular server restricts that send and its retries to that server. **Transfers** shows the server used. A disconnected transfer needs a fresh retry. Each relay receives your public identity and can see address lookups.

## View logs in the app

Choose **Logs** in the sidebar or **Diagnostics → View logs**. Recent events appear first and include the local time, severity, component and a description. **Pause** freezes the view while new events continue to arrive. **Resume** catches up. Search by message or component and filter by Info, Warnings or Errors.

**Copy** copies selected rows or all filtered results if nothing is selected. **Export** writes the filtered snapshot to a text file. **Clear** asks before removing the session log, including hidden entries. The log is kept in memory until exit. Messages use fixed descriptions so personal identifiers, file paths and network addresses stay out of copied and exported results.

## Network behavior

| Function | Default | Notes |
| --- | --- | --- |
| Nearby detection | UDP 51820–51829 | Signed local broadcasts. Guest Wi-Fi isolation can block discovery. |
| Local transfer | TCP 51821–51826 | Discovery advertises the bound port. |
| Optional peer directory | UDP starting at 51840 | Signed presence records help locate identities. A directory record alone does not guarantee a reachable file route. |
| Internet transfer | Outbound TLS on the configured port | Both clients need at least one shared, reachable relay. No public relay ships by default. |

There is no automatic switch to a different transport. The confirmation dialog shows which route will be used. Anonet supports mobile data through a tethered desktop or mobile hotspot when the carrier allows the outbound connection. Anonet has no native phone client, offline delivery or automatic resumption of interrupted files.

## Local data and recovery

The default profile is `~/.anonet`. **My identity** contains the full fingerprint, contact card, password option, backup and restore. New portable backups require the matching recovery words and a separate password. Original unprotected backup files can be read for migration. Leave their password blank. Confirm the resulting identity before replacing an active profile.

The profile keeps a previously replaced v2 identity as `identity-previous.json`. Original legacy keys are left in place. The optional password protects the active identity only. See [PRIVACY.md](PRIVACY.md) for details before sharing a device or moving files.

## Build and test

```sh
sh mvnw -B test
sh scripts/test-network.sh
sh scripts/build-relay.sh
```

The first command runs the JUnit regression suite including the in-memory relay and datagram tests. The network script requires a host that allows loopback sockets. It uses a disposable certificate for TLS and a temporary trust store. The relay script builds `target/anonet-relay.jar` with the JDK alone. See [RELAY.md](RELAY.md) for Docker Compose, standalone deployment and the two-network acceptance test.

Production transfers share one protocol in `transfer`. JavaFX views live in `ui`, and `desktop.css` defines both themes. The relay runs as a separate service. The datagram transport and cell codecs remain experimental. Superseded server and QR prototypes are kept outside the build in `archive`. Anonet makes no anonymity claim.

Read [CONTRIBUTING.md](CONTRIBUTING.md) before submitting changes. The [license](LICENSE) requires attribution and share-alike terms and prohibits commercial use.
