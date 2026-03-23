"use client";

import { motion, useInView } from "framer-motion";
import { useRef } from "react";
import { Shield, Lock, Key, Eye, Server, CheckCircle2 } from "lucide-react";

const securityLayers = [
  {
    icon: Key,
    title: "Identity Layer",
    subtitle: "EC P-256 Cryptography",
    items: [
      { label: "Algorithm", value: "Elliptic Curve P-256 (secp256r1)" },
      { label: "Key Size", value: "256 bits (128-bit security)" },
      { label: "Storage", value: "PKCS#8 (private), X.509 (public)" },
      { label: "Fingerprint", value: "SHA-256 hash of public key" },
    ],
    color: "#00d4aa",
  },
  {
    icon: Lock,
    title: "Session Layer",
    subtitle: "ECDH + AES-256-GCM",
    items: [
      { label: "Key Exchange", value: "Ephemeral ECDH (forward secrecy)" },
      { label: "Key Derivation", value: "HKDF-SHA256 (64 bytes)" },
      { label: "Encryption", value: "AES-256-GCM with 128-bit tag" },
      { label: "Nonce", value: "96-bit (base XOR sequence)" },
    ],
    color: "#8b5cf6",
  },
  {
    icon: Eye,
    title: "Anonymity Layer",
    subtitle: "Onion Routing",
    items: [
      { label: "Hops", value: "3-hop circuit (Guard → Middle → Exit)" },
      { label: "Layered Encryption", value: "Each hop has unique key" },
      { label: "Cell Size", value: "514 bytes fixed (ID + CMD + payload)" },
      { label: "Protection", value: "No single node sees both endpoints" },
    ],
    color: "#1e40af",
  },
];

const comparisonData = [
  { feature: "End-to-End Encryption", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
  { feature: "No Central Server", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
  { feature: "IP Address Hidden", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
  { feature: "No Account Required", anonet: true, dropbox: false, gdrive: false, wetransfer: true },
  { feature: "Forward Secrecy", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
  { feature: "Identity Recovery", anonet: true, dropbox: true, gdrive: true, wetransfer: false },
  { feature: "Open Source", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
  { feature: "Direct P2P Transfer", anonet: true, dropbox: false, gdrive: false, wetransfer: false },
];

export default function SecuritySection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });

  return (
    <section id="security" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            Security
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Military-Grade{" "}
            <span className="gradient-text">Encryption</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Three layers of cryptographic protection ensure your data stays private, even if the network is compromised.
          </p>
        </motion.div>

        <div className="grid lg:grid-cols-3 gap-6 mb-20">
          {securityLayers.map((layer, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 30 }}
              animate={isInView ? { opacity: 1, y: 0 } : {}}
              transition={{ duration: 0.5, delay: index * 0.1 }}
              className="gradient-border p-6 hover:glow-effect transition-all duration-300"
            >
              <div
                className="inline-flex items-center justify-center w-14 h-14 rounded-2xl mb-4"
                style={{ backgroundColor: `${layer.color}20` }}
              >
                <layer.icon className="w-7 h-7" style={{ color: layer.color }} />
              </div>

              <h3 className="text-xl font-bold text-white mb-1">{layer.title}</h3>
              <p className="text-sm mb-4" style={{ color: layer.color }}>{layer.subtitle}</p>

              <div className="space-y-3">
                {layer.items.map((item, i) => (
                  <div key={i} className="flex justify-between items-start gap-4">
                    <span className="text-gray-500 text-sm">{item.label}</span>
                    <span className="text-gray-300 text-sm text-right font-mono">{item.value}</span>
                  </div>
                ))}
              </div>
            </motion.div>
          ))}
        </div>

        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6, delay: 0.3 }}
          className="gradient-border glow-effect p-8"
        >
          <div className="flex items-center gap-3 mb-6">
            <Server className="w-6 h-6 text-[#00d4aa]" />
            <h3 className="text-2xl font-bold text-white">How We Compare</h3>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[600px]">
              <thead>
                <tr className="border-b border-[#1f2937]">
                  <th className="text-left py-4 text-gray-400 font-medium">Feature</th>
                  <th className="text-center py-4">
                    <span className="text-[#00d4aa] font-bold">ANONET</span>
                  </th>
                  <th className="text-center py-4 text-gray-400 font-medium">Dropbox</th>
                  <th className="text-center py-4 text-gray-400 font-medium">Google Drive</th>
                  <th className="text-center py-4 text-gray-400 font-medium">WeTransfer</th>
                </tr>
              </thead>
              <tbody>
                {comparisonData.map((row, index) => (
                  <motion.tr
                    key={index}
                    initial={{ opacity: 0 }}
                    animate={isInView ? { opacity: 1 } : {}}
                    transition={{ delay: 0.4 + index * 0.05 }}
                    className="border-b border-[#1f2937]/50"
                  >
                    <td className="py-3 text-gray-300">{row.feature}</td>
                    <td className="py-3 text-center">
                      {row.anonet ? (
                        <CheckCircle2 className="w-5 h-5 text-[#00d4aa] mx-auto" />
                      ) : (
                        <span className="text-gray-600">—</span>
                      )}
                    </td>
                    <td className="py-3 text-center">
                      {row.dropbox ? (
                        <CheckCircle2 className="w-5 h-5 text-gray-500 mx-auto" />
                      ) : (
                        <span className="text-gray-600">—</span>
                      )}
                    </td>
                    <td className="py-3 text-center">
                      {row.gdrive ? (
                        <CheckCircle2 className="w-5 h-5 text-gray-500 mx-auto" />
                      ) : (
                        <span className="text-gray-600">—</span>
                      )}
                    </td>
                    <td className="py-3 text-center">
                      {row.wetransfer ? (
                        <CheckCircle2 className="w-5 h-5 text-gray-500 mx-auto" />
                      ) : (
                        <span className="text-gray-600">—</span>
                      )}
                    </td>
                  </motion.tr>
                ))}
              </tbody>
            </table>
          </div>
        </motion.div>
      </div>
    </section>
  );
}
