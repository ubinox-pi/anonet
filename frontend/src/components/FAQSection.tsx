"use client";

import { motion, useInView } from "framer-motion";
import { useRef, useState } from "react";
import { ChevronDown } from "lucide-react";

const faqs = [
  {
    question: "How is ANONET different from other file sharing apps?",
    answer: "ANONET is fully serverless - there's no central server that can be compromised, shut down, or forced to hand over data. Files are transferred directly between peers using end-to-end encryption. Optional onion routing hides your IP address from even the recipient.",
  },
  {
    question: "What happens if I lose my device?",
    answer: "When you first create your identity, ANONET generates a 12-word seed phrase (BIP39 standard). Write these words down and keep them safe. You can enter them on any device to recover your exact same identity and cryptographic keys.",
  },
  {
    question: "Can anyone see what files I'm sharing?",
    answer: "No. All files are encrypted with AES-256-GCM before leaving your device. Only you and the recipient have the session keys to decrypt. Even if someone intercepts the data, they cannot read it without the keys.",
  },
  {
    question: "How does ANONET work without a server?",
    answer: "ANONET uses a Kademlia DHT (Distributed Hash Table) for peer discovery. Your presence is announced to the DHT network, and others can look you up by your username. The DHT is maintained by all ANONET users collectively - no single point of failure.",
  },
  {
    question: "What if I'm behind a NAT or firewall?",
    answer: "ANONET uses STUN to discover your public IP and UDP hole punching to establish direct connections. If that fails, it falls back to relay nodes (other ANONET users who volunteer to help). All traffic through relays is still end-to-end encrypted.",
  },
  {
    question: "What is onion routing and should I use it?",
    answer: "Onion routing sends your data through 3 randomly-selected relay nodes, each adding a layer of encryption. This means no single node knows both who you are and who you're talking to. Use it when you need maximum anonymity (slower) or skip it for faster transfers.",
  },
  {
    question: "Is ANONET secure against quantum computers?",
    answer: "ANONET currently uses EC P-256 which is secure against classical computers but could be vulnerable to future quantum computers. We're monitoring post-quantum cryptography standards and plan to add quantum-resistant algorithms when they're mature.",
  },
  {
    question: "Can I use ANONET for illegal activities?",
    answer: "ANONET is a tool for privacy, not anonymity from law enforcement. While we can't see what you share, we don't condone or support illegal activities. ANONET is designed for legitimate privacy needs: journalists, businesses, healthcare, and anyone who values their digital privacy.",
  },
  {
    question: "How do I add someone as a contact?",
    answer: "Ask them for their ANONET ID (format: username#XXXXXXXX) or scan their QR code. ANONET will look them up in the DHT, verify their fingerprint, and add them to your contacts. You can also discover peers automatically on your local network.",
  },
  {
    question: "Is ANONET open source?",
    answer: "Yes! ANONET is licensed under a custom Non-Commercial, Attribution, Share-Alike license. The source code is available for review, audit, and contribution. We believe transparency is essential for trustworthy security software.",
  },
];

export default function FAQSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  return (
    <section id="faq" className="py-24 px-4 relative" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-4xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            FAQ
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            Frequently Asked{" "}
            <span className="gradient-text">Questions</span>
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            Everything you need to know about ANONET and how it keeps your files secure.
          </p>
        </motion.div>

        <div className="space-y-4">
          {faqs.map((faq, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 20 }}
              animate={isInView ? { opacity: 1, y: 0 } : {}}
              transition={{ duration: 0.4, delay: index * 0.05 }}
              className="gradient-border overflow-hidden"
            >
              <button
                className="w-full p-6 flex items-center justify-between text-left hover:bg-[#1a2332]/50 transition-colors"
                onClick={() => setOpenIndex(openIndex === index ? null : index)}
              >
                <span className="text-lg font-medium text-white pr-4">
                  {faq.question}
                </span>
                <motion.div
                  animate={{ rotate: openIndex === index ? 180 : 0 }}
                  transition={{ duration: 0.2 }}
                >
                  <ChevronDown className="w-5 h-5 text-[#00d4aa] shrink-0" />
                </motion.div>
              </button>

              <motion.div
                initial={false}
                animate={{
                  height: openIndex === index ? "auto" : 0,
                  opacity: openIndex === index ? 1 : 0,
                }}
                transition={{ duration: 0.3 }}
                className="overflow-hidden"
              >
                <div className="px-6 pb-6 text-gray-400 leading-relaxed">
                  {faq.answer}
                </div>
              </motion.div>
            </motion.div>
          ))}
        </div>
      </div>
    </section>
  );
}
