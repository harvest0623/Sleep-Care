import fs from 'node:fs';
import path from 'node:path';

const dir = 'd:/Coding/Sleep-System/apps/user-web/src/views';
const found = [];
for (const file of fs.readdirSync(dir)) {
    if (!file.endsWith('.vue')) continue;
    const source = fs.readFileSync(path.join(dir, file), 'utf8');
    const names = [...source.matchAll(/const\s+(\w+)\s*=\s*computed\(/g)].map((m) => m[1]);
    for (const name of names) {
        const regex = new RegExp(`(^|[^\\w.])${name}\\s*\\(`);
        if (regex.test(source)) {
            found.push(`${file}: ${name}`);
        }
    }
}
console.log(found.length ? found.join('\n') : 'no suspicious computed call');
