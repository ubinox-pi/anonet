"use client";

import { motion, useInView, AnimatePresence } from "framer-motion";
import { useRef, useState, useEffect } from "react";
import { Download, Github, ArrowRight, Sparkles, ChevronDown, Monitor, Apple, Terminal } from "lucide-react";
import Image from "next/image";

type Platform = {
  id: string;
  name: string;
  icon: typeof Monitor;
  version: string;
  size: string;
  downloadUrl: string;
  category: "windows" | "macos" | "linux";
};

const platforms: Platform[] = [
  {
    id: "windows",
    name: "Windows",
    icon: Monitor,
    version: "1.0.0",
    size: "45 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-windows.exe",
    category: "windows",
  },
  {
    id: "macos",
    name: "macOS",
    icon: Apple,
    version: "1.0.0",
    size: "42 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-macos.dmg",
    category: "macos",
  },
  {
    id: "ubuntu",
    name: "Ubuntu",
    icon: Terminal,
    version: "1.0.0",
    size: "40 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-ubuntu.deb",
    category: "linux",
  },
  {
    id: "debian",
    name: "Debian",
    icon: Terminal,
    version: "1.0.0",
    size: "40 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-debian.deb",
    category: "linux",
  },
  {
    id: "fedora",
    name: "Fedora",
    icon: Terminal,
    version: "1.0.0",
    size: "41 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-fedora.rpm",
    category: "linux",
  },
  {
    id: "redhat",
    name: "Red Hat",
    icon: Terminal,
    version: "1.0.0",
    size: "41 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-redhat.rpm",
    category: "linux",
  },
  {
    id: "arch",
    name: "Arch Linux",
    icon: Terminal,
    version: "1.0.0",
    size: "38 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-arch.pkg.tar.zst",
    category: "linux",
  },
  {
    id: "kali",
    name: "Kali Linux",
    icon: Terminal,
    version: "1.0.0",
    size: "40 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-kali.deb",
    category: "linux",
  },
  {
    id: "mint",
    name: "Linux Mint",
    icon: Terminal,
    version: "1.0.0",
    size: "40 MB",
    downloadUrl: "https://github.com/ubinox-pi/anonet/releases/latest/download/anonet-mint.deb",
    category: "linux",
  },
];

function detectOS(): string {
  if (typeof window === "undefined") return "windows";

  const userAgent = window.navigator.userAgent.toLowerCase();
  const platform = window.navigator.platform?.toLowerCase() || "";

  if (platform.includes("mac") || userAgent.includes("mac")) {
    return "macos";
  }
  if (platform.includes("win") || userAgent.includes("win")) {
    return "windows";
  }
  if (userAgent.includes("ubuntu")) return "ubuntu";
  if (userAgent.includes("fedora")) return "fedora";
  if (userAgent.includes("arch")) return "arch";
  if (userAgent.includes("debian")) return "debian";
  if (userAgent.includes("mint")) return "mint";
  if (userAgent.includes("kali")) return "kali";
  if (userAgent.includes("red hat") || userAgent.includes("redhat")) return "redhat";
  if (platform.includes("linux") || userAgent.includes("linux")) {
    return "ubuntu";
  }

  return "windows";
}

export default function DownloadSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });
  const [detectedOS, setDetectedOS] = useState<string>("windows");
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const dropdownRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setDetectedOS(detectOS());
  }, []);

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setIsDropdownOpen(false);
      }
    }
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const primaryPlatform = platforms.find(p => p.id === detectedOS) || platforms[0];
  const otherPlatforms = platforms.filter(p => p.id !== detectedOS);

  return (
    <section id="download" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="absolute inset-0 overflow-hidden pointer-events-none">
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[800px] h-[800px] bg-[#00d4aa]/5 rounded-full blur-3xl" />
      </div>

      <div className="max-w-4xl mx-auto relative z-10">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-12"
        >
          <motion.div
            initial={{ scale: 0 }}
            animate={isInView ? { scale: 1 } : {}}
            transition={{ type: "spring", stiffness: 200, delay: 0.2 }}
            className="inline-flex items-center justify-center w-20 h-20 rounded-2xl bg-gradient-to-br from-[#00d4aa]/20 to-[#00b394]/20 mb-6 glow-effect-strong"
          >
            <Image
              src="/anonet-128.png"
              alt="ANONET Logo"
              width={48}
              height={48}
              className="w-12 h-12"
            />
          </motion.div>

          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Ready to Go{" "}
            <span className="gradient-text">Anonymous?</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto mb-4">
            Download ANONET and start sharing files with military-grade encryption.
            No account required, no servers involved.
          </p>
          <div className="flex items-center justify-center gap-2 text-[#00d4aa]">
            <Sparkles className="w-4 h-4" />
            <span className="text-sm">Free & Open Source</span>
            <Sparkles className="w-4 h-4" />
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6, delay: 0.2 }}
          className="gradient-border p-8 mb-8"
        >
          <div className="flex flex-col md:flex-row items-center justify-between gap-6">
            <div className="flex items-center gap-4">
              <div className="w-16 h-16 rounded-xl bg-gradient-to-br from-[#00d4aa]/20 to-[#00b394]/20 flex items-center justify-center">
                <primaryPlatform.icon className="w-8 h-8 text-[#00d4aa]" />
              </div>
              <div className="text-left">
                <div className="flex items-center gap-2">
                  <h3 className="text-2xl font-bold text-white">{primaryPlatform.name}</h3>
                  <span className="px-2 py-0.5 bg-[#00d4aa]/20 text-[#00d4aa] text-xs rounded-full">Detected</span>
                </div>
                <p className="text-gray-400 text-sm">
                  Version {primaryPlatform.version} • {primaryPlatform.size}
                </p>
              </div>
            </div>

            <div className="flex flex-col sm:flex-row items-center gap-3">
              <motion.a
                href={primaryPlatform.downloadUrl}
                className="flex items-center gap-2 px-8 py-4 bg-gradient-to-r from-[#00d4aa] to-[#00b394] text-black font-semibold rounded-full hover:shadow-lg hover:shadow-[#00d4aa]/25 transition-all"
                whileHover={{ scale: 1.03 }}
                whileTap={{ scale: 0.97 }}
              >
                <Download className="w-5 h-5" />
                Download for {primaryPlatform.name}
              </motion.a>

              <div className="relative" ref={dropdownRef}>
                <motion.button
                  onClick={() => setIsDropdownOpen(!isDropdownOpen)}
                  className="flex items-center gap-2 px-4 py-4 border border-[#1f2937] text-gray-300 font-medium rounded-full hover:bg-[#111827] transition-all"
                  whileHover={{ scale: 1.03 }}
                  whileTap={{ scale: 0.97 }}
                >
                  Other Platforms
                  <ChevronDown className={`w-4 h-4 transition-transform ${isDropdownOpen ? "rotate-180" : ""}`} />
                </motion.button>

                <AnimatePresence>
                  {isDropdownOpen && (
                    <motion.div
                      initial={{ opacity: 0, y: -10, scale: 0.95 }}
                      animate={{ opacity: 1, y: 0, scale: 1 }}
                      exit={{ opacity: 0, y: -10, scale: 0.95 }}
                      transition={{ duration: 0.2 }}
                      className="absolute right-0 mt-2 w-64 bg-[#0a0a0a] border border-[#1f2937] rounded-xl shadow-2xl shadow-black/50 overflow-hidden z-50"
                    >
                      <div className="p-2 max-h-80 overflow-y-auto">
                        {otherPlatforms.map((platform) => (
                          <a
                            key={platform.id}
                            href={platform.downloadUrl}
                            className="flex items-center gap-3 px-4 py-3 hover:bg-[#111827] rounded-lg transition-colors group"
                            onClick={() => setIsDropdownOpen(false)}
                          >
                            <platform.icon className="w-5 h-5 text-gray-400 group-hover:text-[#00d4aa] transition-colors" />
                            <div className="flex-1">
                              <p className="text-white text-sm font-medium">{platform.name}</p>
                              <p className="text-gray-500 text-xs">{platform.size}</p>
                            </div>
                            <Download className="w-4 h-4 text-gray-500 group-hover:text-[#00d4aa] transition-colors" />
                          </a>
                        ))}
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            </div>
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6, delay: 0.3 }}
          className="grid grid-cols-3 md:grid-cols-9 gap-4 mb-12"
        >
          {platforms.map((platform, index) => (
            <motion.a
              key={platform.id}
              href={platform.downloadUrl}
              initial={{ opacity: 0, scale: 0.8 }}
              animate={isInView ? { opacity: 1, scale: 1 } : {}}
              transition={{ delay: 0.4 + index * 0.05 }}
              className={`flex flex-col items-center gap-2 p-3 rounded-xl border transition-all hover:scale-105 ${
                platform.id === detectedOS
                  ? "border-[#00d4aa] bg-[#00d4aa]/10"
                  : "border-[#1f2937] hover:border-[#00d4aa]/50 hover:bg-[#111827]"
              }`}
              title={`Download for ${platform.name}`}
            >
              <platform.icon className={`w-6 h-6 ${platform.id === detectedOS ? "text-[#00d4aa]" : "text-gray-400"}`} />
              <span className={`text-xs text-center ${platform.id === detectedOS ? "text-[#00d4aa]" : "text-gray-500"}`}>
                {platform.name.split(" ")[0]}
              </span>
            </motion.a>
          ))}
        </motion.div>

        <motion.div
          initial={{ opacity: 0 }}
          animate={isInView ? { opacity: 1 } : {}}
          transition={{ delay: 0.6 }}
          className="flex flex-col sm:flex-row items-center justify-center gap-6"
        >
          <motion.a
            href="https://github.com/ubinox-pi/anonet"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-3 px-6 py-3 border border-[#1f2937] rounded-full text-gray-300 hover:text-white hover:border-[#00d4aa] transition-all"
            whileHover={{ scale: 1.03 }}
            whileTap={{ scale: 0.97 }}
          >
            <Github className="w-5 h-5" />
            View Source Code
            <ArrowRight className="w-4 h-4" />
          </motion.a>

          <a
            href="#features"
            className="text-gray-500 hover:text-[#00d4aa] transition-colors"
          >
            Learn more about features →
          </a>
        </motion.div>
      </div>
    </section>
  );
}
