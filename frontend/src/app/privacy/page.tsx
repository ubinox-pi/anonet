import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Privacy Policy | ANONET",
  description: "Privacy policy for the ANONET desktop application and project website.",
};

export default function PrivacyPage() {
  return (
    <main className="min-h-screen px-4 py-24">
      <div className="max-w-4xl mx-auto">
        <Link
          href="/"
          className="inline-flex items-center text-sm text-[#00d4aa] hover:underline mb-8"
        >
          {"<-"} Back to home
        </Link>

        <div className="gradient-border p-8 md:p-12">
          <p className="text-sm uppercase tracking-[0.24em] text-[#00d4aa] mb-4">
            Legal
          </p>
          <h1 className="text-4xl md:text-5xl font-bold text-white mb-4">
            Privacy Policy
          </h1>
          <p className="text-gray-400 mb-10">
            Last updated: April 5, 2026
          </p>

          <div className="space-y-8 text-gray-300 leading-8">
            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Summary</h2>
              <p>
                ANONET is built to minimize centralized data collection. The desktop
                application does not require an account and is designed to keep
                identity secrets under the user&apos;s control.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Local Data</h2>
              <p>
                By default, ANONET stores application data under
                <span className="text-[#00d4aa]"> ~/.anonet/</span>, including identity
                keys, seed-hash metadata, settings, contacts, known peer records,
                cached DHT bootstrap nodes, and downloaded files.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Network Data</h2>
              <p>
                Depending on the feature in use, ANONET may send LAN discovery
                messages, DHT announcements, encrypted file-transfer traffic, NAT
                traversal traffic, and relay traffic when direct peer-to-peer
                connection fails.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">What ANONET Avoids</h2>
              <p>
                The desktop application is intended not to require accounts, not to
                depend on central file storage for peer-to-peer transfer, and not to
                include centralized telemetry by default.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Privacy Limits</h2>
              <p>
                Privacy is improved, not absolute. Direct peers may learn your network
                address unless you use onion routing. Relay nodes and network observers
                may still see metadata such as timing or connection addresses, and DHT
                announcements intentionally publish limited reachability information so
                the network can function.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Seed Phrase Safety</h2>
              <p>
                Your seed phrase is sensitive secret material. Anyone who gets it can
                recover your identity. Protect it like a private key.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Website and Hosting</h2>
              <p>
                This repository also contains a website frontend. If the site is
                deployed using third-party hosting, CDN, analytics, or monitoring
                providers, those providers may collect data under their own policies.
              </p>
            </section>
          </div>
        </div>
      </div>
    </main>
  );
}
