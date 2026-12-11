---
name: "Parlee — Acordo Justo"
description: "Warm terracotta and teal Material 3 design system for Parlee, a fair household chore-sharing Android app."
---

## Overview

Parlee ("Menos briga pela louça, mais acordo na casa") turns shared household chores into a fair, transparent, and surprisingly effortless agreement. The interface embodies the **3S Methodology**: **Simples** (clear hierarchy, 10-second onboarding, effortless scanning), **Sexy** (warm terracotta and teal editorial warmth, crisp structured cards, tactile progress bars), and **Surpreendente** (native interactive AI Judge cards and weather-aware chore prioritization).

The visual style pairs **Structured Compact** geometry (12px cards, 8px chips, crisp 1px outlines on flat surfaces) with **Airy Editorial** breathing room around hero cards like the Placar da Casa and Juiz IA.

## Colors

The palette pairs a warm **Terracotta** primary (`#9B2F00` / `#C2410C`) with a crisp **Deep Teal** secondary (`#006A63`) over sunlit warm-cream surfaces (`#FFF8F6`). Resident identities map cleanly to Terracotta, Teal, and Cobalt (`#0051AF`) so progress bars and chore tags stay immediately distinguishable without visual noise.

```yaml
colors:
  resident-jenniffer: "#C2410C"
  resident-lucas: "#006A63"
  resident-rafael: "#0051AF"
  sun-amber: "#B45309"
  sun-amber-container: "#FEF3C7"
  on-sun-amber-container: "#78350F"
  light:
    primary: "#9B2F00"
    on-primary: "#FFFFFF"
    primary-container: "#C2410C"
    on-primary-container: "#FFECE7"
    secondary: "#006A63"
    on-secondary: "#FFFFFF"
    secondary-container: "#99EFE5"
    on-secondary-container: "#00504A"
    tertiary: "#0051AF"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#D8E2FF"
    on-tertiary-container: "#002E69"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFF8F6"
    on-background: "#261814"
    surface: "#FFF8F6"
    surface-dim: "#EED5CD"
    surface-bright: "#FFF8F6"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FFF1ED"
    surface-container: "#FFE9E3"
    surface-container-high: "#FCE3DB"
    surface-container-highest: "#F7DDD6"
    on-surface: "#261814"
    surface-variant: "#FFDBD0"
    on-surface-variant: "#59413A"
    outline: "#8D7168"
    outline-variant: "#E1BFB5"
    inverse-surface: "#3C2D28"
    inverse-on-surface: "#FFEDE8"
  dark:
    primary: "#FFB59D"
    on-primary: "#5D1800"
    primary-container: "#C2410C"
    on-primary-container: "#FFECE7"
    secondary: "#80D5CB"
    on-secondary: "#003733"
    secondary-container: "#007068"
    on-secondary-container: "#9AF0E5"
    tertiary: "#ADC6FF"
    on-tertiary: "#002E69"
    tertiary-container: "#0069DE"
    on-tertiary-container: "#ECF0FF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#1D100C"
    on-background: "#F7DDD6"
    surface: "#1D100C"
    surface-dim: "#1D100C"
    surface-bright: "#463631"
    surface-container-lowest: "#170B08"
    surface-container-low: "#261814"
    surface-container: "#2A1C18"
    surface-container-high: "#352722"
    surface-container-highest: "#41312C"
    on-surface: "#F7DDD6"
    surface-variant: "#59413A"
    on-surface-variant: "#E1BFB5"
    outline: "#A88A81"
    outline-variant: "#59413A"
    inverse-surface: "#F7DDD6"
    inverse-on-surface: "#3C2D28"
```

## Typography

**Sora** brings rounded geometric personality to headlines, scores, and screen titles, while **Work Sans** delivers effortless legibility for chore titles, AI justifications, and form labels. **Spline Sans Mono** handles tabular point counters (`10 pts`, `25 pts`, `40 pts`).

```yaml
typography:
  display-lg:
    fontFamily: "Sora"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Sora"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Sora"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Sora"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Sora"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Work Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Work Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Work Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Work Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Work Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column layout (`390px` Android frame) with `16px` horizontal page padding, `20px` vertical rhythm between major sections (Airy Editorial breathing room around the Placar and AI Judge hero blocks), and `12px`–`16px` internal card padding. A persistent Material 3 bottom navigation bar (`Placar & Hoje`, `Juiz IA`, `Casa`) anchors the 3 destinations.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 20px
  2xl: 24px
  3xl: 32px
```

## Elevation & Depth

Soft ambient elevation and airy tonal surfaces replace heavy borders. Primary hero cards (Placar da Casa, Diagnóstico da Semana) sit on `surface-container-lowest` (`#FFFFFF`) or soft warm-tinted gradients with subtle diffused shadows (`shadow-sm` / `shadow-md`) and minimal hairline separation. The bottom navigation bar floats as an elevated pill dock above the bottom edge.

## Shapes

Modern **Soft Pill & Bento** geometry inspired by contemporary wellness and tracker apps: `20px`–`24px` generous corners for cards (`rounded-lg`, `rounded-xl`), `16px` for nested bento tiles (`rounded-md`), and `9999px` pills (`rounded-full`) for primary CTAs, filter chips, status badges, avatars, and the floating navigation dock.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Snappy, tactile feedback: chore completion checkboxes and point counters respond in `120ms` (`ease-out`), while AI schedule cards enter smoothly in `220ms` (`cubic-bezier(0.2, 0, 0, 1)`). Respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

**Friendly Roommate** voice in Brazilian Portuguese: warm, witty, direct, never preachy. Sentence case everywhere. Action buttons always use clear outcome verbs (`"Equilibrar Semana com IA"`, `"Aplicar Escala na Casa"`, `"Adicionar Tarefa"`, `"Trocar Tarefa"`). Numbers and points use `tabular-nums` (`145 pts`, `28°C`, `10 pts`).

## Components

> No app Android, estes componentes foram implementados em Jetpack Compose em `app/src/main/java/com/parlee/app/ui/components/Components.kt` (os arquivos HTML de referência citados abaixo não fazem parte deste repositório).

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
