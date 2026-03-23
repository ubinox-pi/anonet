# ANONET Frontend - Welcome Page

A stunning, interactive welcome/landing page for the ANONET anonymous P2P file transfer application.

## Tech Stack

- **Framework**: Next.js 16 with App Router
- **Language**: TypeScript
- **Styling**: Tailwind CSS v4
- **Animations**: Framer Motion
- **Icons**: Lucide React

## Features

### Sections

1. **Hero Section** - Eye-catching introduction with floating icons and parallax effect
2. **Stats Section** - Key metrics and privacy guarantees
3. **Features Section** - 12 feature cards showcasing all ANONET capabilities
4. **How It Works** - Interactive 4-step process guide with technical details
5. **Demo Section** - Interactive preview of the ANONET client UI
6. **Security Section** - 3-layer security breakdown with competitor comparison
7. **Architecture Section** - System layers and package structure visualization
8. **Use Cases Section** - Target audience and use case scenarios
9. **FAQ Section** - Accordion-style frequently asked questions
10. **Download Section** - Platform download options
11. **Footer** - Links, social media, and copyright

### Interactive Elements

- **Smooth Scrolling** - Seamless navigation between sections
- **Scroll Animations** - Elements animate into view as you scroll
- **Hover Effects** - Interactive cards and buttons with glow effects
- **Parallax** - Hero section with depth-based parallax
- **Mobile Responsive** - Fully responsive design for all devices
- **Dark Theme** - Consistent with ANONET application theme

## Getting Started

### Install Dependencies

```bash
npm install
```

### Development Server

```bash
npm run dev
```

Open [http://localhost:3000](http://localhost:3000) in your browser.

### Production Build

```bash
npm run build
npm start
```

## Project Structure

```
frontend/
├── src/
│   ├── app/
│   │   ├── globals.css      # Global styles, animations, gradients
│   │   ├── layout.tsx       # Root layout with metadata
│   │   └── page.tsx         # Main page composition
│   └── components/
│       ├── Navbar.tsx           # Fixed navigation bar
│       ├── HeroSection.tsx      # Hero with parallax
│       ├── StatsSection.tsx     # Stats and trust badges
│       ├── FeaturesSection.tsx  # 12 feature cards
│       ├── HowItWorksSection.tsx # Interactive process guide
│       ├── DemoSection.tsx      # UI preview mockup
│       ├── SecuritySection.tsx  # Security breakdown
│       ├── ArchitectureSection.tsx # System architecture
│       ├── UseCasesSection.tsx  # Use case scenarios
│       ├── FAQSection.tsx       # Accordion FAQ
│       ├── DownloadSection.tsx  # Download CTAs
│       ├── Footer.tsx           # Site footer
│       └── ScrollToTop.tsx      # Floating scroll button
├── package.json
├── tailwind.config.ts
├── tsconfig.json
└── next.config.ts
```

## Design System

### Colors

| Color | Hex | Usage |
|-------|-----|-------|
| Primary | `#00d4aa` | Accents, buttons, highlights |
| Primary Dark | `#00b394` | Gradients |
| Secondary | `#1e40af` | Gradients |
| Accent | `#8b5cf6` | Purple highlights |
| Background | `#0a0a0a` | Page background |
| Card BG | `#111827` | Card backgrounds |
| Card Border | `#1f2937` | Borders |

### Gradients

```css
/* Primary gradient */
background: linear-gradient(135deg, #00d4aa 0%, #8b5cf6 50%, #1e40af 100%);

/* Animated background */
background: linear-gradient(-45deg, #0a0a0a, #111827, #0f172a, #0a0a0a);
```

### Animations

- **Floating** - 6s ease-in-out infinite
- **Gradient animation** - 15s ease infinite
- **Pulse glow** - 2s ease-in-out infinite

## Customization

### Updating Content

- **Features**: Edit `FeaturesSection.tsx` → `features` array
- **FAQ**: Edit `FAQSection.tsx` → `faqs` array
- **Use Cases**: Edit `UseCasesSection.tsx` → `useCases` array

### Adding New Sections

1. Create component in `src/components/`
2. Import and add to `src/app/page.tsx`
3. Add navigation link in `Navbar.tsx`

## Browser Support

- Chrome 90+
- Firefox 90+
- Safari 15+
- Edge 90+

## License

Copyright (c) 2026 Ramjee Prasad  
Licensed under a custom Non-Commercial, Attribution, Share-Alike License.

---

Built with ❤️ for the ANONET project
