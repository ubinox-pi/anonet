import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Terms of Use | ANONET",
  description: "Terms of use for the ANONET project and desktop application.",
};

export default function TermsPage() {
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
            Terms of Use
          </h1>
          <p className="text-gray-400 mb-10">
            Last updated: April 5, 2026
          </p>

          <div className="space-y-8 text-gray-300 leading-8">
            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">License Scope</h2>
              <p>
                ANONET is distributed under a community source license that permits
                personal, educational, research, evaluation, and other non-commercial
                use. Commercial use is not permitted without separate written
                permission.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">No Warranty</h2>
              <p>
                The project is provided on an &quot;as is&quot; basis without warranty or
                guarantee of fitness, security, availability, or suitability for any
                particular use.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Acceptable Use</h2>
              <p>
                ANONET is intended for legitimate privacy, security, collaboration, and
                research use. Users are responsible for complying with applicable laws,
                regulations, and policies in their jurisdiction.
              </p>
            </section>

            <section>
              <h2 className="text-2xl font-semibold text-white mb-3">Responsibility</h2>
              <p>
                Users are responsible for protecting their devices, seed phrases,
                backups, and any content they choose to transfer through the software.
              </p>
            </section>
          </div>
        </div>
      </div>
    </main>
  );
}
