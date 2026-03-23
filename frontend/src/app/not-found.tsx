import Link from "next/link";
export default function NotFound() {
  return (
    <div className="min-h-screen flex items-center justify-center px-4 relative overflow-hidden">
      <div className="absolute inset-0 bg-[#0a0a0a]" />
      <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-[#00d4aa]/10 rounded-full blur-3xl" />
      <div className="absolute bottom-1/4 right-1/4 w-96 h-96 bg-[#8b5cf6]/10 rounded-full blur-3xl" />
      <div className="relative z-10 text-center max-w-2xl mx-auto">
        <div className="inline-flex items-center justify-center w-24 h-24 rounded-2xl bg-gradient-to-br from-[#00d4aa]/20 to-[#8b5cf6]/20 mb-8 border border-[#1f2937]">
          <svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#00d4aa" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/>
          </svg>
        </div>
        <h1 className="text-8xl md:text-9xl font-bold mb-4 bg-gradient-to-r from-[#00d4aa] via-[#8b5cf6] to-[#1e40af] bg-clip-text text-transparent">
          404
        </h1>
        <h2 className="text-2xl md:text-3xl font-semibold text-white mb-4">
          Page Not Found
        </h2>
        <p className="text-gray-400 text-lg mb-8 max-w-md mx-auto">
          The page you are looking for does not exist or has been moved.
        </p>
        <div className="flex flex-col sm:flex-row gap-4 justify-center items-center">
          <Link
            href="/"
            className="flex items-center gap-2 px-6 py-3 bg-gradient-to-r from-[#00d4aa] to-[#00b394] text-black font-semibold rounded-full transition-all hover:scale-105"
          >
            Back to Home
          </Link>
          <Link
            href="/#features"
            className="flex items-center gap-2 px-6 py-3 border border-[#1f2937] text-gray-300 font-semibold rounded-full transition-all hover:scale-105 hover:bg-[#111827]"
          >
            Explore Features
          </Link>
        </div>
      </div>
    </div>
  );
}
