# DentFlow — Official Visual Identity & Design Tokens

Unified brand guidelines shared between the **DentFlow Android App** (Jetpack Compose) and the future **DentFlow Web Dashboard**.

> **Note:** The dashboard mockup image is a visual direction reference only (logo, palette, typography, tone), not the final screen layout.

---

## 1. Color Palette

| Role | Token Name | Hex | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Headings & Brand** | Deep Navy | `#082B63` | Page titles, wordmark `Dent`, primary text (`onBackground` / `onSurface`), dark hero accents |
| **Interactive & Primary Actions** | Medical Blue | `#087BC1` | Buttons, active navigation states, links, primary controls |
| **Highlights & Gradients** | Aqua Teal | `#12C6D0` | Wordmark `Flow`, accent badges, decorative gradients, active indicators |
| **Background & Calm Surfaces** | Soft White | `#F4F8FC` | Main app canvas, calm page backgrounds |
| **Highlight Container** | Light Blue | `#E6F7FF` | Selected cards, subtle pills, primary containers |
| **Accent Container** | Soft Aqua | `#DCF7F9` | Secondary badges and subtle info highlights |
| **Card Surface** | Pure White | `#FFFFFF` | Elevated cards, sheets, dialogs |
| **Secondary Text** | Text Gray | `#4B5563` | Subtitles, metadata, captions |
| **Subtle Border** | Soft Outline | `#C7DAEC` / `#DDE8F3` | Hairline card borders and dividers |

### Semantic Status Colors
- **Cash / Success:** `#059669` (container `#D1FAE5`)
- **Sham Cash:** `#4F46E5` (container `#E0E7FF`)
- **Waiting / Warning:** `#D97706` (container `#FEF3C7`)
- **Cancelled / Error:** `#DC2626` (container `#FEE2E2`)

### Web CSS Variables (for future Web Dashboard)
```css
:root {
  --df-navy: #082B63;
  --df-blue: #087BC1;
  --df-aqua: #12C6D0;
  --df-bg: #F4F8FC;
  --df-light-blue: #E6F7FF;
  --df-surface: #FFFFFF;
  --df-text-secondary: #4B5563;
  --df-border: #DDE8F3;
  --df-gradient: linear-gradient(135deg, #082B63 0%, #087BC1 60%, #12C6D0 100%);
}
```

---

## 2. Typography

| Language | Font Family | Weights | Source |
| :--- | :--- | :--- | :--- |
| **Arabic (RTL)** | **Tajawal** | 400, 500, 600, 700 | Locally bundled (`res/font/tajawal.ttf`) / Google Fonts on Web |
| **English (LTR)** | **Inter** | 400, 500, 600, 700 | Locally bundled (`res/font/inter.ttf`) / Google Fonts on Web |

On Android, `ClinicTheme(language)` automatically switches between `TajawalFontFamily` (AR) and `InterFontFamily` (EN).

---

## 3. Iconography & Shapes

- **Icon style:** Clean, uniform minimalist outline icons (**Lucide** on Web; **Material Outlined / Rounded** equivalents on Android for inactive/active navigation and cards).
- **Corner Radii:** Small `12dp/12px` • Medium `16dp/16px` • Large `22dp/22px` • Extra Large `28dp/28px`.
- **Mode:** Light Mode only in v1 (calm medical clarity).
- **Brand Mark:** Rounded dental tooth icon with blue medical plus sign and aqua swoosh, paired with two-tone **`Dent`** (`#082B63` on light / `#FFFFFF` on dark) + **`Flow`** (`#12C6D0`).
