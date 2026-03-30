# Frontend — Continuous Delivery Platform

Next.js 15 application using App Router, TypeScript, Tailwind CSS, and shadcn/ui.

## Development

```bash
npm install
npm run dev          # http://localhost:3000
```

## Testing

```bash
npm run test              # Vitest unit tests
npm run test:coverage     # With coverage report
npm run test:e2e          # Playwright E2E tests
```

## Linting & Formatting

```bash
npm run lint              # ESLint
npm run format            # Prettier (write)
npm run format:check      # Prettier (check only)
```

## Structure

```
src/
├── app/                  # Next.js App Router pages
│   ├── globals.css       # Global styles + shadcn/ui CSS variables
│   ├── layout.tsx        # Root layout
│   └── page.tsx          # Home page
├── components/
│   └── ui/               # shadcn/ui components (generated)
├── lib/
│   └── utils.ts          # Utility functions (cn helper)
├── hooks/                # Custom React hooks
└── test/
    ├── setup.ts          # Vitest setup
    └── utils.tsx         # Custom render helper with providers
```
