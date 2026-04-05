"use client";

import { motion, useScroll, useTransform } from "framer-motion";
import { ArrowDown, Lock, Zap, Globe, Download } from "lucide-react";
import { useRef } from "react";
import Image from "next/image";

export default function HeroSection() {
  const containerRef = useRef(null);
  const { scrollYProgress } = useScroll({
    target: containerRef,
    offset: ["start start", "end start"],
  });

  const y = useTransform(scrollYProgress, [0, 1], [0, 200]);
  const opacity = useTransform(scrollYProgress, [0, 0.5], [1, 0]);

  const floatingIcons = [
    { Icon: Lock, delay: 0, x: "10%", y: "20%" },
    { Icon: Zap, delay: 1, x: "15%", y: "70%" },
    { Icon: Globe, delay: 1.5, x: "80%", y: "75%" },
  ];

  return (
    <section
      ref={containerRef}
      className="relative min-h-screen flex items-center justify-center overflow-hidden grid-pattern"
    >
      <div className="absolute inset-0 pointer-events-none">
        {floatingIcons.map(({ Icon, delay, x, y }, index) => (
          <motion.div
            key={index}
            className="absolute floating"
            style={{ left: x, top: y }}
            initial={{ opacity: 0, scale: 0 }}
            animate={{ opacity: 0.2, scale: 1 }}
            transition={{ delay: delay + 0.5, duration: 0.8 }}
          >
            <Icon className="w-12 h-12 text-[#00d4aa]" />
          </motion.div>
        ))}
        <motion.div
          className="absolute floating"
          style={{ left: "85%", top: "30%" }}
          initial={{ opacity: 0, scale: 0 }}
          animate={{ opacity: 0.3, scale: 1 }}
          transition={{ delay: 1, duration: 0.8 }}
        >
          <Image
            src="/anonet-128.png"
            alt="ANONET"
            width={48}
            height={48}
            className="w-12 h-12"
          />
        </motion.div>
      </div>

      <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-[#00d4aa]/10 rounded-full blur-3xl" />
      <div className="absolute bottom-1/4 right-1/4 w-96 h-96 bg-[#8b5cf6]/10 rounded-full blur-3xl" />

      <motion.div
        style={{ y, opacity }}
        className="relative z-10 text-center px-4 max-w-5xl mx-auto pt-20"
      >
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8 }}
          className="inline-flex items-center gap-2 px-4 py-2 rounded-full bg-[#111827] border border-[#1f2937] mb-8"
        >
          <span className="w-2 h-2 bg-[#00d4aa] rounded-full animate-pulse" />
          <span className="text-sm text-gray-400">Fully Serverless | Source Available</span>
        </motion.div>

        <motion.h1
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8, delay: 0.2 }}
          className="text-5xl md:text-7xl lg:text-8xl font-bold mb-6"
        >
          <span className="gradient-text">Anonymous</span>
          <br />
          <span className="text-white">File Transfer</span>
        </motion.h1>

        <motion.p
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8, delay: 0.4 }}
          className="text-xl md:text-2xl text-gray-400 mb-8 max-w-2xl mx-auto"
        >
          Share files securely. Stay anonymous.{" "}
          <span className="text-[#00d4aa]">No servers required.</span>
        </motion.p>

        <motion.p
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8, delay: 0.5 }}
          className="text-lg text-gray-500 mb-12 max-w-3xl mx-auto"
        >
          End-to-end encrypted peer-to-peer file transfer powered by DHT discovery,
          onion routing, and military-grade AES-256-GCM encryption.
        </motion.p>

        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.8, delay: 0.6 }}
          className="flex flex-col sm:flex-row gap-4 justify-center items-center"
        >
          <motion.a
            href="#download"
            className="group flex items-center gap-3 px-8 py-4 bg-gradient-to-r from-[#00d4aa] to-[#00b394] text-black font-semibold rounded-full text-lg hover:shadow-2xl hover:shadow-[#00d4aa]/30 transition-all"
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Download className="w-5 h-5" />
            Download Now
            <motion.span
              className="ml-1"
              initial={{ x: 0 }}
              whileHover={{ x: 5 }}
            >
              -&gt;
            </motion.span>
          </motion.a>

          <motion.a
            href="#features"
            className="flex items-center gap-2 px-8 py-4 border border-[#1f2937] text-white font-semibold rounded-full text-lg hover:bg-[#111827] transition-all"
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            Learn More
          </motion.a>
        </motion.div>

        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ duration: 1, delay: 1 }}
          className="mt-16 grid grid-cols-3 gap-8 max-w-lg mx-auto"
        >
          {[
            { value: "256-bit", label: "Encryption" },
            { value: "P2P", label: "Architecture" },
            { value: "Zero", label: "Servers" },
          ].map((stat, index) => (
            <motion.div
              key={index}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 1.2 + index * 0.1 }}
              className="text-center"
            >
              <div className="text-2xl font-bold text-[#00d4aa]">{stat.value}</div>
              <div className="text-sm text-gray-500">{stat.label}</div>
            </motion.div>
          ))}
        </motion.div>
      </motion.div>

      <motion.div
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        transition={{ delay: 1.5 }}
        className="absolute bottom-8 left-1/2 transform -translate-x-1/2"
      >
        <motion.div
          animate={{ y: [0, 10, 0] }}
          transition={{ duration: 2, repeat: Infinity }}
          className="flex flex-col items-center gap-2 text-gray-500"
        >
          <span className="text-sm">Scroll to explore</span>
          <ArrowDown className="w-5 h-5" />
        </motion.div>
      </motion.div>
    </section>
  );
}
