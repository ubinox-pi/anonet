"use client";

import { motion, useInView } from "framer-motion";
import { useRef, useState } from "react";
import { Key, Search, Handshake, Send, Check, ArrowRight } from "lucide-react";

const steps = [
  {
    icon: Key,
    title: "Generate Identity",
    description: "On first launch, ANONET creates your unique cryptographic identity with a 12-word seed phrase for recovery.",
    details: [
      "256-bit EC keypair (P-256 curve)",
      "BIP39 mnemonic for easy backup",
      "SHA-256 fingerprint for verification",
      "Username format: alice#A1B2C3D4",
    ],
    color: "#00d4aa",
  },
  {
    icon: Search,
    title: "Discover Peers",
    description: "Find contacts on your local network automatically, or search globally using the decentralized DHT.",
    details: [
      "LAN discovery via UDP broadcast",
      "Global DHT lookup (Kademlia)",
      "QR code & ANONET ID sharing",
      "No central server required",
    ],
    color: "#8b5cf6",
  },
  {
    icon: Handshake,
    title: "Establish Connection",
    description: "ANONET punches through NAT firewalls to create direct P2P connections, with relay fallback.",
    details: [
      "STUN for external IP discovery",
      "UDP hole punching (50 attempts)",
      "Relay fallback for symmetric NAT",
      "Optional onion routing for anonymity",
    ],
    color: "#1e40af",
  },
  {
    icon: Send,
    title: "Transfer Securely",
    description: "Files are encrypted with fresh session keys and transferred directly between devices.",
    details: [
      "ECDH key agreement per session",
      "AES-256-GCM authenticated encryption",
      "64KB encrypted chunks",
      "Forward secrecy guaranteed",
    ],
    color: "#f59e0b",
  },
];

export default function HowItWorksSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });
  const [activeStep, setActiveStep] = useState(0);

  return (
    <section id="how-it-works" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            How It Works
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Simple Process,{" "}
            <span className="gradient-text">Powerful Security</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Four steps to completely private file sharing. No technical knowledge required.
          </p>
        </motion.div>

        <div className="grid lg:grid-cols-2 gap-12 items-start">
          <div className="space-y-4">
            {steps.map((step, index) => (
              <motion.div
                key={index}
                initial={{ opacity: 0, x: -30 }}
                animate={isInView ? { opacity: 1, x: 0 } : {}}
                transition={{ duration: 0.5, delay: index * 0.1 }}
                className={`group cursor-pointer gradient-border p-6 transition-all duration-300 ${
                  activeStep === index ? "glow-effect" : ""
                }`}
                onClick={() => setActiveStep(index)}
                onMouseEnter={() => setActiveStep(index)}
              >
                <div className="flex items-start gap-4">
                  <div
                    className="flex items-center justify-center w-12 h-12 rounded-xl shrink-0 transition-transform group-hover:scale-110"
                    style={{ backgroundColor: `${step.color}20` }}
                  >
                    <step.icon className="w-6 h-6" style={{ color: step.color }} />
                  </div>
                  <div className="flex-1">
                    <div className="flex items-center gap-3 mb-2">
                      <span
                        className="text-sm font-mono"
                        style={{ color: step.color }}
                      >
                        0{index + 1}
                      </span>
                      <h3 className="text-xl font-semibold text-white group-hover:text-[#00d4aa] transition-colors">
                        {step.title}
                      </h3>
                    </div>
                    <p className="text-gray-400">{step.description}</p>
                  </div>
                  <ArrowRight
                    className={`w-5 h-5 text-gray-600 transition-all ${
                      activeStep === index ? "text-[#00d4aa] translate-x-1" : ""
                    }`}
                  />
                </div>
              </motion.div>
            ))}
          </div>

          <motion.div
            initial={{ opacity: 0, x: 30 }}
            animate={isInView ? { opacity: 1, x: 0 } : {}}
            transition={{ duration: 0.6, delay: 0.3 }}
            className="lg:sticky lg:top-24"
          >
            <div className="gradient-border glow-effect p-8">
              <div
                className="inline-flex items-center justify-center w-16 h-16 rounded-2xl mb-6"
                style={{ backgroundColor: `${steps[activeStep].color}20` }}
              >
                {(() => {
                  const Icon = steps[activeStep].icon;
                  return <Icon className="w-8 h-8" style={{ color: steps[activeStep].color }} />;
                })()}
              </div>

              <h3 className="text-2xl font-bold text-white mb-4">
                {steps[activeStep].title}
              </h3>

              <p className="text-gray-400 mb-6">
                {steps[activeStep].description}
              </p>

              <div className="space-y-3">
                <h4 className="text-sm font-medium text-gray-500 uppercase tracking-wider">
                  Technical Details
                </h4>
                {steps[activeStep].details.map((detail, index) => (
                  <motion.div
                    key={index}
                    initial={{ opacity: 0, x: -10 }}
                    animate={{ opacity: 1, x: 0 }}
                    transition={{ delay: index * 0.05 }}
                    className="flex items-center gap-3"
                  >
                    <Check className="w-4 h-4" style={{ color: steps[activeStep].color }} />
                    <span className="text-gray-300 text-sm">{detail}</span>
                  </motion.div>
                ))}
              </div>

              <div className="mt-8 pt-6 border-t border-[#1f2937]">
                <div className="flex items-center justify-between">
                  <span className="text-gray-500 text-sm">Step {activeStep + 1} of 4</span>
                  <div className="flex gap-2">
                    {steps.map((_, i) => (
                      <button
                        key={i}
                        className={`w-2 h-2 rounded-full transition-all ${
                          i === activeStep ? "w-6 bg-[#00d4aa]" : "bg-[#1f2937]"
                        }`}
                        onClick={() => setActiveStep(i)}
                      />
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </div>
    </section>
  );
}
