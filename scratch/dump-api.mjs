import fs from 'node:fs';

const base = 'http://127.0.0.1:8080/api';

async function call(path, options = {}) {
    const response = await fetch(base + path, {
        ...options,
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }
    });
    const text = await response.text();
    try {
        return JSON.parse(text);
    } catch (error) {
        return { raw: text.slice(0, 300) };
    }
}

const captcha = await call('/user/auth/captcha', { method: 'POST', body: JSON.stringify({ phone: '13888992046' }) });
const login = await call('/user/auth/login', { method: 'POST', body: JSON.stringify({ phone: '13888992046', code: captcha.data?.devCode || '123456' }) });
const token = login.data.token;
const auth = { Authorization: `Bearer ${token}` };

const items = {
    'plans-mine': '/pc/plans/mine',
    'plans': '/pc/plans',
    'plan-1': '/pc/plans/1',
    'assessments': '/pc/assessments',
    'assessment-1': '/pc/assessments/1',
    'assessment-records': '/pc/assessments/records',
    'assessment-record-1': '/pc/assessments/records/1',
    'therapists': '/pc/therapists',
    'therapist-1': '/pc/therapists/1',
    'appointments': '/pc/appointments',
    'products': '/pc/products',
    'product-1': '/pc/products/1',
    'cart': '/pc/cart',
    'orders': '/pc/orders',
    'order-1': '/pc/orders/1',
    'member-plans': '/pc/member/plans',
    'posts': '/pc/posts',
    'topics': '/pc/posts/topics',
    'post-1': '/pc/posts/1',
    'messages': '/pc/messages',
    'profile': '/pc/profile',
    'favorites': '/pc/favorites',
    'mixes': '/pc/mixes',
    'faqs': '/pc/faqs',
    'articles': '/pc/articles',
    'article-1': '/pc/articles/1',
    'sounds': '/pc/sounds',
    'play-history': '/pc/play-history',
    'home': '/pc/home',
    'trend-summary': '/pc/sleep/trend/summary?days=7',
    'weekly': '/pc/sleep/weekly',
    'consult-1': '/pc/appointments/1/messages'
};

fs.mkdirSync('d:/Coding/Sleep-System/scratch/api', { recursive: true });
for (const [name, path] of Object.entries(items)) {
    const result = await call(path, { headers: auth });
    fs.writeFileSync(`d:/Coding/Sleep-System/scratch/api/${name}.json`, JSON.stringify(result, null, 2));
    console.log(name, result.code);
}
