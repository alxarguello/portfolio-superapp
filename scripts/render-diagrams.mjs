#!/usr/bin/env node
// Render docs/diagrams/*.excalidraw → docs/diagrams/*.svg.
//
// Why pure-node SVG instead of Excalidraw's own renderer:
//   - The native Excalidraw exporter requires a browser DOM (canvas + fonts).
//     Running it in CI means puppeteer or jsdom + node-canvas, both of which
//     are heavyweight (~200MB+) and prone to font-loading failures on cold
//     CI runners.
//   - The diagrams here are intentionally simple: rectangles, diamonds, text,
//     and arrows. A 200-line emitter is more robust than a headless-browser
//     dependency and gives identical output every run.
//   - The trade-off is we lose the Excalidraw "hand-drawn" aesthetic in the
//     committed SVG. The .excalidraw source is preserved alongside, so anyone
//     who wants the hand-drawn look can open the source in excalidraw.com and
//     re-export.
//
// The output SVGs embed the original .excalidraw JSON in a <metadata>
// element so dragging the SVG back into excalidraw.com restores the editable
// scene — same round-trip property as a native .excalidraw.svg export.

import { readFileSync, writeFileSync, readdirSync } from "node:fs";
import { dirname, resolve, basename } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const DIAGRAMS_DIR = resolve(ROOT, "docs/diagrams");

// ---------- SVG primitives ---------------------------------------------------

function svgEscape(s) {
    return String(s)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;");
}

function emitRect(el) {
    const rx = el.roundness ? 8 : 0;
    return `<rect x="${el.x}" y="${el.y}" width="${el.width}" height="${el.height}" rx="${rx}" ` +
           `fill="${el.backgroundColor || "transparent"}" stroke="${el.strokeColor}" ` +
           `stroke-width="${el.strokeWidth}" />`;
}

function emitDiamond(el) {
    const cx = el.x + el.width / 2;
    const cy = el.y + el.height / 2;
    const points = [
        [cx, el.y],
        [el.x + el.width, cy],
        [cx, el.y + el.height],
        [el.x, cy],
    ].map(([x, y]) => `${x},${y}`).join(" ");
    return `<polygon points="${points}" fill="${el.backgroundColor || "transparent"}" ` +
           `stroke="${el.strokeColor}" stroke-width="${el.strokeWidth}" />`;
}

function emitText(el) {
    // Excalidraw text wraps at the container width via newlines in the text
    // string itself. We honor that by emitting one <tspan> per line, vertically
    // centered within the element's bounding box.
    const lines = String(el.text || "").split("\n");
    const lineH = el.fontSize * (el.lineHeight || 1.25);
    const totalH = lines.length * lineH;
    const cx = el.x + el.width / 2;
    const cy = el.y + el.height / 2 - totalH / 2 + el.fontSize * 0.85;
    return lines.map((line, i) =>
        `<text x="${cx}" y="${cy + i * lineH}" font-size="${el.fontSize}" ` +
        `font-family="Helvetica, Arial, sans-serif" text-anchor="middle" ` +
        `fill="${el.strokeColor || "#1e1e1e"}">${svgEscape(line)}</text>`
    ).join("");
}

function emitArrow(el) {
    // points are relative to el.x/el.y. Build a polyline from those, then
    // append a triangular arrowhead at the last segment's endpoint.
    const pts = (el.points || []).map(([dx, dy]) => [el.x + dx, el.y + dy]);
    if (pts.length < 2) return "";

    const polylinePoints = pts.map(([x, y]) => `${x},${y}`).join(" ");
    const dashAttr = el.strokeStyle === "dashed" ? ` stroke-dasharray="6,5"` : "";
    const polyline = `<polyline points="${polylinePoints}" fill="none" ` +
        `stroke="${el.strokeColor}" stroke-width="${el.strokeWidth}"${dashAttr} ` +
        `stroke-linecap="round" stroke-linejoin="round" />`;

    // Arrowhead at the last segment. Compute a small triangle.
    if (el.endArrowhead === "arrow") {
        const [px, py] = pts[pts.length - 2];
        const [ex, ey] = pts[pts.length - 1];
        const dx = ex - px;
        const dy = ey - py;
        const len = Math.sqrt(dx * dx + dy * dy) || 1;
        const ux = dx / len;
        const uy = dy / len;
        const headLen = 12;
        const headWidth = 6;
        const baseX = ex - ux * headLen;
        const baseY = ey - uy * headLen;
        const leftX = baseX + uy * headWidth;
        const leftY = baseY - ux * headWidth;
        const rightX = baseX - uy * headWidth;
        const rightY = baseY + ux * headWidth;
        const head = `<polygon points="${ex},${ey} ${leftX},${leftY} ${rightX},${rightY}" ` +
            `fill="${el.strokeColor}" />`;
        return polyline + head;
    }
    return polyline;
}

function emitElement(el) {
    if (el.isDeleted) return "";
    switch (el.type) {
        case "rectangle":  return emitRect(el);
        case "diamond":    return emitDiamond(el);
        case "text":       return emitText(el);
        case "arrow":      return emitArrow(el);
        case "line":       return emitArrow(el);  // close enough for our shapes
        default:           return `<!-- unsupported element: ${el.type} -->`;
    }
}

// ---------- bounding box -----------------------------------------------------

function bbox(elements) {
    let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
    for (const el of elements) {
        if (el.isDeleted) continue;
        if (el.type === "arrow" || el.type === "line") {
            for (const [dx, dy] of el.points || []) {
                minX = Math.min(minX, el.x + dx);
                minY = Math.min(minY, el.y + dy);
                maxX = Math.max(maxX, el.x + dx);
                maxY = Math.max(maxY, el.y + dy);
            }
        } else {
            minX = Math.min(minX, el.x);
            minY = Math.min(minY, el.y);
            maxX = Math.max(maxX, el.x + (el.width || 0));
            maxY = Math.max(maxY, el.y + (el.height || 0));
        }
    }
    if (!isFinite(minX)) return { x: 0, y: 0, w: 100, h: 100 };
    const pad = 24;
    return {
        x: minX - pad,
        y: minY - pad,
        w: maxX - minX + pad * 2,
        h: maxY - minY + pad * 2,
    };
}

// ---------- main -------------------------------------------------------------

function render(file) {
    const source = readFileSync(file, "utf8");
    const scene = JSON.parse(source);
    const { x, y, w, h } = bbox(scene.elements);
    const bg = scene.appState?.viewBackgroundColor || "#ffffff";

    // Render arrows first so labels stay on top.
    const arrows = scene.elements.filter(e => e.type === "arrow" || e.type === "line");
    const shapes = scene.elements.filter(e => e.type === "rectangle" || e.type === "diamond");
    const texts  = scene.elements.filter(e => e.type === "text");

    const body = [
        ...arrows.map(emitElement),
        ...shapes.map(emitElement),
        ...texts.map(emitElement),
    ].join("\n  ");

    // Embed the source JSON in <metadata> so excalidraw.com can re-import the
    // SVG and recover the editable scene.
    const metadata = `<metadata>${svgEscape(source)}</metadata>`;

    const svg =
`<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" viewBox="${x} ${y} ${w} ${h}" ` +
        `width="${w}" height="${h}" preserveAspectRatio="xMidYMid meet">
  <rect x="${x}" y="${y}" width="${w}" height="${h}" fill="${bg}" />
  ${body}
  ${metadata}
</svg>
`;
    const out = file.replace(/\.excalidraw$/, ".svg");
    writeFileSync(out, svg);
    console.log(`rendered ${basename(out)}  (${(svg.length / 1024).toFixed(1)} KB)`);
    return out;
}

const files = readdirSync(DIAGRAMS_DIR)
    .filter(f => f.endsWith(".excalidraw"))
    .map(f => resolve(DIAGRAMS_DIR, f));

if (files.length === 0) {
    console.error("No .excalidraw files in", DIAGRAMS_DIR);
    console.error("Run scripts/build-diagrams.mjs first.");
    process.exit(1);
}

for (const f of files) render(f);
console.log("done.");
