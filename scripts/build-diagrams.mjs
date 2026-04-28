#!/usr/bin/env node
// Programmatically build the three Excalidraw scenes referenced from README.md.
//
// Why this is a build script and not hand-written JSON:
//   - Excalidraw element JSON is verbose (~25 fields per element with seeds,
//     versions, group ids, binding refs). Hand-rolling 50+ elements is error-
//     prone and the layout numbers drift every time anyone touches it.
//   - A script lets future-me (or a contributor) tweak coordinates and
//     regenerate. The .excalidraw output is the editable artifact; this
//     script is the source-of-truth for the initial layout.
//
// Output:
//   docs/diagrams/nav-handoff.excalidraw
//   docs/diagrams/ota-pipeline.excalidraw
//   docs/diagrams/module-graph.excalidraw
//
// To refine a generated scene visually:
//   1. Open https://excalidraw.com
//   2. File → Open → pick the .excalidraw file
//   3. Refine, then File → Save (overwrites the source) or Export → PNG/SVG
//
// To regenerate from this script after edits to layout constants here:
//   node scripts/build-diagrams.mjs

import { writeFileSync, mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const OUT_DIR = resolve(ROOT, "docs/diagrams");
mkdirSync(OUT_DIR, { recursive: true });

// ---------- element factories ------------------------------------------------

let _seq = 0;
const id = (prefix = "el") => `${prefix}-${(_seq++).toString(36).padStart(4, "0")}`;
const seed = () => Math.floor(Math.random() * 2 ** 31);

function baseElement(overrides) {
    return {
        id: id(),
        x: 0,
        y: 0,
        width: 0,
        height: 0,
        angle: 0,
        strokeColor: "#1e1e1e",
        backgroundColor: "transparent",
        fillStyle: "solid",
        strokeWidth: 2,
        strokeStyle: "solid",
        roughness: 1,
        opacity: 100,
        groupIds: [],
        frameId: null,
        index: null,
        roundness: { type: 3 },
        seed: seed(),
        version: 1,
        versionNonce: seed(),
        isDeleted: false,
        boundElements: [],
        updated: Date.now(),
        link: null,
        locked: false,
        ...overrides,
    };
}

function rect({ x, y, w, h, fill = "#e7f5ff", stroke = "#1864ab", id: customId }) {
    return baseElement({
        type: "rectangle",
        x, y,
        width: w,
        height: h,
        backgroundColor: fill,
        strokeColor: stroke,
        fillStyle: "solid",
        ...(customId ? { id: customId } : {}),
    });
}

function diamond({ x, y, w, h, fill = "#fff3bf", stroke = "#e67700" }) {
    return baseElement({
        type: "diamond",
        x, y,
        width: w,
        height: h,
        backgroundColor: fill,
        strokeColor: stroke,
        fillStyle: "solid",
    });
}

function text({ x, y, w, h, content, size = 16, align = "center", color = "#1e1e1e", containerId = null }) {
    return baseElement({
        type: "text",
        x, y,
        width: w,
        height: h,
        text: content,
        originalText: content,
        fontSize: size,
        fontFamily: 1,  // Virgil (hand-drawn)
        textAlign: align,
        verticalAlign: "middle",
        baseline: Math.round(size * 0.85),
        lineHeight: 1.25,
        strokeColor: color,
        roundness: null,
        containerId,
    });
}

function arrow({ from, to, label, dashed = false, curve = 0 }) {
    // from / to are { id, x, y, w, h, side } where side ∈ "right","left","top","bottom"
    const start = anchor(from);
    const end = anchor(to);
    const points = [[0, 0], [end.x - start.x, end.y - start.y]];
    if (curve !== 0) {
        // Insert a control point offset perpendicular to the segment
        const midX = (end.x - start.x) / 2;
        const midY = (end.y - start.y) / 2;
        const dx = end.x - start.x;
        const dy = end.y - start.y;
        const len = Math.sqrt(dx * dx + dy * dy) || 1;
        const nx = -dy / len;
        const ny = dx / len;
        points.splice(1, 0, [midX + nx * curve, midY + ny * curve]);
    }
    const arrowEl = baseElement({
        type: "arrow",
        x: start.x,
        y: start.y,
        width: Math.abs(end.x - start.x),
        height: Math.abs(end.y - start.y),
        points,
        lastCommittedPoint: null,
        startBinding: { elementId: from.id, focus: 0, gap: 4 },
        endBinding: { elementId: to.id, focus: 0, gap: 4 },
        startArrowhead: null,
        endArrowhead: "arrow",
        strokeStyle: dashed ? "dashed" : "solid",
        strokeColor: "#495057",
        strokeWidth: 1.5,
        roundness: { type: 2 },
    });
    return { arrowEl, label, start, end };
}

function anchor({ id, x, y, w, h, side }) {
    switch (side) {
        case "right":  return { id, x: x + w, y: y + h / 2 };
        case "left":   return { id, x,         y: y + h / 2 };
        case "top":    return { id, x: x + w / 2, y };
        case "bottom":
        default:       return { id, x: x + w / 2, y: y + h };
    }
}

function arrowLabel({ arrowEl, label, start, end }) {
    if (!label) return null;
    const cx = (start.x + end.x) / 2;
    const cy = (start.y + end.y) / 2;
    return text({
        x: cx - label.length * 4,
        y: cy - 14,
        w: label.length * 8 + 16,
        h: 22,
        content: label,
        size: 12,
        color: "#495057",
    });
}

// Helper that boxes a label inside a rectangle (binds text to rect for layout).
function labeledBox({ x, y, w, h, content, fill, stroke, fontSize = 16 }) {
    const r = rect({ x, y, w, h, fill, stroke });
    const t = text({
        x, y,
        w, h,
        content,
        size: fontSize,
        containerId: r.id,
    });
    r.boundElements = [{ id: t.id, type: "text" }];
    return { box: r, label: t, x, y, w, h, id: r.id };
}

function scene(elements) {
    return {
        type: "excalidraw",
        version: 2,
        source: "scripts/build-diagrams.mjs",
        elements,
        appState: {
            gridSize: null,
            viewBackgroundColor: "#ffffff",
        },
        files: {},
    };
}

function writeScene(name, elements) {
    const file = resolve(OUT_DIR, `${name}.excalidraw`);
    writeFileSync(file, JSON.stringify(scene(elements), null, 2));
    console.log(`wrote ${file}  (${elements.length} elements)`);
}

// ---------- diagram 1: hybrid navigation handoff -----------------------------

function buildNavHandoff() {
    _seq = 0;
    const els = [];

    // Shell at the top center
    const shell = labeledBox({
        x: 280, y: 40, w: 280, h: 80,
        content: "Shell NavHost\n(6 AppRoute sealed objects)",
        fill: "#d0ebff", stroke: "#1864ab",
    });
    els.push(shell.box, shell.label);

    // Six verticals in a row below
    const verticals = ["Send Money", "Payment", "Shop", "Contacts", "Trading", "Settings"];
    const vBoxes = [];
    const vY = 240;
    const vW = 130;
    const vH = 60;
    const startX = 40;
    const gapX = 30;
    verticals.forEach((name, i) => {
        const vx = startX + i * (vW + gapX);
        const v = labeledBox({
            x: vx, y: vY, w: vW, h: vH,
            content: `${name}\nprivate NavHost`,
            fill: "#fff5f5", stroke: "#c92a2a",
            fontSize: 13,
        });
        els.push(v.box, v.label);
        vBoxes.push(v);
    });

    // Shell → each vertical, label only on the first arrow (avoids visual noise)
    vBoxes.forEach((v, i) => {
        const a = arrow({
            from:  { id: shell.id, x: shell.x, y: shell.y, w: shell.w, h: shell.h, side: "bottom" },
            to:    { id: v.id,     x: v.x,     y: v.y,     w: v.w,     h: v.h,     side: "top" },
        });
        els.push(a.arrowEl);
        if (i === 0) {
            // Single shared label centered above the vertical row
            els.push(text({
                x: 200, y: 175,
                w: 280, h: 22,
                content: "NavigationIntent (one per vertical)",
                size: 13, color: "#1864ab",
            }));
        }
    });

    // Cross-vertical: Contacts → Send Money
    const contacts = vBoxes[3];
    const sendMoney = vBoxes[0];
    const cross = arrow({
        from: { id: contacts.id,  x: contacts.x,  y: contacts.y,  w: contacts.w,  h: contacts.h,  side: "bottom" },
        to:   { id: sendMoney.id, x: sendMoney.x, y: sendMoney.y, w: sendMoney.w, h: sendMoney.h, side: "bottom" },
        dashed: true,
        curve: 60,
    });
    els.push(cross.arrowEl);
    els.push(text({
        x: 220, y: 360,
        w: 280, h: 22,
        content: "NavigationIntent.SendTo (cross-vertical)",
        size: 12, color: "#5c0099",
    }));

    writeScene("nav-handoff", els);
}

// ---------- diagram 2: OTA bundle pipeline -----------------------------------

function buildOtaPipeline() {
    _seq = 0;
    const els = [];

    // Left column: bundle.js + private key inputs
    const bundle = labeledBox({
        x: 40, y: 60, w: 160, h: 60,
        content: "bundle.js",
        fill: "#fff9db", stroke: "#e67700",
    });
    els.push(bundle.box, bundle.label);

    const key = labeledBox({
        x: 40, y: 160, w: 160, h: 60,
        content: "RSA private key\n(scripts/sign-bundles.sh)",
        fill: "#ffe0e9", stroke: "#a61e4d", fontSize: 13,
    });
    els.push(key.box, key.label);

    // Sig output
    const sig = labeledBox({
        x: 280, y: 110, w: 140, h: 60,
        content: "bundle.sig",
        fill: "#fff9db", stroke: "#e67700",
    });
    els.push(sig.box, sig.label);

    els.push(arrow({
        from: { id: bundle.id, x: bundle.x, y: bundle.y, w: bundle.w, h: bundle.h, side: "right" },
        to:   { id: sig.id,    x: sig.x,    y: sig.y,    w: sig.w,    h: sig.h,    side: "left" },
    }).arrowEl);
    els.push(arrow({
        from: { id: key.id, x: key.x, y: key.y, w: key.w, h: key.h, side: "right" },
        to:   { id: sig.id, x: sig.x, y: sig.y, w: sig.w, h: sig.h, side: "left" },
    }).arrowEl);

    // BundleLoader
    const loader = labeledBox({
        x: 500, y: 110, w: 180, h: 60,
        content: "BundleLoader\nresolve",
        fill: "#d3f9d8", stroke: "#2b8a3e",
    });
    els.push(loader.box, loader.label);
    const a1 = arrow({
        from: { id: sig.id,    x: sig.x,    y: sig.y,    w: sig.w,    h: sig.h,    side: "right" },
        to:   { id: loader.id, x: loader.x, y: loader.y, w: loader.w, h: loader.h, side: "left" },
        label: "asset or OTA",
    });
    els.push(a1.arrowEl);

    // SignatureVerifier
    const verifier = labeledBox({
        x: 760, y: 110, w: 200, h: 60,
        content: "SignatureVerifier\n(public key in native binary)",
        fill: "#d0ebff", stroke: "#1864ab", fontSize: 13,
    });
    els.push(verifier.box, verifier.label);
    els.push(arrow({
        from: { id: loader.id,   x: loader.x,   y: loader.y,   w: loader.w,   h: loader.h,   side: "right" },
        to:   { id: verifier.id, x: verifier.x, y: verifier.y, w: verifier.w, h: verifier.h, side: "left" },
    }).arrowEl);

    // Two outcomes
    const view = labeledBox({
        x: 1020, y: 50, w: 180, h: 60,
        content: "ReactRootView\n(renders bundle)",
        fill: "#d3f9d8", stroke: "#2b8a3e", fontSize: 13,
    });
    els.push(view.box, view.label);
    const aOk = arrow({
        from: { id: verifier.id, x: verifier.x, y: verifier.y, w: verifier.w, h: verifier.h, side: "right" },
        to:   { id: view.id,     x: view.x,     y: view.y,     w: view.w,     h: view.h,     side: "left" },
        label: "verified",
    });
    els.push(aOk.arrowEl);

    const fallback = labeledBox({
        x: 1020, y: 170, w: 180, h: 60,
        content: "fallback to APK asset",
        fill: "#ffe0e9", stroke: "#a61e4d", fontSize: 13,
    });
    els.push(fallback.box, fallback.label);
    const aBad = arrow({
        from: { id: verifier.id, x: verifier.x, y: verifier.y, w: verifier.w, h: verifier.h, side: "right" },
        to:   { id: fallback.id, x: fallback.x, y: fallback.y, w: fallback.w, h: fallback.h, side: "left" },
        label: "rejected",
        dashed: true,
    });
    els.push(aBad.arrowEl);

    // Inline arrow labels
    [a1, aOk, aBad].forEach(a => {
        const lab = arrowLabel(a);
        if (lab) els.push(lab);
    });

    writeScene("ota-pipeline", els);
}

// ---------- diagram 3: module dependency graph (simplified pattern) ----------

function buildModuleGraph() {
    _seq = 0;
    const els = [];

    // app at the top
    const app = labeledBox({
        x: 380, y: 40, w: 240, h: 70,
        content: ":app\n(Compose shell + Hilt graph)",
        fill: "#d0ebff", stroke: "#1864ab",
    });
    els.push(app.box, app.label);

    // ONE representative vertical (sendmoney) + a "× 5 more" sibling badge
    const vertical = labeledBox({
        x: 80, y: 200, w: 220, h: 60,
        content: ":vertical:sendmoney",
        fill: "#fff5f5", stroke: "#c92a2a",
    });
    els.push(vertical.box, vertical.label);

    const moreVerticals = labeledBox({
        x: 80, y: 290, w: 220, h: 50,
        content: "× 5 more :vertical:* modules\n(payment, shop, contacts, trading, settings)",
        fill: "#f8f9fa", stroke: "#868e96", fontSize: 12,
    });
    els.push(moreVerticals.box, moreVerticals.label);

    // -impl libs
    const storageImpl = labeledBox({
        x: 720, y: 200, w: 220, h: 60,
        content: ":lib:storage-impl",
        fill: "#fff3bf", stroke: "#e67700",
    });
    els.push(storageImpl.box, storageImpl.label);

    const moreImpls = labeledBox({
        x: 720, y: 290, w: 220, h: 50,
        content: "× 3 more :lib:*-impl\n(navigation, auth, network)",
        fill: "#f8f9fa", stroke: "#868e96", fontSize: 12,
    });
    els.push(moreImpls.box, moreImpls.label);

    // app → vertical, app → impl
    els.push(arrow({
        from: { id: app.id,      x: app.x,      y: app.y,      w: app.w,      h: app.h,      side: "bottom" },
        to:   { id: vertical.id, x: vertical.x, y: vertical.y, w: vertical.w, h: vertical.h, side: "top" },
    }).arrowEl);
    els.push(arrow({
        from: { id: app.id,         x: app.x,         y: app.y,         w: app.w,         h: app.h,         side: "bottom" },
        to:   { id: storageImpl.id, x: storageImpl.x, y: storageImpl.y, w: storageImpl.w, h: storageImpl.h, side: "top" },
    }).arrowEl);

    // Shared libs row (api modules every vertical depends on)
    const shared = [
        { name: ":lib:navigation-api\n(pure Kotlin)", x: 40 },
        { name: ":lib:rn-bridge",                     x: 280 },
        { name: ":lib:observability",                 x: 520 },
        { name: ":lib:feature-flags",                 x: 760 },
    ];
    const sharedBoxes = shared.map(s =>
        labeledBox({
            x: s.x, y: 440, w: 220, h: 60,
            content: s.name,
            fill: "#e3fafc", stroke: "#0c8599", fontSize: 13,
        })
    );
    sharedBoxes.forEach(b => { els.push(b.box, b.label); });

    // vertical → each shared lib
    sharedBoxes.forEach(b => {
        els.push(arrow({
            from: { id: vertical.id, x: vertical.x, y: vertical.y, w: vertical.w, h: vertical.h, side: "bottom" },
            to:   { id: b.id,         x: b.x,         y: b.y,         w: b.w,         h: b.h,         side: "top" },
        }).arrowEl);
    });

    // -impl → matching -api (one example: storage-impl → storage-api)
    const storageApi = labeledBox({
        x: 1000, y: 440, w: 220, h: 60,
        content: ":lib:storage-api",
        fill: "#e3fafc", stroke: "#0c8599",
    });
    els.push(storageApi.box, storageApi.label);
    els.push(arrow({
        from: { id: storageImpl.id, x: storageImpl.x, y: storageImpl.y, w: storageImpl.w, h: storageImpl.h, side: "bottom" },
        to:   { id: storageApi.id,  x: storageApi.x,  y: storageApi.y,  w: storageApi.w,  h: storageApi.h,  side: "top" },
    }).arrowEl);

    // Caption explaining the simplification
    els.push(text({
        x: 40, y: 540,
        w: 1200, h: 30,
        content: "Pattern shown for one vertical + one -impl/-api pair. Every vertical depends on the four shared :lib:* modules. Each -impl module depends on its matching -api.",
        size: 13, align: "left", color: "#495057",
    }));

    writeScene("module-graph", els);
}

// ---------- main -------------------------------------------------------------

buildNavHandoff();
buildOtaPipeline();
buildModuleGraph();
console.log("done.");
