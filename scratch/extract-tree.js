const fs = require('fs');
const path = require('path');

const dir = path.join(__dirname, 'design');
const outDir = path.join(__dirname, 'tree');
fs.mkdirSync(outDir, { recursive: true });

function round(v) {
    return typeof v === 'number' ? Math.round(v * 10) / 10 : v;
}

function pick(node, depth, lines) {
    const skipKeys = new Set(['children', '$widthType', '$heightType', 'id']);
    const parts = [];
    parts.push(node.type || 'node');
    if (node.name) parts.push(`"${node.name}"`);
    const size = [];
    if (node.width !== undefined) size.push(`w=${round(node.width)}`);
    if (node.height !== undefined) size.push(`h=${round(node.height)}`);
    if (size.length) parts.push(size.join(' '));
    if (node.layout) {
        let l = `layout=${node.layout}`;
        if (node.gap !== undefined) l += ` gap=${round(node.gap)}`;
        if (node.padding !== undefined) l += ` pad=${JSON.stringify(node.padding)}`;
        if (node.alignItems && node.alignItems !== 'start') l += ` align=${node.alignItems}`;
        if (node.justifyContent && node.justifyContent !== 'start') l += ` justify=${node.justifyContent}`;
        parts.push(l);
    }
    if (node.fills && node.fills !== 'rgba(0, 0, 0, 0)') parts.push(`bg=${node.fills}`);
    if (node.stroke && node.stroke.fills && node.stroke.fills !== 'rgba(0, 0, 0, 0)') {
        parts.push(`border=${node.stroke.thickness || 1}px ${node.stroke.fills}`);
    }
    if (node.cornerRadius) parts.push(`r=${JSON.stringify(node.cornerRadius)}`);
    if (node.shadow) parts.push(`shadow=${JSON.stringify(node.shadow)}`);
    if (node.opacity !== undefined && node.opacity !== 1) parts.push(`opacity=${node.opacity}`);
    if (node.content !== undefined) parts.push(`text=${JSON.stringify(node.content)}`);
    if (node.fontFill) parts.push(`color=${node.fontFill}`);
    if (node.fontSize) parts.push(`fs=${node.fontSize}`);
    if (node.fontWeight && node.fontWeight !== 400) parts.push(`fw=${node.fontWeight}`);
    if (node.fontFamily && node.fontFamily !== 'Noto Sans SC') parts.push(`ff=${node.fontFamily}`);
    if (node.lineHeight) parts.push(`lh=${round(node.lineHeight)}`);
    if (node.letterSpacing) parts.push(`ls=${round(node.letterSpacing)}`);
    if (node.textAlign && node.textAlign !== 'left') parts.push(`ta=${node.textAlign}`);
    if (node.image) parts.push(`image=${JSON.stringify(node.image)}`);
    if (node.styles && node.styles.length) parts.push(`styles=${JSON.stringify(node.styles)}`);
    lines.push(`${'  '.repeat(depth)}- ${parts.join(' | ')}`);
    if (Array.isArray(node.children)) {
        for (const child of node.children) pick(child, depth + 1, lines);
    }
}

const files = process.argv.slice(2);
const list = files.length ? files : fs.readdirSync(dir).filter(f => f.endsWith('.json'));
for (const file of list) {
    const raw = fs.readFileSync(path.join(dir, file), 'utf8').replace(/^\uFEFF/, '');
    let outer;
    try {
        outer = JSON.parse(raw);
    } catch (e) {
        console.error(`parse outer fail ${file}: ${e.message}`);
        continue;
    }
    let inner;
    try {
        inner = JSON.parse(outer.content[0].text);
    } catch (e) {
        console.error(`parse inner fail ${file}: ${e.message}`);
        continue;
    }
    const layers = inner.result || [];
    const lines = [];
    for (const layer of layers) {
        if (layer.layer_data) pick(layer.layer_data, 0, lines);
    }
    const outFile = path.join(outDir, file.replace('.json', '.txt'));
    fs.writeFileSync(outFile, lines.join('\n'), 'utf8');
    console.log(`${file} -> ${lines.length} lines`);
}
