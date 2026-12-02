const base = 'http://127.0.0.1:8080/api';

async function call(path, options = {}) {
    const response = await fetch(base + path, {
        ...options,
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }
    });
    const text = await response.text();
    let json;
    try {
        json = JSON.parse(text);
    } catch (error) {
        json = { raw: text.slice(0, 200) };
    }
    return { status: response.status, code: json.code, message: json.message, data: json.data };
}

const captcha = await call('/user/auth/captcha', {
    method: 'POST',
    body: JSON.stringify({ phone: '13888992046' })
});
const login = await call('/user/auth/login', {
    method: 'POST',
    body: JSON.stringify({ phone: '13888992046', code: captcha.data?.devCode || '123456' })
});
console.log('login', login.status, login.code, login.message);
if (login.code !== 200) {
    process.exit(1);
}
const token = login.data.token;
const auth = { Authorization: `Bearer ${token}` };

const gets = [
    '/pc/home',
    '/pc/sleep/daily',
    '/pc/sleep/records',
    '/pc/sleep/trend?days=30',
    '/pc/sleep/trend/summary?days=7',
    '/pc/sleep/calendar',
    '/pc/sleep/weekly',
    '/pc/sounds/categories',
    '/pc/sounds',
    '/pc/sounds/1',
    '/pc/play-history',
    '/pc/articles/categories',
    '/pc/articles',
    '/pc/articles/1',
    '/pc/favorites',
    '/pc/faqs',
    '/pc/mixes',
    '/pc/search?keyword=雨',
    '/pc/plans',
    '/pc/plans/mine',
    '/pc/plans/1',
    '/pc/assessments',
    '/pc/assessments/1',
    '/pc/assessments/records',
    '/pc/therapists',
    '/pc/therapists/1',
    '/pc/appointments',
    '/pc/products',
    '/pc/products/1',
    '/pc/cart',
    '/pc/orders',
    '/pc/orders/1',
    '/pc/member/plans',
    '/pc/posts',
    '/pc/posts/topics',
    '/pc/posts/1',
    '/pc/messages',
    '/pc/messages/unread',
    '/pc/profile'
];

for (const path of gets) {
    const result = await call(path, { headers: auth });
    const preview = JSON.stringify(result.data)?.slice(0, 90);
    console.log(`${result.code === 200 ? 'OK ' : 'FAIL'} ${path} [${result.status}/${result.code}] ${result.code === 200 ? preview : result.message}`);
}
