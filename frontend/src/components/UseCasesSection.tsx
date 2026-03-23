"use client";

import { motion, useInView } from "framer-motion";
import { useRef } from "react";
import {
  Newspaper,
  Briefcase,
  Heart,
  Scale,
  Users,
  GraduationCap,
} from "lucide-react";

const useCases = [
  {
    icon: Newspaper,
    title: "Journalists & Sources",
    description: "Securely share sensitive documents with sources. Onion routing ensures neither party's identity is exposed, even if the network is monitored.",
    color: "#00d4aa",
    features: ["Anonymous uploads", "No metadata", "Source protection"],
  },
  {
    icon: Briefcase,
    title: "Business Confidential",
    description: "Transfer contracts, financial reports, and proprietary data without trusting third-party cloud services with your sensitive information.",
    color: "#8b5cf6",
    features: ["E2E encryption", "No cloud storage", "Audit-ready"],
  },
  {
    icon: Heart,
    title: "Healthcare (HIPAA)",
    description: "Share patient records, medical images, and healthcare data with full encryption and no server-side storage to maintain compliance.",
    color: "#f43f5e",
    features: ["HIPAA compliant", "Zero-knowledge", "Secure transfers"],
  },
  {
    icon: Scale,
    title: "Legal Professionals",
    description: "Exchange privileged communications, case files, and evidence between attorneys and clients with attorney-client privilege intact.",
    color: "#f59e0b",
    features: ["Privileged comms", "No third-party", "Full encryption"],
  },
  {
    icon: Users,
    title: "Activists & NGOs",
    description: "Organize and share information in restrictive environments where government surveillance is a concern. Stay connected, stay safe.",
    color: "#06b6d4",
    features: ["Censorship resistant", "IP hidden", "P2P resilient"],
  },
  {
    icon: GraduationCap,
    title: "Researchers",
    description: "Collaborate on sensitive research data, share pre-publication papers, and protect intellectual property from corporate espionage.",
    color: "#84cc16",
    features: ["Data integrity", "Peer review ready", "No leaks"],
  },
];

export default function UseCasesSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });

  return (
    <section className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            Use Cases
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Who Uses{" "}
            <span className="gradient-text">ANONET?</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            From journalists to healthcare providers, ANONET serves anyone who values
            privacy and needs secure file sharing without compromise.
          </p>
        </motion.div>

        <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
          {useCases.map((useCase, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 30 }}
              animate={isInView ? { opacity: 1, y: 0 } : {}}
              transition={{ duration: 0.5, delay: index * 0.1 }}
              className="group gradient-border p-6 hover:glow-effect transition-all duration-300"
            >
              <div
                className="inline-flex items-center justify-center w-14 h-14 rounded-2xl mb-4 group-hover:scale-110 transition-transform"
                style={{ backgroundColor: `${useCase.color}20` }}
              >
                <useCase.icon className="w-7 h-7" style={{ color: useCase.color }} />
              </div>

              <h3 className="text-xl font-bold text-white mb-3 group-hover:text-[#00d4aa] transition-colors">
                {useCase.title}
              </h3>

              <p className="text-gray-400 text-sm mb-4 leading-relaxed">
                {useCase.description}
              </p>

              <div className="flex flex-wrap gap-2">
                {useCase.features.map((feature, i) => (
                  <span
                    key={i}
                    className="px-3 py-1 rounded-full text-xs border border-[#1f2937] text-gray-400"
                  >
                    {feature}
                  </span>
                ))}
              </div>
            </motion.div>
          ))}
        </div>
      </div>
    </section>
  );
}
