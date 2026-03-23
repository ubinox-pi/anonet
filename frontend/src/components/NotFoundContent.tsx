"use client";

import Link from "next/link";
import Image from "next/image";

export default function NotFoundContent() {
  return (
    <div className="min-h-screen flex items-center justify-center px-4 relative overflow-hidden animated-gradient-bg">
      <div className="absolute inset-0 grid-pattern opacity-30" />
      <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-[#00d4aa]/10 rounded-full blur-3xl" />
      <div className="absolute bottom-1/4 right-1/4 w-96 h-96 bg-[#8b5cf6]/10 rounded-full blur-3xl" />

      <div className="relative z-10 text-center max-w-2xl mx-auto">
        <div className="inline-flex items-center justify-center w-24 h-24 rounded-2xl bg-gradient-to-br from-[#00d4aa]/20 to-[#8b5cf6]/20 mb-8 border border-[#1f2937]">
          <Image
            src="/anonet-128.png"
            alt="ANONET Logo"
            width={48}
            height={48}
            className="w-12 h-12"
          />
        </div>

        <h1 className="text-8xl md:text-9xl font-bold mb-4">
          <span className="gradient-text">404</span>
        </h1>

        <h2 className="text-2xl md:text-3xl font-semibold text-white mb-4">
          Page Not Found
        </h2>

        <p className="text-gray-400 text-lg mb-8 max-w-md mx-auto">
          The page you&apos;re looking for doesn&apos;t exist or has been moved.
        </p>

        <div className="flex flex-col sm:flex-row gap-4 justify-center items-center">
          <Link
            href="/"
            className="flex items-center gap-2 px-6 py-3 bg-gradient-to-r from-[#00d4aa] to-[#00b394] text-black font-semibold rounded-full hover:shadow-lg hover:shadow-[#00d4aa]/25 transition-all hover:scale-105"
          >
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>
              <polyline points="9 22 9 12 15 12 15 22"/>
            </svg>
            Back to Home
          </Link>

          <Link
            href="/#features"
            className="flex items-center gap-2 px-6 py-3 border border-[#1f2937] text-gray-300 font-semibold rounded-full hover:bg-[#111827] transition-all hover:scale-105"
          >
            Explore Features
          </Link>
        </div>

        <div className="mt-12 pt-8 border-t border-[#1f2937]">
          <p className="text-gray-600 text-sm">
            Lost? You can always{" "}
            <Link href="/" className="text-[#00d4aa] hover:underline">
              go back
            </Link>{" "}
            or check out our{" "}
            <Link href="/#faq" className="text-[#00d4aa] hover:underline">
              FAQ
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
