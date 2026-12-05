# Local Audio & Literary Lexicon Assets License (`ASSET_LICENSE.md`)

All local ambient sound, instrumental music, and literary lexicon assets bundled in **সাহিত্যের ইচ্ছেঘুড়ি (Sahityer Iccheghuri)** (`app/src/main/res/raw/`, `app/src/main/assets/audio/`, and `app/src/main/assets/data/`) are 100% original, verified, and licensed under **CC0 1.0 Universal (Public Domain Dedication)** with zero third-party copyright restrictions.

## License & Tooling Verification
- **Composition & Audio Waveform License**: **CC0 1.0 Universal (Public Domain Dedication) / 100% Original In-House Mathematical Synthesis**
- **Synthesis Generator**: Python 3.11 standard library (`math`, `struct`, `wave`) — PSF License (permissive; imposes zero restrictions on generated output data)
- **MP3 Encoder & Codec**: `FFmpeg 4.4.2` (`Lavc58.134.100 libmp3lame`, 22,050 Hz, 64 kbps Mono, metadata stripped via `-map_metadata -1`). Note: All MPEG-1 Audio Layer 3 (MP3) software patents expired worldwide in April 2017, and encoding original PCM waveforms via `ffmpeg`/`libmp3lame` places zero copyright or licensing obligations on the resulting `.mp3` files.
- **Attribution Required**: No
- **Commercial & Google Play Store Distribution**: Permitted without restriction
- **External Network / API Dependency**: None (100% Offline Local Playback & Lookup)

---

## 1. Nature Ambient Sounds (`app/src/main/res/raw/`)

1. `app/src/main/res/raw/ambient_rain.wav`
   - **Description**: Soft pink/brown-filtered rainfall acoustic texture (`🌧️ বৃষ্টি`)
   - **Format**: PCM WAV, 16,000 Hz, 16-bit Mono, Seamless Loop
   - **Size**: `184,044 bytes` (~179.73 KB)
   - **SHA-256**: `434ebb3e35ef68d68e143829594db3a671b357c750435a26017fe048536c0ce7`

2. `app/src/main/res/raw/ambient_night_crickets.wav`
   - **Description**: Warm nocturnal air with gentle harmonic cricket chirps (`🦗 রাতের ঝিঁঝিঁ`)
   - **Format**: PCM WAV, 16,000 Hz, 16-bit Mono, Seamless Loop
   - **Size**: `184,044 bytes` (~179.73 KB)
   - **SHA-256**: `149ac035c73254eb38e903d1f19cc39503bf63b93cc5b201ba635c11cccb29c2`

3. `app/src/main/res/raw/ambient_soft_wind.wav`
   - **Description**: Warm low-frequency resonant breeze (`🍃 হালকা বাতাস`)
   - **Format**: PCM WAV, 16,000 Hz, 16-bit Mono, Seamless Loop
   - **Size**: `184,044 bytes` (~179.73 KB)
   - **SHA-256**: `85aa20622deb9afc8aa39b4a65d359082f483c5f48dac4bf36defd5d5470f580`

---

## 2. Instrumental Background Music (`app/src/main/assets/audio/`)

4. `app/src/main/assets/audio/flute.mp3`
   - **Description**: Peaceful Bansuri Flute meditation melody in D major pentatonic (`🪈 শান্ত বাঁশি`) with soft tanpura drone, gentle 4.6 Hz breath vibrato, harmonic overtones, and 1.5s raised-cosine seamless loop crossfade
   - **Format**: MPEG-1 Audio Layer 3 (MP3), 22,050 Hz, 64 kbps Mono, `16.07s` Seamless Loop (stored uncompressed in APK for `AssetManager.openFd`)
   - **Size**: `128,775 bytes` (~125.76 KB)
   - **SHA-256**: `6b89c9a75b1fb588a2561f8692c205835a512967dd18eae9976e884e3c8af087`

5. `app/src/main/assets/audio/piano.mp3`
   - **Description**: Soft Felt Piano warm arpeggiated chord progression (`🎹 মৃদু পিয়ানো` — Cmaj7, Am7, Fmaj7, G6) with hammer-attack exponential decay, warm partials, and 1.5s raised-cosine seamless loop crossfade
   - **Format**: MPEG-1 Audio Layer 3 (MP3), 22,050 Hz, 64 kbps Mono, `16.07s` Seamless Loop (stored uncompressed in APK for `AssetManager.openFd`)
   - **Size**: `128,775 bytes` (~125.76 KB)
   - **SHA-256**: `4d581341edd7004f4c915d9eaa8fff73ee3be699fb9af6f519e6958d4d9cb728`

---

## 3. “ছন্দ-সহায়ক” Offline Bengali Literary Lexicon (`app/src/main/assets/data/`)

6. `app/src/main/assets/data/bengali_chando_lexicon.json`
   - **Dataset Name**: সাহিত্যের ইচ্ছেঘুড়ি — ছন্দ-সহায়ক প্রামাণ্য বাংলা কাব্যিক শব্দভাণ্ডার
   - **Version**: `1.0.0`
   - **License**: **CC0 1.0 Universal (Public Domain Dedication)** — Original curated literary Bengali vocabulary compiled from standard public-domain Bengali poetic usage (zero copyrighted dictionary scraping).
   - **Vocabulary Coverage**: 39 curated primary literary headwords expanding to **520+ unique verified Bengali literary words** across exact rhymes (`নিখুঁত অন্ত্যমিল`), near rhymes (`কাছাকাছি অন্ত্যমিল`), poetic companions (`কবিতায় ব্যবহারযোগ্য শব্দ`), bidirectional synonyms (`সমার্থক শব্দ`), and bidirectional antonyms (`বিপরীতার্থক শব্দ`).
   - **Known Limitations**: This dataset is a curated literary & poetic lexicon (not an exhaustive unabridged Bengali dictionary). Unlisted words use phonetic suffix + vowel-kar analysis across the verified vocabulary and clearly label partial matches under `কাছাকাছি অন্ত্যমিল`.
