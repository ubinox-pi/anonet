# Deploy the Anonet v2 relay

Each desktop opens an outbound TCP connection to every configured relay. Both need at least one reachable server in common. This works with carrier NAT when the network permits the outbound TLS connection. A mobile hotspot or USB tether is sufficient for the desktop. There is no native Android or iOS app in this build. Both peers must be online at the same time.

## 1. Prepare a host

Use a Linux host with a reachable public address. Point a hostname such as `relay.example.org` to that host. Only publish an IPv6 record if that address actually reaches the service. Allow inbound TCP 443 on the server and its cloud firewall. Keep the clients behind their normal firewalls. The relay speaks binary TLS. An HTTP reverse proxy or a CDN that expects HTTPS requests will break the connection.

Use a certificate for that hostname with a full chain trusted by your clients' Java runtime. In the directory containing your certificate chain and matching key, create a separate directory for only the two relay secrets. The example assumes a Linux Docker host with ordinary UID mapping. Adapt the group permissions to your host if you use rootless containers.

```sh
export ANONET_TLS_DIR=/srv/anonet-tls
sudo install -d -m 0750 -o "$(id -u)" -g 10001 "$ANONET_TLS_DIR"
umask 077
openssl rand -hex 32 > "$ANONET_TLS_DIR/relay-password.txt"
openssl pkcs12 -export -in fullchain.pem -inkey privkey.pem -name anonet \
  -out "$ANONET_TLS_DIR/relay.p12" \
  -passout "file:$ANONET_TLS_DIR/relay-password.txt"
sudo chgrp 10001 "$ANONET_TLS_DIR/relay.p12" "$ANONET_TLS_DIR/relay-password.txt"
chmod 0640 "$ANONET_TLS_DIR/relay.p12" "$ANONET_TLS_DIR/relay-password.txt"
```

Run this once for a new deployment. Keep both files outside the source tree. Use a dedicated service account or group. The container runs as UID and GID 10001 and needs read access. Reserve the external port exclusively for Anonet, or export `ANONET_PUBLIC_PORT=8443` and enter that port on both devices.

## 2. Start the service

With Docker Compose, run from the repository root or from the extracted relay kit. Keep `ANONET_TLS_DIR` exported for the following commands.

```sh
docker compose config -q
docker compose build
docker compose run --rm relay --check
docker compose up -d
docker compose logs --tail=30 relay
```

The check loads the server key and checks the certificate dates. It does not test public reachability or the client trust chain. The service listens on TCP 51822 inside the container. Compose publishes TCP 443 by default. No user identity or download directory is mounted.

Alternatively use the standalone JAR with Java 25 or newer. Build it with `sh scripts/build-relay.sh` from the repository, or use the included JAR in the kit. Run as a dedicated account with read permission on both files.

```sh
export ANONET_KEYSTORE="$ANONET_TLS_DIR/relay.p12"
export ANONET_KEYSTORE_PASSWORD_FILE="$ANONET_TLS_DIR/relay-password.txt"
java -jar anonet-relay.jar --check
java -jar anonet-relay.jar 51822
```

The source build writes `target/anonet-relay.jar`. Adjust the path above when using that build. For a standalone process, expose TCP 51822 and configure that port on both clients, or arrange a TCP port mapping. The server also accepts `ANONET_KEYSTORE_PASSWORD` if no password file is set. On certificate renewal, rebuild the PKCS12 file with the saved password, restore its permissions and restart the relay during a quiet period. Restarting interrupts active transfers.

## 3. Connect the clients

1. Start Anonet v2 on two machines with different identities. Put one on a phone hotspot with Wi-Fi disabled on the phone. Use a separate internet connection for the second machine.
2. Open **Settings → Internet relays** on each desktop. Enter an address such as `relay.example.org:443`, select **Add relay**, then **Save changes**. Look for **Online** next to the shared address in **Diagnostics → Internet relays**. The separate DHT directory is optional.
3. On the receiving desktop choose **Copy ID**. Send the ID privately to the sender. An offline alternative for adding a contact is **My identity → Copy contact card**.
4. On the sender use **Add contact → Find**. Compare the entire fingerprint on both devices over another trusted channel before saving. The eight-character suffix alone cannot establish identity.
5. Drop a file onto **Send**, select the recipient, choose the internet route and confirm. Check the sender, size and destination on the second machine and accept. The recipient has 90 seconds to decide.
6. Verify the received file and sender receipt. Compare `sha256sum` output on both devices. Try a decline, two simultaneous sends and a repeated filename. Disconnect one hotspot during a transfer. After the listener reconnects, retry the failed transfer. A retry starts at the beginning.

## Multiple independent servers

Repeat the deployment on each server with its own reachable hostname, port and certificate. Existing v2 servers need no changes. Use one distinct address per server. The servers do not forward requests between themselves. For example, if Alice uses A and B while Ravi uses B and C, only B can carry their transfer. To survive a server outage, both clients need a second shared, working address.

- **Settings** accepts one address at a time or a comma-separated list. Omitted TLS ports default to 443. Use **Move up** to change priority. **Remove** and **Save changes** disconnect a server. Removing every address turns off internet transfers.
- **Automatic relay selection** tries online servers in list order and then any still connecting. It stops when a server pairs the two devices. Choosing a named server keeps that transfer and its retries on that server. An interrupted file requires a manual retry from the beginning.
- **Diagnostics** shows each listener separately. **Transfers** shows the server that handled a file. **Logs** records connection and fallback events without addresses.
- An older `internetRelay` preference loads as a single entry. With no saved relay preference, `ANONET_RELAY` accepts a comma-separated list. A saved list, including an empty list, takes precedence.
- Every configured server can observe the same public identity, your IP and contact searches. Only add operators you trust.

To test failover, put A and B on both devices, confirm both statuses, stop A before a send and check that **Transfers** shows B. Select A explicitly and verify that this attempt fails while A remains unavailable. Restart A and check that both clients reconnect.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Relay name unavailable | Check the client's DNS, hostname and connectivity. |
| Check TLS certificate | Verify dates, hostname, full chain and trust store. A certificate for a hostname requires using that hostname. |
| Reconnecting | Check TCP reachability, the published port and relay logs. A captive portal, HTTP-only proxy, filtered port or blocked carrier can prevent access. |
| No match or busy | Both clients must share a reachable relay and use distinct profiles. Check their clocks and try the signed public record lookup again. Use a full contact card if a handle is ambiguous. |
| Local works but internet fails | Force the internet route in the confirmation dialog, check the destination's relay status and confirm both devices use v2. |

To check the server from another network, use `openssl s_client -connect relay.example.org:443 -servername relay.example.org -verify_hostname relay.example.org -verify_return_error </dev/null` with the real host. This checks TLS and hostname reachability. Only a completed Anonet transfer exercises the whole service.

## Limits and privacy

The relay forwards live traffic. Client applications verify identity, require approval and check the completed file. The relay can see client addresses, directory lookups, public IDs, timing, traffic volume and which endpoints communicate. It has no file mailbox. The server checks signed listener registrations, caps simultaneous connections at 512 and closes a matched pair after about 150 seconds without traffic. A peer can receive another request while a transfer is active.

This is a shared relay with no operator account system, invitation list or bandwidth billing controls. Anyone who can reach it can try to register and consume bandwidth. Plan monitoring, network access controls, quotas and available bandwidth before exposing it widely. Start with a controlled deployment.

For a development-only test on one computer run `java -jar anonet-relay.jar 51822 --local` and use `tcp://127.0.0.1:51822` from two separate disposable profiles. This mode binds only to IPv4 loopback. It cannot serve a remote phone or laptop.
