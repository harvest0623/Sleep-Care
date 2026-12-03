/**
 * 声音库音频资源映射：将声音条目对应到 public/audio 下的真实音频
 */
const AUDIO_BY_ID: Record<number, string> = {
    1: 'rain',
    2: 'breath',
    3: 'fire',
    4: 'ocean',
    5: 'forest',
    6: 'piano',
    7: 'breath',
    8: 'water',
    9: 'pink',
    10: 'chimes',
    11: 'drone',
    12: 'city-rain',
    13: 'drone',
    14: 'water'
}

const AUDIO_BY_CATEGORY: Record<string, string> = {
    自然声: 'ocean',
    白噪音: 'pink',
    冥想: 'drone',
    故事: 'drone',
    助眠音乐: 'piano'
}

const AUDIO_BY_TAG: Array<[string, string]> = [
    ['雨', 'rain'],
    ['海', 'ocean'],
    ['森林', 'forest'],
    ['壁炉', 'fire'],
    ['钢琴', 'piano'],
    ['风铃', 'chimes'],
    ['呼吸', 'breath'],
    ['溪', 'water'],
    ['水', 'water'],
    ['噪音', 'pink']
]

export function soundAudioUrl(sound: { id?: number | string; category?: string; tags?: string } | null): string {
    if (!sound) {
        return `${import.meta.env.BASE_URL}audio/pink.wav`
    }
    const id = Number(sound.id)
    let name = AUDIO_BY_ID[id] || AUDIO_BY_CATEGORY[sound.category || '']
    if (!name && sound.tags) {
        for (const [keyword, track] of AUDIO_BY_TAG) {
            if (sound.tags.includes(keyword)) {
                name = track
                break
            }
        }
    }
    return `${import.meta.env.BASE_URL}audio/${name || 'pink'}.wav`
}
