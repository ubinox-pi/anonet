"use client";

import { motion } from "framer-motion";
import { Github, Linkedin, Mail, Heart, Globe } from "lucide-react";
import Image from "next/image";

type FooterLink = {
  label: string;
  href: string;
  external?: boolean;
};

export default function Footer() {
  const footerLinks: Record<string, FooterLink[]> = {
    Product: [
      { label: "Features", href: "#features" },
      { label: "Security", href: "#security" },
      { label: "Architecture", href: "#architecture" },
      { label: "Download", href: "#download" },
    ],
    Resources: [
      { label: "Documentation", href: "https://github.com/ubinox-pi/anonet#readme", external: true },
      { label: "FAQ", href: "#faq" },
      { label: "GitHub", href: "https://github.com/ubinox-pi/anonet", external: true },
      { label: "Releases", href: "https://github.com/ubinox-pi/anonet/releases", external: true },
    ],
    Legal: [
      { label: "Privacy Policy", href: "/privacy" },
      { label: "Terms of Service", href: "/terms" },
      { label: "License", href: "https://github.com/ubinox-pi/anonet/blob/main/LICENSE", external: true },
    ],
  };

  return (
    <footer className="border-t border-[#1f2937] bg-[#0a0a0a]/80">
      <div className="max-w-7xl mx-auto px-4 py-16">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-8 mb-12">
          <div className="col-span-2 md:col-span-1">
            <motion.div
              className="flex items-center gap-3 mb-4"
              whileHover={{ scale: 1.02 }}
            >
              <div className="relative">
                <Image
                  src="/anonet-64.png"
                  alt="ANONET Logo"
                  width={32}
                  height={32}
                  className="w-8 h-8"
                />
                <div className="absolute inset-0 blur-lg bg-[#00d4aa]/30" />
              </div>
              <span className="text-2xl font-bold gradient-text">ANONET</span>
            </motion.div>

            <p className="text-gray-500 text-sm mb-6 max-w-xs">
              Anonymous peer-to-peer encrypted file transfer.
              Share files securely with no servers required.
            </p>

            <div className="flex items-center gap-4">
              <motion.a
                href="https://github.com/ubinox-pi/anonet"
                target="_blank"
                rel="noopener noreferrer"
                className="p-2 rounded-lg bg-[#111827] text-gray-400 hover:text-[#00d4aa] transition-colors"
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <Github className="w-5 h-5" />
              </motion.a>
              <motion.a
                href="https://www.linkedin.com/in/ramjeeprasad/"
                target="_blank"
                rel="noopener noreferrer"
                className="p-2 rounded-lg bg-[#111827] text-gray-400 hover:text-[#00d4aa] transition-colors"
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <Linkedin className="w-5 h-5" />
              </motion.a>
              <motion.a
                href="https://ramjeeprasad.online"
                target="_blank"
                rel="noopener noreferrer"
                className="p-2 rounded-lg bg-[#111827] text-gray-400 hover:text-[#00d4aa] transition-colors"
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <Globe className="w-5 h-5" />
              </motion.a>
              <motion.a
                href="mailto:kushwaha8227865178@gmail.com"
                className="p-2 rounded-lg bg-[#111827] text-gray-400 hover:text-[#00d4aa] transition-colors"
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <Mail className="w-5 h-5" />
              </motion.a>
            </div>
          </div>

          {Object.entries(footerLinks).map(([category, links]) => (
            <div key={category}>
              <h4 className="text-white font-semibold mb-4">{category}</h4>
              <ul className="space-y-3">
                {links.map((link) => (
                  <li key={link.label}>
                    <a
                      href={link.href}
                      target={link.external ? "_blank" : undefined}
                      rel={link.external ? "noopener noreferrer" : undefined}
                      className="text-gray-500 hover:text-[#00d4aa] transition-colors text-sm"
                    >
                      {link.label}
                    </a>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>

        <div className="border-t border-[#1f2937] pt-8">
          <div className="flex flex-col md:flex-row items-center justify-between gap-4">
            <div className="flex items-center gap-2 text-gray-500 text-sm">
              <span>(c) 2026 ANONET. Made with</span>
              <Heart className="w-4 h-4 text-red-500 fill-red-500" />
              <span>by</span>
              <a
                href="https://ramjeeprasad.online"
                target="_blank"
                rel="noopener noreferrer"
                className="text-[#00d4aa] hover:underline"
              >
                Ramjee Prasad
              </a>
            </div>

            <div className="flex items-center gap-3 text-gray-500 text-sm">
              <span>Source Available</span>
              <span className="hidden sm:block">|</span>
              <span className="hidden sm:block">Community Source License</span>
            </div>
          </div>
        </div>
      </div>

      <div className="h-1 bg-linear-to-r from-[#00d4aa] via-[#8b5cf6] to-[#1e40af]" />
    </footer>
  );
}
