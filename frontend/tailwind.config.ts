import type { Config } from 'tailwindcss';

const config: Config = {
  darkMode: 'class',
  content: ['./app/**/*.{ts,tsx}', './components/**/*.{ts,tsx}', './lib/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#070b1a',
          900: '#0b1120',
          850: '#0f172a',
          800: '#131c33',
          700: '#1c2947',
          600: '#263a5f',
        },
        accent: {
          blue:   '#3b82f6',
          violet: '#8b5cf6',
          teal:   '#14b8a6',
        },
      },
      fontFamily: {
        sans: ['Inter', 'Segoe UI', 'system-ui', 'sans-serif'],
        mono: ['ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      boxShadow: {
        glass: '0 8px 32px rgba(11, 17, 32, 0.35)',
      },
      backgroundImage: {
        'radial-fade':
          'radial-gradient(1200px 600px at 20% -10%, rgba(139,92,246,0.14), transparent), radial-gradient(900px 500px at 90% 10%, rgba(59,130,246,0.12), transparent)',
      },
    },
  },
  plugins: [],
};

export default config;
