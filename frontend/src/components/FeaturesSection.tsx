"use client";

import { motion, useInView } from "framer-motion";
import { useRef } from "react";
import {
  Shield,
  Lock,
  Eye,
  Zap,
  Globe,
  Key,
  RefreshCw,
  Wifi,
  FileKey,
  QrCode,
  Network,
  Users,
} from "lucide-react";

const features = [
  {
    icon: Lock,
    title: "End-to-End Encryption",
    description: "AES-256-GCM encryption ensures only you and the recipient can access shared files.",
    gradient: "from-[#00d4aa] to-[#00b394]",
  },
  {
    icon: Eye,
    title: "Complete Anonymity",
    description: "Optional onion routing with 3-hop circuits hides your identity from everyone.",
    gradient: "from-[#8b5cf6] to-[#7c3aed]",
  },
  {
    icon: Globe,
    title: "Serverless Design",
    description: "No central server. Pure P2P via Kademlia DHT for decentralized discovery.",
    gradient: "from-[#1e40af] to-[#1d4ed8]",
  },
  {
    icon: Key,
    title: "BIP39 Seed Recovery",
    description: "12-word seed phrase lets you recover your identity on any device.",
    gradient: "from-[#f59e0b] to-[#d97706]",
  },
  {
    icon: RefreshCw,
    title: "Forward Secrecy",
    description: "Ephemeral keys per session ensure past messages stay secure if keys are compromised.",
    gradient: "from-[#ec4899] to-[#db2777]",
  },
  {
    icon: Wifi,
    title: "NAT Traversal",
    description: "STUN + UDP hole punching enables connections even behind strict firewalls.",
    gradient: "from-[#06b6d4] to-[#0891b2]",
  },
  {
    icon: Zap,
    title: "LAN Discovery",
    description: "Automatically finds peers on your local network for blazing-fast transfers.",
    gradient: "from-[#84cc16] to-[#65a30d]",
  },
  {
    icon: FileKey,
    title: "Replay Protection",
    description: "Sequence-based nonces prevent attackers from reusing captured packets.",
    gradient: "from-[#f43f5e] to-[#e11d48]",
  },
  {
    icon: QrCode,
    title: "Easy Sharing",
    description: "QR codes, deep links, and ANONET IDs make adding contacts effortless.",
    gradient: "from-[#a855f7] to-[#9333ea]",
  },
  {
    icon: Network,
    title: "Relay Fallback",
    description: "When direct connection fails, encrypted relay nodes bridge the gap.",
    gradient: "from-[#14b8a6] to-[#0d9488]",
  },
  {
    icon: Shield,
    title: "Identity Verification",
    description: "Fingerprint-based verification ensures you're talking to the right person.",
    gradient: "from-[#f97316] to-[#ea580c]",
  },
  {
    icon: Users,
    title: "Contact Management",
    description: "Save contacts, track online status, and organize with favorites.",
    gradient: "from-[#6366f1] to-[#4f46e5]",
  },
];

export default function FeaturesSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });

  return (
    <section id="features" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            Features
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Everything You Need for{" "}
            <span className="gradient-text">Secure Sharing</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Built with security-first principles, ANONET provides military-grade
            encryption and privacy features in an easy-to-use package.
          </p>
        </motion.div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
          {features.map((feature, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 30 }}
              animate={isInView ? { opacity: 1, y: 0 } : {}}
              transition={{ duration: 0.5, delay: index * 0.05 }}
              className="group relative"
            >
              <div className="gradient-border p-6 h-full hover:bg-[#1a2332] transition-colors duration-300">
                <div
                  className={`inline-flex items-center justify-center w-12 h-12 rounded-xl bg-gradient-to-br ${feature.gradient} mb-4 group-hover:scale-110 transition-transform duration-300`}
                >
                  <feature.icon className="w-6 h-6 text-white" />
                </div>
                <h3 className="text-lg font-semibold text-white mb-2 group-hover:text-[#00d4aa] transition-colors">
                  {feature.title}
                </h3>
                <p className="text-gray-400 text-sm leading-relaxed">
                  {feature.description}
                </p>
              </div>
            </motion.div>
          ))}
        </div>
      </div>
    </section>
  );
}
