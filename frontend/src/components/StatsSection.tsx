"use client";

import { motion, useInView } from "framer-motion";
import { useRef } from "react";
import { Shield, Lock, Users, Zap, Globe, Server } from "lucide-react";

const stats = [
  {
    icon: Shield,
    value: "256",
    suffix: "-bit",
    label: "AES Encryption",
    description: "Military-grade security",
  },
  {
    icon: Lock,
    value: "3",
    suffix: "-hop",
    label: "Onion Routing",
    description: "Maximum anonymity",
  },
  {
    icon: Users,
    value: "P2P",
    suffix: "",
    label: "Direct Transfer",
    description: "No middleman",
  },
  {
    icon: Zap,
    value: "64",
    suffix: "KB",
    label: "Chunk Size",
    description: "Optimized streaming",
  },
  {
    icon: Globe,
    value: "DHT",
    suffix: "",
    label: "Kademlia",
    description: "Decentralized discovery",
  },
  {
    icon: Server,
    value: "0",
    suffix: "",
    label: "Servers Required",
    description: "Fully serverless",
  },
];

const trustBadges = [
  { text: "Source Available", icon: "SV" },
  { text: "No Telemetry", icon: "NT" },
  { text: "No Accounts", icon: "NA" },
  { text: "No Tracking", icon: "NX" },
  { text: "GDPR Ready", icon: "EU" },
  { text: "Zero Knowledge", icon: "ZK" },
];

export default function StatsSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });

  return (
    <section className="py-24 px-4 relative overflow-hidden" ref={ref}>
      <div className="absolute inset-0 grid-pattern opacity-50" />
      <div className="absolute top-1/2 left-1/4 w-64 h-64 bg-[#00d4aa]/10 rounded-full blur-3xl" />
      <div className="absolute top-1/2 right-1/4 w-64 h-64 bg-[#8b5cf6]/10 rounded-full blur-3xl" />

      <div className="max-w-7xl mx-auto relative z-10">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Built for{" "}
            <span className="gradient-text">Trust & Performance</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Every technical decision optimized for security, privacy, and speed.
          </p>
        </motion.div>

        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-6 mb-16">
          {stats.map((stat, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, scale: 0.8 }}
              animate={isInView ? { opacity: 1, scale: 1 } : {}}
              transition={{ duration: 0.4, delay: index * 0.05 }}
              className="gradient-border p-6 text-center hover:glow-effect transition-all duration-300 group"
            >
              <stat.icon className="w-8 h-8 mx-auto mb-3 text-[#00d4aa] group-hover:scale-110 transition-transform" />
              <div className="text-3xl font-bold text-white mb-1">
                {stat.value}
                <span className="text-[#00d4aa] text-lg">{stat.suffix}</span>
              </div>
              <div className="text-gray-400 text-sm font-medium">{stat.label}</div>
              <div className="text-gray-600 text-xs mt-1">{stat.description}</div>
            </motion.div>
          ))}
        </div>

        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6, delay: 0.3 }}
          className="gradient-border p-8 glow-effect"
        >
          <div className="text-center mb-8">
            <h3 className="text-2xl font-bold text-white mb-2">Privacy Guarantees</h3>
            <p className="text-gray-500">ANONET respects your privacy at every level</p>
          </div>

          <div className="flex flex-wrap justify-center gap-4">
            {trustBadges.map((badge, index) => (
              <motion.div
                key={index}
                initial={{ opacity: 0, y: 10 }}
                animate={isInView ? { opacity: 1, y: 0 } : {}}
                transition={{ delay: 0.4 + index * 0.05 }}
                className="flex items-center gap-2 px-5 py-2.5 rounded-full bg-[#111827] border border-[#1f2937] hover:border-[#00d4aa]/50 transition-colors"
              >
                <span className="text-xs font-semibold text-[#00d4aa]">{badge.icon}</span>
                <span className="text-gray-300 font-medium">{badge.text}</span>
              </motion.div>
            ))}
          </div>
        </motion.div>
      </div>
    </section>
  );
}
