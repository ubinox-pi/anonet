import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "ANONET - Anonymous P2P File Transfer",
  description: "Share files securely. Stay anonymous. No servers required. End-to-end encrypted peer-to-peer file transfer system.",
  keywords: ["P2P", "file transfer", "encryption", "anonymous", "secure", "decentralized", "privacy"],
  authors: [{ name: "ANONET Team" }],
  icons: {
    icon: [
      { url: "/anonet-16.png", sizes: "16x16", type: "image/png" },
      { url: "/anonet-32.png", sizes: "32x32", type: "image/png" },
      { url: "/anonet-64.png", sizes: "64x64", type: "image/png" },
      { url: "/anonet-128.png", sizes: "128x128", type: "image/png" },
    ],
    apple: [
      { url: "/anonet-256.png", sizes: "256x256", type: "image/png" },
    ],
    shortcut: "/anonet-32.png",
  },
  openGraph: {
    title: "ANONET - Anonymous P2P File Transfer",
    description: "Share files securely. Stay anonymous. No servers required.",
    type: "website",
    images: [
      {
        url: "/anonet-512.png",
        width: 512,
        height: 512,
        alt: "ANONET Logo",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "ANONET - Anonymous P2P File Transfer",
    description: "Share files securely. Stay anonymous. No servers required.",
    images: ["/anonet-512.png"],
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body
        className={`${geistSans.variable} ${geistMono.variable} antialiased animated-gradient-bg min-h-screen`}
      >
        {children}
      </body>
    </html>
  );
}
