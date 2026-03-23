"use client";

import { motion, useInView, useScroll, useTransform } from "framer-motion";
import { useRef } from "react";

export default function DemoSection() {
  const ref = useRef(null);
  const isInView = useInView(ref, { once: true, margin: "-100px" });
  const { scrollYProgress } = useScroll({
    target: ref,
    offset: ["start end", "end start"],
  });

  const rotateY = useTransform(scrollYProgress, [0, 1], [15, -15]);
  const scale = useTransform(scrollYProgress, [0, 0.5, 1], [0.8, 1, 0.8]);

  return (
    <section className="py-24 px-4 relative overflow-hidden" ref={ref}>
      <div className="absolute top-0 left-0 w-full h-px bg-gradient-to-r from-transparent via-[#1f2937] to-transparent" />

      <div className="max-w-7xl mx-auto">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={isInView ? { opacity: 1, y: 0 } : {}}
          transition={{ duration: 0.6 }}
          className="text-center mb-16"
        >
          <span className="inline-block px-4 py-1.5 rounded-full bg-[#111827] border border-[#1f2937] text-[#00d4aa] text-sm font-medium mb-4">
            Preview
          </span>
          <h2 className="text-4xl md:text-5xl font-bold mb-6">
            See{" "}
            <span className="gradient-text">ANONET</span>
            {" "}in Action
          </h2>
          <p className="text-gray-400 text-lg max-w-2xl mx-auto">
            A clean, intuitive interface that puts security first without sacrificing usability.
          </p>
        </motion.div>

        <motion.div
          style={{ rotateY, scale }}
          className="relative max-w-5xl mx-auto"
        >
          <div className="absolute -inset-4 bg-gradient-to-r from-[#00d4aa]/20 via-[#8b5cf6]/20 to-[#1e40af]/20 rounded-3xl blur-2xl" />

          <motion.div
            initial={{ opacity: 0, y: 50 }}
            animate={isInView ? { opacity: 1, y: 0 } : {}}
            transition={{ duration: 0.8, delay: 0.2 }}
            className="relative gradient-border overflow-hidden"
          >
            <div className="bg-[#111827] rounded-2xl overflow-hidden">
              <div className="flex items-center gap-2 px-4 py-3 bg-[#0a0a0a] border-b border-[#1f2937]">
                <div className="flex gap-2">
                  <div className="w-3 h-3 rounded-full bg-[#ff5f57]" />
                  <div className="w-3 h-3 rounded-full bg-[#febc2e]" />
                  <div className="w-3 h-3 rounded-full bg-[#28c840]" />
                </div>
                <div className="flex-1 text-center">
                  <span className="text-gray-500 text-sm">ANONET Client</span>
                </div>
              </div>

              <div className="flex min-h-[500px]">
                <div className="w-64 bg-[#0f1419] border-r border-[#1f2937] p-4">
                  <div className="mb-6">
                    <div className="flex items-center gap-3 mb-4">
                      <div className="w-10 h-10 rounded-full bg-gradient-to-br from-[#00d4aa] to-[#00b394] flex items-center justify-center text-black font-bold">
                        A
                      </div>
                      <div>
                        <div className="text-white font-medium text-sm">alice</div>
                        <div className="text-[#00d4aa] text-xs font-mono">#A1B2C3D4</div>
                      </div>
                    </div>
                    <div className="text-xs text-gray-500 font-mono truncate">
                      A1B2:C3D4:E5F6:7890:...
                    </div>
                  </div>

                  <div className="space-y-2">
                    <div className="text-gray-500 text-xs uppercase tracking-wider mb-3">Contacts</div>
                    {["bob#C3D4E5F6", "charlie#1234ABCD", "diana#BEEF1234"].map((contact, i) => (
                      <motion.div
                        key={contact}
                        initial={{ opacity: 0, x: -20 }}
                        animate={isInView ? { opacity: 1, x: 0 } : {}}
                        transition={{ delay: 0.5 + i * 0.1 }}
                        className="flex items-center gap-3 p-2 rounded-lg hover:bg-[#1f2937] cursor-pointer transition-colors"
                      >
                        <div className={`w-2 h-2 rounded-full ${i === 0 ? "bg-green-500" : "bg-gray-600"}`} />
                        <span className="text-gray-300 text-sm">{contact}</span>
                      </motion.div>
                    ))}
                  </div>

                  <div className="mt-6 space-y-2">
                    <div className="text-gray-500 text-xs uppercase tracking-wider mb-3">LAN Peers</div>
                    {["192.168.1.5", "192.168.1.12"].map((peer, i) => (
                      <motion.div
                        key={peer}
                        initial={{ opacity: 0, x: -20 }}
                        animate={isInView ? { opacity: 1, x: 0 } : {}}
                        transition={{ delay: 0.8 + i * 0.1 }}
                        className="flex items-center gap-3 p-2 rounded-lg hover:bg-[#1f2937] cursor-pointer transition-colors"
                      >
                        <div className="w-2 h-2 rounded-full bg-[#00d4aa]" />
                        <span className="text-gray-300 text-sm font-mono">{peer}</span>
                      </motion.div>
                    ))}
                  </div>
                </div>

                <div className="flex-1 p-6 flex flex-col">
                  <div className="flex items-center justify-between mb-6">
                    <div>
                      <h3 className="text-white font-semibold">bob#C3D4E5F6</h3>
                      <span className="text-green-500 text-sm">● Online via DHT</span>
                    </div>
                    <div className="flex gap-2">
                      <button className="px-4 py-2 bg-[#1f2937] text-gray-300 rounded-lg text-sm hover:bg-[#2d3748] transition-colors">
                        View Info
                      </button>
                      <button className="px-4 py-2 bg-gradient-to-r from-[#00d4aa] to-[#00b394] text-black rounded-lg text-sm font-semibold">
                        Send File
                      </button>
                    </div>
                  </div>

                  <div className="flex-1 space-y-4">
                    <motion.div
                      initial={{ opacity: 0, y: 20 }}
                      animate={isInView ? { opacity: 1, y: 0 } : {}}
                      transition={{ delay: 1 }}
                      className="bg-[#1f2937] rounded-lg p-4"
                    >
                      <div className="flex items-center justify-between mb-2">
                        <span className="text-white text-sm">📄 document.pdf</span>
                        <span className="text-[#00d4aa] text-xs">Sent</span>
                      </div>
                      <div className="text-gray-500 text-xs">2.4 MB • AES-256-GCM encrypted</div>
                      <div className="w-full h-1.5 bg-[#111827] rounded-full mt-2">
                        <div className="h-full w-full bg-gradient-to-r from-[#00d4aa] to-[#00b394] rounded-full" />
                      </div>
                    </motion.div>

                    <motion.div
                      initial={{ opacity: 0, y: 20 }}
                      animate={isInView ? { opacity: 1, y: 0 } : {}}
                      transition={{ delay: 1.1 }}
                      className="bg-[#0f1419] rounded-lg p-4 border border-[#1f2937]"
                    >
                      <div className="flex items-center justify-between mb-2">
                        <span className="text-white text-sm">🖼️ photo.jpg</span>
                        <span className="text-blue-400 text-xs">Receiving...</span>
                      </div>
                      <div className="text-gray-500 text-xs">1.8 MB • Forward secrecy enabled</div>
                      <div className="w-full h-1.5 bg-[#111827] rounded-full mt-2">
                        <motion.div
                          className="h-full bg-gradient-to-r from-[#8b5cf6] to-[#1e40af] rounded-full"
                          initial={{ width: "0%" }}
                          animate={isInView ? { width: "65%" } : {}}
                          transition={{ delay: 1.2, duration: 2 }}
                        />
                      </div>
                    </motion.div>
                  </div>

                  <div className="mt-4 flex items-center gap-2 text-gray-500 text-xs">
                    <div className="w-2 h-2 rounded-full bg-green-500 animate-pulse" />
                    <span>DHT: Connected (47 nodes)</span>
                    <span className="mx-2">•</span>
                    <span>LAN: 2 peers</span>
                    <span className="mx-2">•</span>
                    <span className="text-[#00d4aa]">🔒 E2E Encrypted</span>
                  </div>
                </div>
              </div>
            </div>
          </motion.div>
        </motion.div>
      </div>
    </section>
  );
}
