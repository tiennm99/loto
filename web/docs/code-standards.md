# Code Standards

## File Naming & Structure

- **PascalCase** for components (`PlayerBoard.svelte`), **kebab-case** for every other module (`game-logic.js`).
- **Descriptive names**: Long names are preferred for self-documentation. Avoid ambiguity.
- **Single responsibility**: Each file has one primary export (component or utilities).
- **Max 200 lines per file**: Split larger components into smaller focused ones.

## Svelte 5 Runes & JavaScript

### Rune Globals & eslint
Svelte 5 runes (`$state`, `$derived`, `$effect`, `$props`, `$bindable`, `$inspect`, `$host`) are declared as readonly globals in `eslint.config.mjs` to suppress "undefined variable" linter errors. They are usable in `.svelte` and `.svelte.js` files without import.

### State & Reactivity
- **$state**: For mutable local UI state (grid, crossed, booleans). `let grid = $state(...)`
- **$derived**: For computed values that auto-update when dependencies change. `const rowCompleteness = $derived(grid && crossed.length ? [...] : [])`
- **$effect**: For side effects (localStorage sync, detecting completed rows). Replaces React useEffect.
- **$props**: For destructuring component props. `let { called, textScale } = $props()`

### Reactive Store Files (`.svelte.js`)
Use the `.svelte.js` extension for modules that export rune-based reactive state (e.g., `settings-store.svelte.js`). This signals to bundlers and linters that the file uses Svelte 5 reactivity at module scope.

### Plain References (No Reactivity)
- Use regular `let` or `const` for timers, Sets, Maps (not reactive). Example: `let toastTimer = null; const celebratedRows = new Set();`

### Typing (JSDoc)
- Use JSDoc `@typedef {Object}` for prop types, JSDoc type annotations for functions.
- `jsconfig.json` has `checkJs: true`: `npm run check` type-checks the JSDoc, and CI runs it.
- Component props: `@typedef {Object} Props { ... }` then `/** @type {Props} */ let { ... } = $props()`
- Avoid `any`; use precise types (e.g., `number[][]` for grid).
- Generics: `@template T` for utility functions.

### Client-Only Architecture
- SvelteKit's `ssr: false` in `+layout.js` disables server rendering.
- All pages are client-only; no server-side data fetching.
- Use localStorage exclusively for persistence.

## CSS & Tailwind 4 Patterns

### Utilities
- Utility-first: `class="px-4 py-2 rounded-lg text-white"`.
- Responsive: `sm:`, `md:`, `lg:` prefixes for breakpoints.
- Unlayered rules in `app.css` win over Tailwind utilities, so an `animate-*` class from there cannot be changed with a utility or a `sm:` prefix; use a component `<style>` block.
- `wide:` is the side-by-side layout (1024px and up, or a phone held sideways).
- Dark mode: Explicit `@variant dark` in `app.css` declares the dark-mode selector; use `dark:bg-slate-800 dark:text-white`. Settings store toggles `<html class="dark">` rather than relying on `@media (prefers-color-scheme: dark)`.
- Animations: Custom keyframes in `app.css`, apply via `animate-fade-in`.

### Layout
- Flexbox for alignment: `flex flex-col items-center justify-center`.
- Grid for game boards: `.loto-grid { grid-template-columns: repeat(9, minmax(0, 1fr)); }`.
- Aspect ratio for square cells: `aspect-square`.

### Colour
Flat fills only, no gradients. Use the shared classes (`.btn-*`, `.token`, `.card-frame`) and the CSS variables in `app.css`; roles and values are in [design-guidelines.md](design-guidelines.md).

## localStorage Patterns

- Wrap every access in try/catch: storage can be blocked or full, and the app must keep working without it.
- Treat stored data as untrusted: cap its size, drop `__proto__` / `constructor`, validate the shape, and fall back to a default. `safeParse` in `game-logic.js` does this for the card.
- A new key must load fine from data saved before it existed.

**Key Pattern**: `{prefix}_{key}`; the app uses the prefix `loto`.

## Error Handling

- **Silent fallback**: JSON parse errors return null; caller checks for null.
- **No try-catch in render**: Keep logic in $effect or event handlers.
- **Confirmation dialogs**: `ConfirmDialog.svelte`, never `window.confirm()`, and only when something would be lost.

## Naming Conventions

| Pattern | Example | Usage |
|---------|---------|-------|
| camelCase | `handleCellClick`, `storagePrefix` | variables, functions, props |
| PascalCase | `PlayerBoard`, `MasterPanel` | components, types |
| UPPER_SNAKE | `STORAGE_KEY`, `NUM_ROWS` | constants |
| kebab-case | `game-logic.js` | module file names |

## Comment Style

- Document **why**, not **what**. The code shows what it does.
- Use `/** JSDoc */` for exported functions.
- Inline comments for logic the code cannot explain by itself, such as an ordering that must hold.

## Internal Navigation

- Use `asset()` (static files) and `resolve()` (routes) from `$app/paths` to preserve basePath across deployments. Their arguments don't start with `/` (route IDs passed to `resolve()` are the exception).
- Example: `<img src={asset("icons/icon-192.png")}>` resolves on both root (`""`) and subpath (`/loto`) builds.

## Import Organization

1. SvelteKit and app-library imports (`$app/paths`, `#lib/...`, always with the file extension)
2. Third-party imports
3. Local component/utility imports

```js
import { asset } from "$app/paths";
import { generateGrid, isRowComplete } from "#lib/game-logic.js";
import PlayerBoard from "#lib/PlayerBoard.svelte";
```

## Component Patterns

### Props Pattern
```svelte
<script>
  /**
   * @typedef {Object} Props
   * @property {number[]} called - drawn numbers in draw order
   */
  /** @type {Props} */
  let { called } = $props();
</script>
```

### Event Handlers
Use inline event handlers (`onclick`, `onkeydown`). Svelte 5 handles click delegation. Event objects automatically passed:
```svelte
<button onclick={() => handleCellClick(row, col)}>Click</button>
<div onkeydown={(e) => e.key === "Escape" && dismiss()}>Dialog</div>
```

## Testing

- **Framework**: Vitest, with happy-dom for modules that touch the DOM.
- **Location**: `src/lib/*.test.js`, beside the module.
- **Scripts**: `npm test` (run once), `npm run test:watch` (continuous).
- **Pattern**: put decisions in pure functions (`row-events.js`, `player-auto-cross.js`) and test those; cover the failure cases too (corrupt JSON, missing storage, a rejected `play()`).
- Components have no automated tests; check them in a browser at 320, 360, 390 and 1280px wide and on a phone held sideways, in light and dark.

## Configuration

### Environment Variables (code-server only)
- **VITE_DEV_PROFILE**: "codeserver" triggers proxy config.
- **CODESERVER_HOST**: Hostname for HMR.
- **CODESERVER_PORT**: Port (defaults to 3000).

Set in `.env.local` (not committed).

### Build Targets
- **adapter-static**: Generates static HTML + JS in `build/`.
- **basePath**: `/loto` for production GitHub Pages (`BUILD_PROFILE=gh`); `""` for local dev / generic static preview.
