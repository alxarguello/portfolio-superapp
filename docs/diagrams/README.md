# Diagrams

The SVGs in this directory are referenced from the top-level `README.md`. Each one ships in two forms:

| File | Purpose |
|---|---|
| `*.svg` | The rendered diagram. GitHub displays it inline in the README. The original `.excalidraw` JSON is embedded inside `<metadata>` so dragging the SVG into [excalidraw.com](https://excalidraw.com) restores the editable scene. |
| `*.excalidraw` | Excalidraw scene source (JSON). Open it directly in [excalidraw.com](https://excalidraw.com) (File → Open) to edit. |

## Workflow

### Editing a diagram visually

1. Open <https://excalidraw.com>
2. **File → Open** → pick the `*.excalidraw` file (or the `*.svg` — both round-trip)
3. Edit
4. **File → Save to** → save the `.excalidraw` source
5. **File → Export image** → SVG, untick "Background", tick "Embed scene", save as `*.svg`

The `.svg` and `.excalidraw` should both end up updated.

### Regenerating the initial layout from script

The script `scripts/build-diagrams.mjs` is the source-of-truth for the *initial* layout (positions, colors, sizes). Re-running it regenerates the `.excalidraw` JSON with seed-randomized element ids, which is fine for the in-tree files but will overwrite any visual refinements made in excalidraw.com. Treat the generator as the starting point; edits after that flow through the GUI.

```bash
node scripts/build-diagrams.mjs       # regenerate .excalidraw from source script
node scripts/render-diagrams.mjs      # re-render .excalidraw → .svg
```

### Why the rendered SVG isn't hand-drawn

The committed SVGs use clean lines, not the Excalidraw "hand-drawn" aesthetic. That's a deliberate trade-off documented in `scripts/render-diagrams.mjs`: rendering the hand-drawn version requires a browser DOM (canvas + fonts), which means a puppeteer or jsdom + node-canvas dependency. For three diagrams that almost never change, a 200-line pure-Node SVG emitter is more robust than a headless-browser dependency.

If you want the hand-drawn aesthetic, open the `.excalidraw` source in excalidraw.com and use **Export image → PNG** (with "Embed scene" ticked so round-trip still works) — that PNG is a drop-in replacement for the SVG in the README.

## Files

- `nav-handoff.{excalidraw,svg}` — the shell ↔ vertical navigation seam (`AppRoute` + `NavigationIntent`)
- `ota-pipeline.{excalidraw,svg}` — RN bundle signing + verification flow
- `module-graph.{excalidraw,svg}` — multi-module Gradle layout, simplified to a representative pattern
