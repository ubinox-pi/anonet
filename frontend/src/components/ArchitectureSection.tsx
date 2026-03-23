"use client";

import { motion, useInView } from "framer-motion";
import { useRef, useState } from "react";

const architectureLayers = [
  {
    id: "ui",
    name: "UI Layer",
    color: "#00d4aa",
    description: "JavaFX desktop application with pure programmatic UI (no FXML)",
    components: ["AnonetApplication.java", "FirstRunWizard", "SettingsDialog", "ContactListPanel"],
  },
  {
    id: "services",
    name: "Services Layer",
    color: "#8b5cf6",
    description: "High-level business logic and orchestration",
    components: ["IdentityManager", "FileTransferService", "LanDiscoveryService", "ContactManager"],
  },
  {
    id: "network",
    name: "Network Layer",
    color: "#1e40af",
    description: "P2P connectivity, NAT traversal, and DHT discovery",
    components: ["DhtClient", "NatTraversalService", "LanBroadcaster", "UdpHolePuncher"],
  },
  {
    id: "crypto",
    name: "Crypto Layer",
    color: "#f59e0b",
    description: "All cryptographic operations (GraalVM native-image compatible)",
    components: ["CryptoUtils", "SessionKeyAgreement", "SecureChannel", "HKDF"],
  },
];

const packageStructure = [
  { name: "crypto/", desc: "EC keypairs, AES encryption", files: 3 },
  { name: "crypto/session/", desc: "ECDH, session keys", files: 8 },
  { name: "identity/", desc: "Seed phrase, usernames", files: 8 },
  { name: "lan/", desc: "LAN discovery", files: 6 },
  { name: "dht/", desc: "Kademlia DHT", files: 11 },
  { name: "publicnet/", desc: "NAT traversal", files: 8 },
  { name: "transfer/", desc: "File transfer", files: 10 },
  { name: "relay/", desc: "Relay fallback", files: 4 },
  { name: "onion/", desc: "Onion routing", files: 6 },
  { name: "contacts/", desc: "Contact management", files: 6 },
  { name: "ui/", desc: "JavaFX UI", files: 7 },
];

export default function ArchitectureSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });
  const [activeLayer, setActiveLayer] = useState<string | null>(null);

  return (
    <section id="architecture" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            Architecture
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Clean, Modular{" "}
            <span className="gradient-text">Design</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Built with enterprise-standard patterns, GraalVM native-image compatible,
            and zero external dependencies for cryptography.
          </p>
        </motion.div>

        <div className="grid lg:grid-cols-2 gap-12 items-start">
          <motion.div
            initial={{ opacity: 0, x: -30 }}
            animate={isInView ? { opacity: 1, x: 0 } : {}}
            transition={{ duration: 0.6 }}
          >
            <h3 className="text-xl font-semibold text-white mb-6">System Layers</h3>
            <div className="relative">
              {architectureLayers.map((layer, index) => (
                <motion.div
                  key={layer.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={isInView ? { opacity: 1, x: 0 } : {}}
                  transition={{ delay: index * 0.1 }}
                  className={`relative cursor-pointer mb-3 gradient-border p-5 transition-all duration-300 ${
                    activeLayer === layer.id ? "glow-effect" : ""
                  }`}
                  onMouseEnter={() => setActiveLayer(layer.id)}
                  onMouseLeave={() => setActiveLayer(null)}
                >
                  <div className="flex items-center gap-4">
                    <div
                      className="w-3 h-3 rounded-full"
                      style={{ backgroundColor: layer.color }}
                    />
                    <div className="flex-1">
                      <h4 className="text-white font-semibold">{layer.name}</h4>
                      <p className="text-gray-500 text-sm">{layer.description}</p>
                    </div>
                  </div>

                  <motion.div
                    initial={{ height: 0, opacity: 0 }}
                    animate={{
                      height: activeLayer === layer.id ? "auto" : 0,
                      opacity: activeLayer === layer.id ? 1 : 0,
                    }}
                    transition={{ duration: 0.2 }}
                    className="overflow-hidden"
                  >
                    <div className="flex flex-wrap gap-2 mt-4 pt-4 border-t border-[#1f2937]">
                      {layer.components.map((comp, i) => (
                        <span
                          key={i}
                          className="px-3 py-1 rounded-full text-xs font-mono"
                          style={{
                            backgroundColor: `${layer.color}20`,
                            color: layer.color,
                          }}
                        >
                          {comp}
                        </span>
                      ))}
                    </div>
                  </motion.div>
                </motion.div>
              ))}

              <div className="absolute left-6 top-8 bottom-8 w-px bg-gradient-to-b from-[#00d4aa] via-[#8b5cf6] to-[#f59e0b]" />
            </div>
          </motion.div>

          <motion.div
            initial={{ opacity: 0, x: 30 }}
            animate={isInView ? { opacity: 1, x: 0 } : {}}
            transition={{ duration: 0.6, delay: 0.2 }}
          >
            <h3 className="text-xl font-semibold text-white mb-6">Package Structure</h3>
            <div className="gradient-border p-6 glow-effect">
              <div className="font-mono text-sm">
                <div className="text-gray-500 mb-3">com.anonet.anonetclient/</div>
                {packageStructure.map((pkg, index) => (
                  <motion.div
                    key={pkg.name}
                    initial={{ opacity: 0 }}
                    animate={isInView ? { opacity: 1 } : {}}
                    transition={{ delay: 0.3 + index * 0.03 }}
                    className="flex items-center justify-between py-2 border-b border-[#1f2937]/50 last:border-0 hover:bg-[#1a2332]/50 px-3 -mx-3 rounded transition-colors"
                  >
                    <div className="flex items-center gap-3">
                      <span className="text-[#00d4aa]">├── </span>
                      <span className="text-white">{pkg.name}</span>
                    </div>
                    <div className="flex items-center gap-4">
                      <span className="text-gray-500 text-xs hidden sm:block">{pkg.desc}</span>
                      <span className="text-gray-600 text-xs">{pkg.files} files</span>
                    </div>
                  </motion.div>
                ))}
              </div>

              <div className="mt-6 pt-4 border-t border-[#1f2937] flex items-center justify-between">
                <span className="text-gray-500 text-sm">Total</span>
                <span className="text-[#00d4aa] font-semibold">
                  {packageStructure.reduce((sum, pkg) => sum + pkg.files, 0)}+ Java files
                </span>
              </div>
            </div>

            <motion.div
              initial={{ opacity: 0, y: 20 }}
              animate={isInView ? { opacity: 1, y: 0 } : {}}
              transition={{ delay: 0.6 }}
              className="mt-6 grid grid-cols-2 gap-4"
            >
              <div className="gradient-border p-4 text-center">
                <div className="text-2xl font-bold text-[#00d4aa]">51820</div>
                <div className="text-gray-500 text-sm">UDP Port (Discovery/DHT)</div>
              </div>
              <div className="gradient-border p-4 text-center">
                <div className="text-2xl font-bold text-[#8b5cf6]">51821</div>
                <div className="text-gray-500 text-sm">TCP Port (File Transfer)</div>
              </div>
            </motion.div>
          </motion.div>
        </div>
      </div>
    </section>
  );
}
