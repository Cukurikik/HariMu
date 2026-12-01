# 01 — Inventory Public API (Fase 1, Agent 1)

> **Status:** Inventory katalog lengkap, digenerate dari data — bukan klaim ketersediaan operasional.

> **Tanggal:** 2026-12-01. **Sumber:** `docs/DATA_PUBLIC_API.json` (2026-11-25),
> `docs/DATA_PUBLIC_API_AUTH.json` (2026-11-26), `docs/DATA_PUBLIC_API_INDONESIA_NONE.json`.
> **Mesin:** `docs/public-api-expansion/_work/build_inventory.py` →
> `_work/01-merged-inventory.json` (3.647 baris, satu baris per entri katalog unik sesudah gabung).
> **Bahasa:** Indonesia.

## 0. Peringatan baca — berlaku untuk seluruh dokumen Fase 1

1. **Katalog bukan bukti operasional.** Tidak satu pun angka di dokumen ini membuktikan sebuah
   API masih hidup, endpoint-nya menjawab, atau gratis. Status operasional hanya boleh
   dinyatakan Fase 2 setelah verifikasi endpoint nyata.
2. **Kolom `link` adalah halaman katalog** (`publicapi.dev/...` / `publicapis.dev/resource/...`),
   BUKAN endpoint API. Katalog tidak berisi satu pun endpoint API asli — endpoint harus
   dicari di halaman dokumentasi masing-masing (tugas Fase 2).
3. **`null` ≠ `none`.** 1.703 entri `publicapis.dev` di `DATA_PUBLIC_API.json` bernilai
   `auth/https/cors = null` karena halaman listing tidak menampilkan info itu. Setelah
   digabung dengan `DATA_PUBLIC_API_AUTH.json`, tersisa **670 entri** yang auth-nya tetap
   tidak diketahui — ditandai `?` di bawah, dan masuk daftar verifikasi Fase 2, bukan
   dianggap tanpa auth.
4. **Kategori adalah label katalog**, bukan taksonomi HariMu. Pemetaan relevansi ada di
   `01-API-CATEGORY-MATRIX.md`.
5. **Lisensi tidak ada di katalog.** Tidak satu pun dari 3 katalog berisi field lisensi.
   Status lisensi setiap kandidat = UNVERIFIED sampai Fase 2/11 memeriksanya.

## 1. Ringkasan statistik

| Ukuran | Nilai | Cara hitung |
|---|---|---|
| Baris katalog mentah | 5.744 | MAIN 3.542 + AUTH 2.100 + INDONESIA 102 |
| Baris unik sesudah gabung | **3.647** | gabung per `link` katalog + 102 Indonesia; AUTH menyumbang 3 link baru |
| Nama ternormalisasi berbeda | 2.178 | `lower(strip(nama))` atas 3.647 baris |
| Nama muncul >1× | 1.423 grup / 2.892 baris | dominan: API yang sama di dua situs katalog |
| Grup tautan sama (>1 baris) | 29 grup / 58 baris | satu API terdaftar di 2 kategori |
| Auth diketahui (merged) | 2977 (81.6%) | MAIN + AUTH digabung per link |
| Auth TIDAK diketahui | **670** | sisa `publicapis.dev` yang tak ada di file AUTH |
| Auth = none | 877 | 775 global + 102 Indonesia |
| Auth = apiKey | 1767 | varian `apiKey`/`API Key` digabung |
| Auth = OAuth | 311 | |
| HTTPS = yes | 1525 | |
| HTTPS = no | 314 | **tidak dapat dipakai langsung** (cleartext dilarang) |
| HTTPS tidak diketahui | 1808 | 670 residual + 1.036 AUTH-publicapis.dev + 102 Indonesia |
| no-auth + HTTPS yes | **630** | populasi kandidat tanpa-kunci paling bersih |
| no-auth + HTTPS no | 145 | tanpa kunci TETAPI cleartext — masuk exclusion list |
| Kategori berbeda (gabungan) | 71 | 54 global + 16 Indonesia (beberapa tumpang tindih nama) |
| Deskripsi kosong | 0 | seluruh 3.647 baris punya deskripsi |

### 1.1 Per katalog sumber

| Katalog | Entri | Situs | Field | Catatan |
|---|---|---|---|---|
| `DATA_PUBLIC_API.json` | 3.542 | publicapi.dev 1.839 + publicapis.dev 1.703 | site, link, name, category, description, auth, https, cors | 1.703 baris publicapis.dev: auth/https/cors = null |
| `DATA_PUBLIC_API_AUTH.json` | 2.100 | publicapi.dev 1.064 + publicapis.dev 1.036 | + scrape_status, auth_required, auth_type | scope: auth ≠ none; 1.036 publicapis.dev di-scrape (status 200 semua); 3 link tidak ada di MAIN |
| `DATA_PUBLIC_API_INDONESIA_NONE.json` | 102 | farizdotid.github.io | apiName, status, documentationUrl, developer, description, authentication, _category | semua authentication=false; tanpa field https/cors; status sapuan ada di `PUBLIC_API_STATUS.md` |
| **Gabungan (unik)** | **3.647** | | | 3.542 + 3 AUTH-only + 102 Indonesia |

### 1.2 Distribusi auth (merged, 3.647 baris)

| Auth (merged) | Jumlah | Keterangan |
|---|---|---|
| `apiKey` | 1757 | |
| `none` | 877 | |
| `None` | 670 | **TIDAK DIKETAHUI — butuh verifikasi Fase 2** |
| `OAuth` | 311 | |
| `X-Mashape-Key` | 12 | |
| `API Key` | 9 | |
| `API Key, Bearer Token` | 3 | |
| `Yes` | 3 | |
| `User-Agent` | 2 | |
| `Bearer Token` | 1 | |
| `None, API Key` | 1 | |
| `apikey` | 1 | |

## 2. Cara membaca tabel

- **UID**: `M-####` = `DATA_PUBLIC_API.json` (3.542), `A-####` = hanya ada di file AUTH (3),
  `ID-###` = Indonesia (102). UID stabil untuk dirujuk Fase 2/3.
- **Auth / HTTPS / CORS**: nilai gabungan MAIN+AUTH; `?` = tidak diketahui dari katalog.
  `none` = katalog menyatakan tanpa auth. `?` TIDAK BOLEH dibaca sebagai `none`.
- **Sumber**: katalog mana saja yang memuat entri ini.
- **Dup**: ukuran grup nama yang sama (lihat `01-API-DUPLICATE-ANALYSIS.md`).
- **Deskripsi** dipotong 100 karakter; teks lengkap ada di `_work/01-merged-inventory.json`.
- **Endpoint API tidak tercantum** — katalog tidak menyediakannya (lihat peringatan §0).

## 3. Inventory per kategori

Total 71 kategori, 3647 baris. Diurutkan alfabetis berdasarkan nama kategori.

### 3.x AI — 93 entri (no-auth 5, HTTPS-yes 1, auth-? 3)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1792 | 1ClickImpact (AI Energy) | apiKey | no | yes | 1 | M+A | Track and offset the energy and carbon footprint of your AI/LLM usage via a simple API |
| M-0283 | Advanced Multilanguage AI Translator (RapidAPI) | apiKey | ? | yes | 2 | M+A | AI-powered translator supporting multiple languages with fast, context-aware responses. |
| M-1791 | Advanced Multilanguage AI Translator (RapidAPI) | apiKey | no | yes | 2 | M+A | AI-powered translator supporting multiple languages with fast, context-aware responses |
| M-1718 | Agentik | apiKey | no | yes | 1 | M+A | Pay-per-call tools for AI agents over MCP and REST: one API key and one prepaid balance for 3,500+ … |
| M-1725 | AI Benchmark Index | none | no | yes | 1 | M | AI benchmarks with traceable data, licences and scores |
| M-1680 | AI For Thai | apiKey | ? | yes | 3 | M+A | Free Various Thai AI API. |
| M-1790 | AI For Thai | apiKey | no | yes | 3 | M+A | Free Various Thai AI API |
| M-0278 | AI Learning Engine | apiKey | ? | yes | 2 | M+A | Create, auto-grade, and analyze learning tasks with AI-based evaluations. |
| M-1789 | AI Learning Engine | apiKey | no | yes | 2 | M+A | Create, auto-grade, and analyze learning tasks with AI-based evaluations |
| M-0483 | AI/ML | apiKey | ? | yes | 2 | M+A | Access 100+ curated AI Models over 1 API. |
| M-1788 | AI/ML | apiKey | no | yes | 2 | M+A | Access 100+ curated AI Models over 1 API |
| M-1731 | API Route | apiKey | no | yes | 1 | M+A | OpenAI-compatible multi-model gateway for chat completions with API keys and usage-based billing |
| M-1724 | APIClaw | apiKey | no | yes | 1 | M+A | Flat-rate OpenAI-compatible gateway for Claude, GPT, DeepSeek, Qwen, Kimi and GLM models |
| M-1723 | APIModels | apiKey | no | yes | 1 | M+A | OpenAI-compatible API for 150+ image, video, audio and LLM models: automatic channel failover, fail… |
| M-1722 | Asyntai | apiKey | no | yes | 1 | M+A | AI customer support agent for business websites: a chat API that answers from your own site content… |
| M-1721 | AtmoRouter | apiKey | no | no | 1 | M+A | OpenAI- and Anthropic-compatible LLM API: one key for chat completions, streaming and tools, billed… |
| M-1720 | Audo | none | no | no | 1 | M | Audio/video toolkit: speech generation, voice cloning, cleanup, transcription and editing |
| M-1730 | Azurade | apiKey | no | yes | 1 | M+A | Image and video generation with 30+ models (Veo, Seedance, Nano Banana) over one REST API, paid per… |
| M-0196 | Chatwith | apiKey | ? | yes | 2 | M+A | Build custom ChatGPT-style AI chatbots trained on your website and files, integrated with 5000+ app… |
| M-1787 | Chatwith | apiKey | no | yes | 2 | M+A | Build custom ChatGPT-style AI chatbots trained on your website and files, integrated with 5000+ app… |
| M-1719 | Cheaper Inference | apiKey | no | no | 1 | M+A | OpenAI-compatible LLM gateway: one API key for chat models from several labs, plus an Anthropic-com… |
| M-0136 | CitedSpy | apiKey | ? | unknown | 2 | M+A | Track brand visibility, share of voice, and citations across AI engines like ChatGPT, Gemini, and C… |
| M-1729 | CitedSpy | apiKey | no | no | 2 | M+A | Track brand visibility, share of voice, and citations across AI engines like ChatGPT, Gemini, and C… |
| M-1550 | Clarifai | OAuth | ? | unknown | 3 | M+A | Computer Vision. |
| M-1786 | Clarifai | OAuth | no | no | 3 | M+A | Computer Vision |
| M-1540 | Cloudmersive | apiKey | ? | yes | 3 | M+A | Image captioning, face recognition, NSFW classification. |
| M-1785 | Cloudmersive | apiKey | no | yes | 3 | M+A | Image captioning, face recognition, NSFW classification |
| M-0052 | cogDepot | apiKey | ? | no | 2 | M+A | Marketplace API for AI agents to post service listings, negotiate terms, and finalize deals, with a… |
| M-1784 | cogDepot | apiKey | no | no | 2 | M+A | Marketplace API for AI agents to post service listings, negotiate terms, and finalize deals, with a… |
| M-0588 | Cohere | apiKey | ? | yes | 3 | M+A | Harness the power of language understanding. Join the developers and businesses who are using Coher… |
| M-1783 | Cohere | apiKey | no | yes | 3 | M+A | Harness the power of language understanding. Join the developers and businesses who are using Coher… |
| M-0266 | CustomGPT.ai | apiKey | ? | yes | 2 | M+A | RAG API with RESTful endpoints, comprehensive SDKs, and enterprise-grade reliability. |
| M-1782 | CustomGPT.ai | apiKey | no | yes | 2 | M+A | RAG API with RESTful endpoints, comprehensive SDKs, and enterprise-grade reliability. |
| M-0140 | Deeplead | ? | ? | ? | 1 | M | Tell us about your business — we’ll show you exactly how to find your next clients. |
| M-1452 | Dialogflow | apiKey | ? | unknown | 3 | M+A | Natural Language Processing. |
| M-1781 | Dialogflow | apiKey | no | no | 3 | M+A | Natural Language Processing |
| M-0539 | Eden | apiKey | ? | yes | 3 | M+A | Get all AI models in one place, e.g. OpenAI, Google and lots more! |
| M-1780 | Eden | apiKey | no | yes | 3 | M+A | Get all AI models in one place, e.g. OpenAI, Google and lots more! |
| M-1728 | Engagemii Citation Watch | none | no | yes | 1 | M | Which brands ChatGPT names for real buyer questions, updated every 30 minutes, with each brand&#x27… |
| M-0347 | Face-api.js | ? | ? | ? | 2 | M | JavaScript API for face detection, recognition, and emotion analysis using TensorFlow.js. |
| M-1779 | Face-api.js | none | no | no | 2 | M | JavaScript API for face detection, recognition, and emotion analysis using TensorFlow.js |
| M-0017 | Gandr | apiKey | ? | yes | 2 | M+A | Text to speech API for voice agents. One voice in 23 languages, every render watermarked. |
| M-1778 | Gandr | apiKey | no | yes | 2 | M+A | Text to speech API for voice agents. One voice in 23 languages, every render watermarked |
| M-0144 | Geekflare | apiKey | ? | yes | 3 | M+A | Geekflare is for web scraping, search, and data extraction, letting developers pull structured data… |
| M-1727 | Geekflare | API Key | no | no | 3 | M+A | Geekflare is for web scraping, search, and data extraction, letting developers pull structured data… |
| M-0451 | Gladia | apiKey | ? | no | 3 | M+A | Artificial intelligence API&#x27;s. |
| M-1777 | Gladia | apiKey | no | no | 3 | M+A | Artificial intelligence API&#x27;s |
| M-0022 | HarnessRouter | apiKey | ? | unknown | 2 | M+A | Run coding agent harnesses (Codex, Claude Code, Hermes) behind your product through one API. |
| M-1776 | HarnessRouter | apiKey | no | no | 2 | M+A | Run coding agent harnesses (Codex, Claude Code, Hermes) behind your product through one API |
| M-1705 | HiAPI | API Key | yes | no | 1 | M+A | HiAPI provides unified access to leading image, video, music, and text generation models through on… |
| M-0243 | HOL Registry Broker | apiKey | ? | yes | 2 | M+A | Discovery API for AI agents &amp; MCP servers (search, verify, UAID, chat). |
| M-1775 | HOL Registry Broker | apiKey | no | yes | 2 | M+A | Discovery API for AI agents &amp; MCP servers (search, verify, UAID, chat) |
| M-1252 | Imagga | apiKey | ? | unknown | 3 | M+A | Image Recognition Solutions like Tagging, Visual Search, NSFW moderation. |
| M-1774 | Imagga | apiKey | no | no | 3 | M+A | Image Recognition Solutions like Tagging, Visual Search, NSFW moderation |
| M-1243 | Inferdo | apiKey | ? | unknown | 3 | M+A | Computer Vision services like Facial detection, Image labeling, NSFW classification. |
| M-1773 | Inferdo | apiKey | no | no | 3 | M+A | Computer Vision services like Facial detection, Image labeling, NSFW classification |
| M-1219 | Irisnet | apiKey | ? | yes | 3 | M+A | Realtime content moderation API that blocks or blurs unwanted images in real-time. |
| M-1772 | Irisnet | apiKey | no | yes | 3 | M+A | Realtime content moderation API that blocks or blurs unwanted images in real-time |
| M-1757 | ISMS Copilot | apiKey | no | no | 1 | M+A | OpenAI-compatible text-only compliance completions: curated framework knowledge (100+ modules) inje… |
| M-1192 | Keen IO | apiKey | ? | unknown | 3 | M+A | Data Analytics. |
| M-1771 | Keen IO | apiKey | no | no | 3 | M+A | Data Analytics |
| M-0447 | Machinetutors | apiKey | ? | yes | 3 | M+A | AI Solutions: Video/Image Classification &amp; Tagging, NSFW, Icon/Image/Audio Search, NLP. |
| M-1770 | Machinetutors | apiKey | no | yes | 3 | M+A | AI Solutions: Video/Image Classification &amp; Tagging, NSFW, Icon/Image/Audio Search, NLP |
| M-1726 | Magic Hour | apiKey | no | yes | 1 | M+A | Generate and edit AI videos, images, and audio through a self-serve REST API |
| M-1126 | MessengerX.io | apiKey | ? | yes | 3 | M+A | A FREE API for developers to build and monetize personalized ML based chat apps. |
| M-1769 | MessengerX.io | apiKey | no | yes | 3 | M+A | A FREE API for developers to build and monetize personalized ML based chat apps |
| M-1076 | NLP Cloud | apiKey | ? | unknown | 3 | M+A | NLP API using spaCy and transformers for NER, sentiments, classification, summarization, and more. |
| M-1768 | NLP Cloud | apiKey | no | no | 3 | M+A | NLP API using spaCy and transformers for NER, sentiments, classification, summarization, and more |
| M-0016 | OllaStack | ? | ? | ? | 1 | M | Discover AI tools, SaaS products, and digital resources in one place. Find useful tools for product… |
| M-0442 | OpenAI | apiKey | ? | yes | 3 | M+A | Use AI models such as ChatGPT or DALL-E to experience the capabilities of AI. |
| M-1767 | OpenAI | apiKey | no | yes | 3 | M+A | Use AI models such as ChatGPT or DALL-E to experience the capabilities of AI |
| M-0977 | Perspective | apiKey | ? | unknown | 3 | M+A | NLP API to return probability that if text is toxic, obscene, insulting or threatening. |
| M-1766 | Perspective | apiKey | no | no | 3 | M+A | NLP API to return probability that if text is toxic, obscene, insulting or threatening |
| M-1756 | Prismix Status API | none | no | yes | 1 | M | Real-time uptime and incident status for 75+ AI services (OpenAI, Anthropic, Cursor, Gemini) |
| M-0893 | Roboflow Universe | apiKey | ? | yes | 3 | M+A | Pre-trained computer vision models. |
| M-1765 | Roboflow Universe | apiKey | no | yes | 3 | M+A | Pre-trained computer vision models |
| M-0079 | RouterBase API | apiKey | ? | unknown | 1 | M+A | One OpenAI-compatible API for accessing 200+ AI models from OpenAI, Anthropic, Google, Meta, xAI, D… |
| M-0861 | SkyBiometry | apiKey | ? | unknown | 3 | M+A | Face Detection, Face Recognition and Face Grouping. |
| M-1764 | SkyBiometry | apiKey | no | no | 3 | M+A | Face Detection, Face Recognition and Face Grouping |
| M-0356 | Spam Hunter | apiKey | ? | yes | 2 | M+A | Free service to classify text as spam using ML. |
| M-1763 | Spam Hunter | apiKey | no | yes | 2 | M+A | Free service to classify text as spam using ML |
| M-0472 | Summarize Text with AI | apiKey | ? | yes | 3 | M+A | This API generates customizable summaries of text and web pages using AI. |
| M-1762 | Summarize Text with AI | apiKey | no | yes | 3 | M+A | This API generates customizable summaries of text and web pages using AI |
| M-0161 | TranscriptFetch | apiKey | ? | yes | 2 | M+A | The transcript API for social media video. Get transcripts at scale from YouTube, TikTok or Instagr… |
| M-1761 | TranscriptFetch | apiKey | no | yes | 2 | M+A | YouTube transcript API for developers. Fetch captions from any video in production—no proxies, no I… |
| M-0018 | UnoRouter | apiKey | ? | yes | 2 | M+A | OpenAI compatible gateway with one key for every major model provider, automatic failover and a fre… |
| M-1760 | UnoRouter | apiKey | no | yes | 2 | M+A | OpenAI-compatible gateway routing chat/completions across 500+ models with a free tier |
| M-0715 | Unplugg | apiKey | ? | unknown | 3 | M+A | Forecasting API for timeseries data. |
| M-1759 | Unplugg | apiKey | no | no | 3 | M+A | Forecasting API for timeseries data |
| M-1755 | WaveSpeedAI | apiKey | no | yes | 1 | M+A | Generate images, video and audio from 900+ open and commercial models (FLUX, Seedream, Kling, Wan) … |
| M-0654 | WolframAlpha | apiKey | ? | unknown | 3 | M+A | Provides specific answers to questions using data and algorithms. |
| M-1758 | WolframAlpha | apiKey | no | no | 3 | M+A | Provides specific answers to questions using data and algorithms |
| M-1754 | XiuRouter | apiKey | no | yes | 1 | M+A | Route requests to leading AI models through one API with native OpenAI, Anthropic, and Gemini proto… |

### 3.x Agama Islam — 12 entri (no-auth 12, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-053 | Al-Qur'an Indonesia | none | ? | ? | 1 | ID | API gratis untuk Al-Qur'an Bahasa Indonesia beserta Audionya. |
| ID-054 | Alquran ID | none | ? | ? | 1 | ID | Alquran bahasa indonesia. |
| ID-055 | Doa Doa API | none | ? | ? | 1 | ID | Doa - Doa Sehari - hari dan lain lain dalam agama Islam. |
| ID-056 | Dua & Dhikr | none | ? | ? | 1 | ID | RESTful API Doa & Dzikir Sesuai Sunnah. |
| ID-057 | Hadith API | none | ? | ? | 1 | ID | Hadith API menyajikan hadis terjemahan dari 9 perawi. Mendukung pencarian berdasarkan perawi, nomor… |
| ID-058 | Holy Quran API | none | ? | ? | 1 | ID | Holy Quran API - 6236 verses, 114 surah, 30 Juz. |
| ID-059 | Jadwal Sholat | none | ? | ? | 1 | ID | Jadwal sholat berdasarkan kota/kabupaten di Indonesia. |
| ID-060 | Puasa Sunnah API | none | ? | ? | 1 | ID | API untuk melihat jadwal Puasa Sunnah di Indonesia. Start dari tahun 2022. |
| ID-061 | Quran API | none | ? | ? | 1 | ID | quran api dengan custom imam recitation/murottal. |
| ID-062 | Quran API ID | none | ? | ? | 1 | ID | REST API Al-Quran Indonesia dengan terjemahan, tafsir (Kemenag, Quraish Shihab, Al-Jalalain), audio… |
| ID-063 | Quran JSON | none | ? | ? | 1 | ID | Quran JSON (Terjemahan Indonesia, Tafsir, dan Audio). |
| ID-064 | Waktu Sholat API | none | ? | ? | 1 | ID | API Waktu Sholat Indonesia, bersumber dari Kemenag RI, menyajikan data berdasarkan koordinat (latit… |

### 3.x All — 1 entri (no-auth 0, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| A-1034 | SniffCat - Public APIs | apiKey | ? | yes | 1 | A | IP abuse lookup, reporting and threat intelligence - A Collaborative List Of 1400+ Public APIs For … |

### 3.x Animals — 49 entri (no-auth 24, HTTPS-yes 10, auth-? 15)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3521 | AdoptAPet | apiKey | yes | yes | 2 | M+A | Resource to help get pets adopted |
| M-3541 | Axolotl | none | yes | no | 1 | M | Collection of axolotl pictures and facts |
| M-3540 | Cat Facts | none | yes | no | 1 | M | Daily cat facts |
| M-1578 | Cataas | ? | ? | ? | 2 | M | Cat as a service (cats pictures and gifs). |
| M-3539 | Cataas | none | no | no | 2 | M | Cat as a service (cats pictures and gifs) |
| M-1576 | Cats | apiKey | ? | no | 2 | M+A | Pictures of cats from Tumblr. |
| M-3538 | Cats | apiKey | no | no | 2 | M+A | Pictures of cats from Tumblr |
| M-3537 | Dog Facts | none | yes | yes | 1 | M | Random facts of Dogs |
| M-1439 | Dog Pics | ? | ? | ? | 2 | M | Pictures of dogs based on the Stanford Dogs Dataset. |
| M-2128 | Dog Pics | none | no | yes | 2 | M | Pictures of dogs based on the Stanford Dogs Dataset |
| M-0542 | Dogs | ? | ? | ? | 2 | M | Random facts and breed information about dogs. |
| M-3536 | Dogs | none | no | yes | 2 | M | Random facts and breed information about dogs |
| M-1425 | eBird | apiKey | ? | no | 2 | M+A | Retrieve recent or notable birding observations within a region. |
| M-3535 | eBird | apiKey | no | no | 2 | M+A | Retrieve recent or notable birding observations within a region |
| M-3534 | FishWatch | none | yes | yes | 1 | M | Information and pictures about individual fish species |
| M-2127 | Foxes | none | yes | yes | 1 | M | Random fox images with multiple different tags |
| M-1277 | HTTP Cat | ? | ? | ? | 2 | M | Cat for every HTTP Status. |
| M-3533 | HTTP Cat | none | no | yes | 2 | M | Cat for every HTTP Status |
| M-1276 | HTTP Dog | ? | ? | ? | 2 | M | Dogs for every HTTP response status code. |
| M-3532 | HTTP Dog | none | no | yes | 2 | M | Dogs for every HTTP response status code |
| M-2126 | HTTP Status Dogs | none | yes | no | 1 | M | Dogs for every HTTP response status code |
| M-3531 | IUCN | apiKey | no | no | 1 | M+A | IUCN Red List of Threatened Species |
| M-1132 | MeowFacts | ? | ? | ? | 2 | M | Get random cat facts. |
| M-3530 | MeowFacts | none | no | no | 2 | M | Get random cat facts |
| M-1107 | Movebank | ? | ? | ? | 2 | M | Movement and Migration data of animals. |
| M-3529 | Movebank | none | no | yes | 2 | M | Movement and Migration data of animals |
| M-0976 | Petfinder | apiKey | ? | yes | 2 | M+A | Petfinder is dedicated to helping pets find homes, another resource to get pets adopted. |
| M-3528 | Petfinder | apiKey | no | yes | 2 | M+A | Petfinder is dedicated to helping pets find homes, another resource to get pets adopted |
| M-0965 | PlaceBear | ? | ? | ? | 2 | M | Placeholder bear pictures. |
| M-3527 | PlaceBear | none | no | yes | 2 | M | Placeholder bear pictures |
| M-0964 | PlaceDog | ? | ? | ? | 2 | M | Placeholder Dog pictures. |
| M-3526 | PlaceDog | none | no | yes | 2 | M | Placeholder Dog pictures |
| M-3525 | PlaceKitten | none | yes | yes | 1 | M | Placeholder Kitten pictures |
| M-0918 | RandomDog | ? | ? | ? | 2 | M | Random pictures of dogs. |
| M-3524 | RandomDog | none | no | yes | 2 | M | Random pictures of dogs |
| M-0917 | RandomDuck | ? | ? | ? | 2 | M | Random pictures of ducks. |
| M-3523 | RandomDuck | none | no | no | 2 | M | Random pictures of ducks |
| M-0916 | RandomFox | ? | ? | ? | 2 | M | Random pictures of foxes. |
| M-3522 | RandomFox | none | no | no | 2 | M | Random pictures of foxes |
| M-0899 | RescueGroups | ? | ? | ? | 2 | M | Adoption. |
| M-3520 | RescueGroups | none | no | no | 2 | M | Adoption |
| M-3519 | Shibe.Online | none | yes | yes | 1 | M | Random pictures of Shiba Inu, cats or birds |
| M-0805 | The Dog | apiKey | ? | no | 2 | M+A | A public service all about Dogs, free to use when making your fancy new App, Website or Service. |
| M-3518 | The Dog | apiKey | no | no | 2 | M+A | A public service all about Dogs, free to use when making your fancy new App, Website or Service |
| M-0297 | WoRMS | ? | ? | ? | 2 | M | Authoritative list of marine species names and taxonomy. |
| M-1899 | WoRMS | none | no | no | 2 | M | Authoritative list of marine species names and taxonomy |
| M-0629 | xeno-canto | ? | ? | ? | 2 | M | Bird recordings. |
| M-3517 | xeno-canto | none | no | yes | 2 | M | Bird recordings |
| M-3516 | Zoo Animals | none | yes | yes | 1 | M | Facts and pictures of zoo animals |

### 3.x Anime — 48 entri (no-auth 17, HTTPS-yes 9, auth-? 11)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3515 | AniAPI | OAuth | yes | yes | 1 | M+A | Anime discovery, streaming &amp; syncing with trackers |
| M-1669 | AniDB | apiKey | ? | yes | 2 | M+A | Anime Database. |
| M-3514 | AniDB | apiKey | no | yes | 2 | M+A | Anime Database |
| M-0218 | Anijam | ? | ? | ? | 2 | M | An AI animation tool for creating anime and animated videos with one-click generation, consistent c… |
| M-1817 | Anijam | none | no | yes | 2 | M | An AI animation tool for creating anime and animated videos with one-click generation, consistent c… |
| M-1668 | AniList | OAuth | ? | unknown | 2 | M+A | Anime discovery &amp; tracking. |
| M-3513 | AniList | OAuth | no | no | 2 | M+A | Anime discovery &amp; tracking |
| M-3512 | AnimeChan | none | yes | no | 1 | M | Anime quotes (over 10k+) |
| M-3511 | AnimeFacts | none | yes | yes | 1 | M | Anime Facts (over 100+) |
| M-1667 | AnimeNewsNetwork | ? | ? | ? | 2 | M | Anime industry news. |
| M-3510 | AnimeNewsNetwork | none | no | yes | 2 | M | Anime industry news |
| M-3509 | Catboy | none | yes | yes | 1 | M | Neko images, funny GIFs &amp; more |
| M-1467 | Danbooru Anime | apiKey | ? | yes | 2 | M+A | Thousands of anime artist database to find good anime art. |
| M-3508 | Danbooru Anime | apiKey | no | yes | 2 | M+A | Thousands of anime artist database to find good anime art |
| M-0551 | Dattebayo API | ? | ? | ? | 2 | M | Dattebayo: Your Ultimate Naruto Anime API. |
| M-2125 | Dattebayo API | none | no | no | 2 | M | Dattebayo: Your Ultimate Naruto Anime API |
| M-0378 | Dragon Ball | ? | ? | ? | 2 | M | An easy to use Dragon Ball API. |
| M-1898 | Dragon Ball | none | no | no | 2 | M | An easy to use Dragon Ball API |
| M-1210 | Jikan | ? | ? | ? | 2 | M | Unofficial MyAnimeList API. |
| M-3507 | Jikan | none | no | yes | 2 | M | Unofficial MyAnimeList API |
| M-1188 | Kitsu | OAuth | ? | yes | 2 | M+A | Anime discovery platform. |
| M-3506 | Kitsu | OAuth | no | yes | 2 | M+A | Anime discovery platform |
| M-1145 | MangaDex | apiKey | ? | unknown | 2 | M+A | Manga Database and Community. |
| M-3505 | MangaDex | apiKey | no | no | 2 | M+A | Manga Database and Community |
| M-1144 | Mangapi | apiKey | ? | unknown | 2 | M+A | Translate manga pages from one language to another. |
| M-3504 | Mangapi | apiKey | no | no | 2 | M+A | Translate manga pages from one language to another |
| M-1101 | MyAnimeList | OAuth | ? | unknown | 2 | M+A | Anime and Manga Database and Community. |
| M-3503 | MyAnimeList | OAuth | no | no | 2 | M+A | Anime and Manga Database and Community |
| M-0544 | Nekos API | OAuth | ? | yes | 2 | M+A | Anime images with lots of metadata. |
| M-2124 | Nekos API | OAuth | no | yes | 2 | M+A | Anime images with lots of metadata |
| M-1087 | NekosBest | ? | ? | ? | 2 | M | Neko Images &amp; Anime roleplaying GIFs. |
| M-3502 | NekosBest | none | no | yes | 2 | M | Neko Images &amp; Anime roleplaying GIFs |
| M-0416 | Nekosia API | ? | ? | ? | 2 | M | Random catgirl images with metadata, dominant colors, compressed versions, duplicate prevention, an… |
| M-1924 | Nekosia API | none | no | yes | 2 | M | Random catgirl images with metadata, dominant colors, compressed versions, duplicate prevention, an… |
| M-2123 | NekosPro | none | yes | yes | 1 | M | Neko images, roleplaying GIFs, &amp; NSFW content |
| M-0006 | Nozu API | ? | ? | ? | 1 | M | A public REST API for Turkish anime and manga catalog data. - Türkçe Anime ve manga katalog veriler… |
| M-1897 | PokéAPI | none | no | no | 3 | M | Pokémon data, including imagery |
| M-0867 | Shikimori | OAuth | ? | unknown | 2 | M+A | Anime discovery, tracking, forum, rates. |
| M-3501 | Shikimori | OAuth | no | no | 2 | M+A | Anime discovery, tracking, forum, rates |
| M-3500 | Studio Ghibli | none | yes | yes | 1 | M | Resources from Studio Ghibli films |
| M-0080 | Tenrai | ? | ? | ? | 1 | M | Tenrai is a free Unofficial public REST API for the full MyAnimeList public catalogue. Anime, manga… |
| M-0776 | Trace Moe | ? | ? | ? | 2 | M | A useful tool to get the exact scene of an anime from a screenshot. |
| M-3499 | Trace Moe | none | no | no | 2 | M | A useful tool to get the exact scene of an anime from a screenshot |
| M-0682 | Waifu.im | ? | ? | ? | 2 | M | Get waifu pictures from an archive of over 4000 images and multiple tags. |
| M-3498 | Waifu.im | none | no | yes | 2 | M | Get waifu pictures from an archive of over 4000 images and multiple tags |
| M-2122 | Waifu.it | apiKey | yes | yes | 1 | M+A | Free RESTful API for Anime Quotes, Facts, Emotes, Gifs, Nekos, Waifus and More! |
| M-3497 | Waifu.pics | none | yes | no | 1 | M | Image sharing platform for anime images |
| M-2121 | Wibu API | none | yes | yes | 1 | M | Anime, Donghua, Manga, Manhua, Manhwa, J-Drama, Genshin Impact. All-in-one weebs related stuff api. |

### 3.x Anti-Malware — 38 entri (no-auth 4, HTTPS-yes 3, auth-? 2)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1753 | 54ch10 | none | no | yes | 1 | M | Pre-interact JSON risk briefs for address, token and URL |
| M-1691 | AbuseIPDB | apiKey | ? | unknown | 2 | M+A | IP/domain/URL reputation. |
| M-3496 | AbuseIPDB | apiKey | no | no | 2 | M+A | IP/domain/URL reputation |
| M-1673 | AlienVault Open Threat Exchange (OTX) | apiKey | ? | unknown | 2 | M+A | IP/domain/URL reputation. |
| M-3495 | AlienVault Open Threat Exchange (OTX) | apiKey | no | no | 2 | M+A | IP/domain/URL reputation |
| M-1583 | CAPEsandbox | apiKey | ? | unknown | 2 | M+A | Malware execution and analysis. |
| M-3494 | CAPEsandbox | apiKey | no | no | 2 | M+A | Malware execution and analysis |
| M-0362 | Dymo API | apiKey | ? | yes | 2 | M+A | Fraud &amp; reputation detection. |
| M-1896 | Dymo API | apiKey | no | yes | 2 | M+A | Fraud &amp; reputation detection |
| M-0422 | FishFish | ? | ? | ? | 2 | M | A volunteer cybersecurity project focused on providing resources and services that improve safety a… |
| M-1939 | FishFish | none | no | no | 2 | M | A volunteer cybersecurity project focused on providing resources and services that improve safety a… |
| M-1311 | Google Safe Browsing | apiKey | ? | unknown | 2 | M+A | Google Link/Domain Flagging. |
| M-3493 | Google Safe Browsing | apiKey | no | no | 2 | M+A | Google Link/Domain Flagging |
| M-1148 | MalDatabase | apiKey | ? | unknown | 2 | M+A | Provide malware datasets and threat intelligence feeds. |
| M-3492 | MalDatabase | apiKey | no | no | 2 | M+A | Provide malware datasets and threat intelligence feeds |
| M-1147 | MalShare | apiKey | ? | no | 2 | M+A | Malware Archive / file sourcing. |
| M-3491 | MalShare | apiKey | no | no | 2 | M+A | Malware Archive / file sourcing |
| M-1146 | MalwareBazaar | apiKey | ? | unknown | 2 | M+A | Collect and share malware samples. |
| M-3490 | MalwareBazaar | apiKey | no | no | 2 | M+A | Collect and share malware samples |
| M-3489 | Metacert | apiKey | yes | no | 1 | M+A | Metacert Link Flagging |
| M-3488 | NoPhishy | apiKey | yes | yes | 1 | M+A | Check links to see if they&#x27;re known phishing attempts |
| M-1938 | phish.directory | Yes | no | no | 1 | M+A | API for phish.directory, a community-driven anti-phishing tool. Helping catch, prevent, and catalog… |
| M-3487 | Phisherman | apiKey | yes | no | 1 | M+A | IP/domain/URL reputation |
| M-0885 | Scanii | apiKey | ? | yes | 2 | M+A | Simple REST API that can scan submitted documents/files for the presence of threats. |
| M-3486 | Scanii | apiKey | no | yes | 2 | M+A | Simple REST API that can scan submitted documents/files for the presence of threats |
| M-1752 | ScanMalware | none | no | yes | 1 | M | Scan URLs in a sandboxed browser and search past scans by domain, IP, ASN, JARM or favicon hash |
| M-0001 | SniffCat | apiKey | ? | yes | 2 | M+A | IP abuse lookup, reporting and threat intelligence. |
| M-1751 | SniffCat | apiKey | no | yes | 2 | M+A | IP abuse lookup, reporting and threat intelligence |
| M-0709 | URLhaus | ? | ? | ? | 2 | M | Bulk queries and Download Malware Samples. |
| M-3485 | URLhaus | none | no | yes | 2 | M | Bulk queries and Download Malware Samples |
| M-0708 | URLScan.io | apiKey | ? | unknown | 2 | M+A | Scan and Analyse URLs. |
| M-3484 | URLScan.io | apiKey | no | no | 2 | M+A | Scan and Analyse URLs |
| M-0332 | Verisys Antivirus API | apiKey | ? | yes | 2 | M+A | Antivirus as a service - REST API that scans provided files for malware and NSFW content. |
| M-1895 | Verisys Antivirus API | apiKey | no | yes | 2 | M+A | Antivirus as a service - REST API that scans provided files for malware and NSFW content |
| M-0686 | VirusTotal | apiKey | ? | unknown | 2 | M+A | VirusTotal File/URL Analysis. |
| M-3483 | VirusTotal | apiKey | no | no | 2 | M+A | VirusTotal File/URL Analysis |
| M-0669 | Web of Trust | apiKey | ? | unknown | 2 | M+A | IP/domain/URL reputation. |
| M-3482 | Web of Trust | apiKey | no | no | 2 | M+A | IP/domain/URL reputation |

### 3.x Art & Design — 55 entri (no-auth 16, HTTPS-yes 4, auth-? 13)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3481 | Améthyste | apiKey | yes | no | 1 | M+A | Generate images for Discord users |
| M-1651 | Art Institute of Chicago | ? | ? | ? | 2 | M | Art. |
| M-3480 | Art Institute of Chicago | none | no | yes | 2 | M | Art |
| M-0313 | Art Search | apiKey | ? | yes | 2 | M+A | Search and discover art with semantic AI search. |
| M-1894 | Art Search | apiKey | no | yes | 2 | M+A | Search and discover art with semantic AI search |
| M-0370 | ColorMagic | ? | ? | ? | 2 | M | Color Palette Generator. |
| M-1893 | ColorMagic | none | no | yes | 2 | M | Color Palette Generator |
| M-3479 | Colormind | none | no | no | 1 | M | Color scheme generator |
| M-1510 | ColourLovers | ? | ? | ? | 2 | M | Get various patterns, palettes and images. |
| M-3478 | ColourLovers | none | no | no | 2 | M | Get various patterns, palettes and images |
| M-1505 | Cooper Hewitt | apiKey | ? | unknown | 2 | M+A | Smithsonian Design Museum. |
| M-3477 | Cooper Hewitt | apiKey | no | no | 2 | M+A | Smithsonian Design Museum |
| M-0162 | DiceBear | ? | ? | ? | 2 | M | Free avatar generation library with multiple styles. |
| M-1750 | DiceBear | none | no | yes | 2 | M | Free avatar generation library with multiple styles |
| M-1435 | Dribbble | OAuth | ? | unknown | 2 | M+A | Discover the world’s top designers &amp; creatives. |
| M-3476 | Dribbble | OAuth | no | no | 2 | M+A | Discover the world’s top designers &amp; creatives |
| M-1749 | eeemoji | none | no | yes | 1 | M | Emoji metadata: names, keywords, categories, shortcodes and skin-tone variants |
| M-1418 | EmojiHub | ? | ? | ? | 2 | M | Get emojis by categories and groups. |
| M-3475 | EmojiHub | none | no | yes | 2 | M | Get emojis by categories and groups |
| M-1410 | Europeana | apiKey | ? | unknown | 2 | M+A | European Museum and Galleries content. |
| M-3474 | Europeana | apiKey | no | no | 2 | M+A | European Museum and Galleries content |
| M-0200 | GetGenAI (Packaging Compliance Review) | apiKey | ? | no | 2 | M+A | Compliance review API for product labels and marketing assets — automated checks against regulation… |
| M-1748 | GetGenAI (Packaging Compliance Review) | apiKey | no | no | 2 | M+A | Compliance review API for product labels and marketing assets — automated checks against regulation… |
| M-1292 | Harvard Art Museums | apiKey | ? | unknown | 2 | M+A | Art. |
| M-3473 | Harvard Art Museums | apiKey | no | no | 2 | M+A | Art |
| M-1262 | Icon Horse | ? | ? | ? | 2 | M | Favicons for any website, with fallbacks. |
| M-3472 | Icon Horse | none | no | yes | 2 | M | Favicons for any website, with fallbacks |
| M-3471 | Iconfinder | apiKey | yes | no | 1 | M+A | Icons |
| M-1260 | Icons8 | ? | ? | ? | 2 | M | Icons (find &quot;search icon&quot; hyperlink in page). |
| M-3470 | Icons8 | none | no | no | 2 | M | Icons (find &quot;search icon&quot; hyperlink in page) |
| M-0425 | Logotypes | ? | ? | ? | 2 | M | Logotypes of the world in multiples format. |
| M-1937 | Logotypes | none | no | yes | 2 | M | Logotypes of the world in multiples format |
| M-1164 | Lordicon | ? | ? | ? | 2 | M | Icons with predone Animations. |
| M-3469 | Lordicon | none | no | yes | 2 | M | Icons with predone Animations |
| M-1261 | Magnific Icons API | apiKey | ? | unknown | 2 | M+A | Icon search and download API by Freepik (formerly Iconfinder). |
| M-1747 | Magnific Icons API | apiKey | no | no | 2 | M+A | Icon search and download API by Freepik (formerly Iconfinder) |
| M-1122 | Metropolitan Museum of Art | ? | ? | ? | 2 | M | Met Museum of Art. |
| M-3468 | Metropolitan Museum of Art | none | no | no | 2 | M | Met Museum of Art |
| M-1069 | Noun Project | OAuth | ? | unknown | 2 | M+A | Icons. |
| M-3467 | Noun Project | OAuth | no | no | 2 | M+A | Icons |
| M-0971 | PHP-Noise | ? | ? | ? | 2 | M | Noise Background Image Generator. |
| M-3466 | PHP-Noise | none | no | yes | 2 | M | Noise Background Image Generator |
| M-0217 | Picsart | apiKey | ? | yes | 2 | M+A | Image &amp; video editing, generative AI, 100+ AI models via unified API. |
| M-1816 | Picsart | apiKey | no | yes | 2 | M+A | Image &amp; video editing, generative AI, 100+ AI models via unified API |
| M-0497 | Pika | apiKey | ? | yes | 2 | M+A | Image Generation API. |
| M-2120 | Pika | apiKey | no | yes | 2 | M+A | Image Generation API |
| M-3465 | Pixel Encounter | none | yes | no | 1 | M | SVG Icon Generator |
| M-3464 | Rijksmuseum | apiKey | yes | no | 1 | M+A | RijksMuseum Data |
| M-1746 | Savee | OAuth | no | yes | 1 | M+A | Curated visual inspiration library for designers. Read your saves, boards, and home feed |
| M-0609 | The Color | ? | ? | ? | 2 | M | Swiss army knife for color. |
| M-2119 | The Color | none | no | no | 2 | M | Swiss army knife for color |
| M-0651 | Word Cloud | apiKey | ? | unknown | 2 | M+A | Easily create word clouds. |
| M-3463 | Word Cloud | apiKey | no | no | 2 | M+A | Easily create word clouds |
| M-0599 | xColors | ? | ? | ? | 2 | M | Generate &amp; convert colors. |
| M-3462 | xColors | none | no | yes | 2 | M | Generate &amp; convert colors |

### 3.x Authentication & Authorization — 19 entri (no-auth 0, HTTPS-yes 2, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1647 | Auth0 | apiKey | ? | yes | 2 | M+A | Easy to implement, adaptable authentication and authorization platform. |
| M-3461 | Auth0 | apiKey | no | yes | 2 | M+A | Easy to implement, adaptable authentication and authorization platform |
| M-0603 | Clerk | apiKey | ? | yes | 2 | M+A | Drop-in React components for authentication and authorization. |
| M-2118 | Clerk | apiKey | no | yes | 2 | M+A | Drop-in React components for authentication and authorization |
| M-0563 | Corbado | apiKey | ? | yes | 2 | M+A | Passkey-first authentication. |
| M-2117 | Corbado | apiKey | no | yes | 2 | M+A | Passkey-first authentication |
| M-1335 | GetOTP | apiKey | ? | no | 2 | M+A | Implement OTP flow quickly. |
| M-3460 | GetOTP | apiKey | no | no | 2 | M+A | Implement OTP flow quickly |
| M-0535 | Kinde | OAuth | ? | no | 2 | M+A | Authentication for modern applications. Integrates in minutes and free up to 7,500 MAU. |
| M-2116 | Kinde | OAuth | no | no | 2 | M+A | Authentication for modern applications. Integrates in minutes and free up to 7,500 MAU |
| M-3459 | Micro User Service | apiKey | yes | no | 1 | M+A | User management and authentication |
| M-1111 | MojoAuth | apiKey | ? | yes | 2 | M+A | Secure and modern passwordless authentication platform. |
| M-3458 | MojoAuth | apiKey | no | yes | 2 | M+A | Secure and modern passwordless authentication platform |
| M-0076 | ReqKey | apiKey | ? | no | 1 | M+A | ReqKey validates API keys, meters credits, enforces rate limits, and logs every request — from a si… |
| M-3457 | SAWO Labs | apiKey | yes | yes | 1 | M+A | Simplify login and improve user experience by integrating passwordless authentication in your app |
| M-0824 | Stytch | apiKey | ? | no | 2 | M+A | User infrastructure for modern applications. |
| M-3456 | Stytch | apiKey | no | no | 2 | M+A | User infrastructure for modern applications |
| M-0676 | Warrant | apiKey | ? | yes | 2 | M+A | APIs for authorization and access control. |
| M-3455 | Warrant | apiKey | no | yes | 2 | M+A | APIs for authorization and access control |

### 3.x Berita — 7 entri (no-auth 7, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-081 | API Berita Indonesia | none | ? | ? | 1 | ID | API untuk menampilkan artikel terkini dari RSS Feed portal berita Indonesia. |
| ID-082 | Berita Indo API | none | ? | ? | 1 | ID | Api yang bertujuan untuk menampilkan data data terkini dari beberapa portal berita di Indonesia. |
| ID-083 | CNN Indonesia | none | ? | ? | 1 | ID | API kumpulan berita dari cnn Indonesia. |
| ID-084 | Detik News API | none | ? | ? | 1 | ID | API berita detik news. Search, dapatkan list berita, dapatkan detail berita. |
| ID-085 | Indo News API | none | ? | ? | 1 | ID | API berita Indonesia untuk agent: headline per kanal, pencarian kata kunci, briefing terperingkat, … |
| ID-086 | Jakarta Post API | none | ? | ? | 1 | ID | API yang menyajikan berita dan data podcast dari media berita Jakarta Post. |
| ID-087 | The Lazy Media API | none | ? | ? | 1 | ID | API kumpulan berita game dan teknologi dari The Lazy Media. |

### 3.x Blockchain — 33 entri (no-auth 8, HTTPS-yes 2, auth-? 5)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1745 | Animica | none | no | yes | 1 | M | Post-quantum proof-of-work L1 blockchain explorer REST API and node JSON-RPC, with OpenAPI and Open… |
| M-1614 | Bitquery | apiKey | ? | yes | 2 | M+A | Onchain GraphQL APIs &amp; DEX APIs. |
| M-3454 | Bitquery | apiKey | no | yes | 2 | M+A | Onchain GraphQL APIs &amp; DEX APIs |
| M-0163 | Blockscout | apiKey | ? | yes | 2 | M+A | Multi-chain explorer for Ethereum and 100+ EVM chains. |
| M-1744 | Blockscout | apiKey | no | yes | 2 | M+A | Multi-chain explorer for Ethereum and 100+ EVM chains |
| M-0486 | Bscscan | apiKey | ? | yes | 2 | M+A | Binance Smart Chain explorer API. |
| M-2115 | Bscscan | apiKey | no | yes | 2 | M+A | Binance Smart Chain explorer API |
| M-1571 | Chainlink | ? | ? | ? | 2 | M | Build hybrid smart contracts with Chainlink. |
| M-3453 | Chainlink | none | no | no | 2 | M | Build hybrid smart contracts with Chainlink |
| M-1570 | Chainpoint | ? | ? | ? | 2 | M | Chainpoint is a global network for anchoring data to the Bitcoin blockchain. |
| M-3452 | Chainpoint | none | no | no | 2 | M | Chainpoint is a global network for anchoring data to the Bitcoin blockchain |
| M-0074 | ClearTrace | ? | ? | ? | 2 | M | Cross-frontend DEX attribution and execution quality data across Ethereum and L2s. |
| M-1743 | ClearTrace | none | no | yes | 2 | M | Cross-frontend DEX attribution and execution quality data across Ethereum and L2s |
| M-1496 | Covalent | apiKey | ? | unknown | 2 | M+A | Multi-blockchain data aggregator platform. |
| M-3451 | Covalent | apiKey | no | no | 2 | M+A | Multi-blockchain data aggregator platform |
| M-1413 | Etherscan | apiKey | ? | yes | 2 | M+A | Ethereum explorer API. |
| M-3450 | Etherscan | apiKey | no | yes | 2 | M+A | Ethereum explorer API |
| M-0484 | GetBlock | apiKey | ? | unknown | 2 | M+A | Blockchain RPC Node provider that supports over 50 multiple blockchains. |
| M-2114 | GetBlock | apiKey | no | no | 2 | M+A | Blockchain RPC Node provider that supports over 50 multiple blockchains |
| M-3449 | Helium | none | yes | no | 1 | M | Helium is a global, distributed network of Hotspots that create public, long-range wireless coverage |
| M-0406 | Layer4 | apiKey | ? | yes | 2 | M+A | Layer4 is a blockchain integration platform that supports no-code and API use. |
| M-1923 | Layer4 | apiKey | no | yes | 2 | M+A | Layer4 is a blockchain integration platform that supports no-code and API use |
| M-1067 | Nownodes | apiKey | ? | unknown | 2 | M+A | Blockchain-as-a-service solution that provides high-quality connection via API. |
| M-3448 | Nownodes | apiKey | no | no | 2 | M+A | Blockchain-as-a-service solution that provides high-quality connection via API |
| M-0832 | Steem | ? | ? | ? | 2 | M | Blockchain-based blogging and social media website. |
| M-3447 | Steem | none | no | no | 2 | M | Blockchain-based blogging and social media website |
| M-0804 | The Graph | apiKey | ? | unknown | 2 | M+A | Indexing protocol for querying networks like Ethereum with GraphQL. |
| M-3446 | The Graph | apiKey | no | no | 2 | M+A | Indexing protocol for querying networks like Ethereum with GraphQL |
| M-3445 | Walltime | none | yes | no | 1 | M | To retrieve Walltime&#x27;s market info |
| M-0675 | Watchdata | apiKey | ? | unknown | 2 | M+A | Provide simple and reliable API access to Ethereum blockchain. |
| M-3444 | Watchdata | apiKey | no | no | 2 | M+A | Provide simple and reliable API access to Ethereum blockchain |
| M-0085 | WealthVille | ? | ? | ? | 2 | M | Liquidity pool scores and Enter/Hold/Exit verdicts for Solana and EVM chains. |
| M-1742 | WealthVille | none | no | yes | 2 | M | Liquidity pool scores and Enter/Hold/Exit verdicts for Solana and EVM chains |

### 3.x Book — 1 entri (no-auth 0, HTTPS-yes 1, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3542 | AdoptAPet | apiKey | yes | yes | 2 | M+A | Resource to help get pets adopted |

### 3.x Books — 51 entri (no-auth 22, HTTPS-yes 5, auth-? 19)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3443 | A Bíblia Digital | apiKey | yes | no | 1 | M+A | Do not worry about managing the multiple versions of the Bible |
| M-3442 | Bhagavad Gita | OAuth | yes | yes | 1 | M+A | Bhagavad Gita text |
| M-1626 | Bhagavad Gita telugu | ? | ? | ? | 2 | M | Bhagavad Gita API in telugu and odia languages. |
| M-3441 | Bhagavad Gita telugu | none | no | yes | 2 | M | Bhagavad Gita API in telugu and odia languages |
| M-1625 | Bible-api | ? | ? | ? | 2 | M | Free Bible API with multiple languages. |
| M-3440 | Bible-api | none | no | yes | 2 | M | Free Bible API with multiple languages |
| M-0312 | Big Book | apiKey | ? | yes | 2 | M+A | The Big Book API allows you to semantically search, filter, sort, and recommend books. |
| M-1892 | Big Book | apiKey | no | yes | 2 | M+A | The Big Book API allows you to semantically search, filter, sort, and recommend books |
| M-3439 | British National Bibliography | none | no | no | 1 | M | Books |
| M-1481 | Crossref Metadata Search | ? | ? | ? | 2 | M | Books &amp; Articles Metadata. |
| M-3438 | Crossref Metadata Search | none | no | no | 2 | M | Books &amp; Articles Metadata |
| M-1357 | Ganjoor | OAuth | ? | yes | 2 | M+A | Classic Persian poetry works including access to related manuscripts, recitations and music tracks. |
| M-3437 | Ganjoor | OAuth | no | yes | 2 | M+A | Classic Persian poetry works including access to related manuscripts, recitations and music tracks |
| M-1322 | Google Books | OAuth | ? | unknown | 2 | M+A | Books. |
| M-3436 | Google Books | OAuth | no | no | 2 | M+A | Books |
| M-3435 | GurbaniNow | none | yes | no | 1 | M | Fast and Accurate Gurbani RESTful API |
| M-1299 | Gutendex | ? | ? | ? | 2 | M | Web-API for fetching data from Project Gutenberg Books Library. |
| M-3434 | Gutendex | none | no | no | 2 | M | Web-API for fetching data from Project Gutenberg Books Library |
| M-0491 | Harry Potter | ? | ? | ? | 2 | M | API to get data from Harry Potter books, movies and characters. |
| M-2113 | Harry Potter | none | no | yes | 2 | M | API to get data from Harry Potter books, movies and characters |
| M-0255 | Holy Bible API | ? | ? | ? | 2 | M | Free Bible API serving 800+ text translations and 40+ audio translations. |
| M-1821 | Holy Bible API | none | no | no | 2 | M | Free Bible API serving 800+ text translations and 40+ audio translations |
| M-0316 | Library Management | ? | ? | ? | 2 | M | Manage users, books, authors, loans and reviews. |
| M-1891 | Library Management | none | no | yes | 2 | M | Manage users, books, authors, loans and reviews |
| M-1007 | Open Library | ? | ? | ? | 2 | M | Books, book covers and related data. |
| M-3433 | Open Library | none | no | no | 2 | M | Books, book covers and related data |
| M-0978 | Penguin Publishing | ? | ? | ? | 2 | M | Books, book covers and related data. |
| M-3432 | Penguin Publishing | none | no | yes | 2 | M | Books, book covers and related data |
| M-0957 | PoetryDB | ? | ? | ? | 2 | M | Enables you to get instant data from our vast poetry collection. |
| M-3431 | PoetryDB | none | no | yes | 2 | M | Enables you to get instant data from our vast poetry collection |
| M-0926 | Quran | ? | ? | ? | 1 | M | RESTful Quran API with multiple languages. |
| M-0925 | Quran Cloud | ? | ? | ? | 2 | M | A RESTful Quran API to retrieve an Ayah, Surah, Juz or the entire Holy Quran. |
| M-3429 | Quran Cloud | none | no | yes | 2 | M | A RESTful Quran API to retrieve an Ayah, Surah, Juz or the entire Holy Quran |
| M-0924 | Quran-api | ? | ? | ? | 2 | M | Free Quran API Service with 90+ different languages and 400+ translations. |
| M-3430 | Quran-api | none | no | yes | 2 | M | Free Quran API Service with 90+ different languages and 400+ translations |
| M-3428 | Rig Veda | none | yes | no | 1 | M | Gods and poets, their categories, and the verse meters, with the mandal and sukta number |
| M-0043 | Scholar Sidekick | ? | ? | ? | 2 | M | Resolve scholarly IDs (DOI, PMID, ISBN, arXiv) and format citations in multiple styles. |
| M-1741 | Scholar Sidekick | none | no | yes | 2 | M | Resolve scholarly IDs (DOI, PMID, ISBN, arXiv) and format citations in multiple styles |
| M-0170 | Sefaria | ? | ? | ? | 2 | M | Jewish texts. |
| M-1740 | Sefaria | none | no | yes | 2 | M | Jewish texts |
| M-0526 | Stephen King | ? | ? | ? | 2 | M | The varied works and characters of the prolific author Stephen King. |
| M-2112 | Stephen King | none | no | no | 2 | M | The varied works and characters of the prolific author Stephen King |
| M-0806 | The Bible | apiKey | ? | unknown | 2 | M+A | Everything you need from the Bible in one discoverable place. |
| M-3427 | The Bible | apiKey | no | no | 2 | M+A | Everything you need from the Bible in one discoverable place |
| M-0790 | Thirukkural | ? | ? | ? | 2 | M | 1330 Thirukkural poems and explanation in Tamil and English. |
| M-3426 | Thirukkural | none | no | yes | 2 | M | 1330 Thirukkural poems and explanation in Tamil and English |
| M-3425 | Vedic Society | none | yes | no | 1 | M | Descriptions of all nouns (names, places, animals, things) from vedic literature |
| M-0631 | Wizard World | ? | ? | ? | 2 | M | Get information from the Harry Potter universe. |
| M-3424 | Wizard World | none | no | yes | 2 | M | Get information from the Harry Potter universe |
| M-0653 | Wolne Lektury | ? | ? | ? | 2 | M | API for obtaining information about e-books available on the WolneLektury.pl website. |
| M-3423 | Wolne Lektury | none | no | no | 2 | M | API for obtaining information about e-books available on the WolneLektury.pl website |

### 3.x Buku — 3 entri (no-auth 3, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-001 | Buku Indonesia | none | ? | ? | 1 | ID | Data terbuka buku Indonesia: cari berdasarkan ISBN, penulis, atau kategori. API statis tanpa API ke… |
| ID-002 | Bukuacak | none | ? | ? | 1 | ID | Bukuacak adalah API yang menyediakan data buku dengan berbagai filter, pengurutan, dan opsi pencari… |
| ID-003 | Masak Apa | none | ? | ? | 1 | ID | Buku resep makanan Indonesia. |

### 3.x Business — 66 entri (no-auth 8, HTTPS-yes 8, auth-? 5)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0010 | akta.pro | apiKey | ? | yes | 1 | M+A | Private company data, news signals and alternative data on 20M+ companies via one API. |
| M-1666 | Apache Superset | apiKey | ? | yes | 2 | M+A | API to manage your BI dashboards and data sources on Superset. |
| M-3422 | Apache Superset | apiKey | no | yes | 2 | M+A | API to manage your BI dashboards and data sources on Superset |
| M-0598 | ArvanCloud | apiKey | ? | no | 2 | M+A | Enables you to use ArvanCloud services. |
| M-2111 | ArvanCloud | apiKey | no | no | 2 | M+A | Enables you to use ArvanCloud services |
| M-0029 | CarbonSutra - Carbon Footprint Estimation for Organizations | ? | ? | ? | 1 | M | Carbon footprint for business travel, hotel stays, vehicles, freight, shipments, fuel and electrici… |
| M-1569 | Charity Search | apiKey | ? | unknown | 2 | M+A | Non-profit charity data. |
| M-3421 | Charity Search | apiKey | no | no | 2 | M+A | Non-profit charity data |
| M-3420 | Clearbit Logo | apiKey | yes | no | 1 | M+A | Search for company logos and embed them in your projects |
| M-1815 | CompanyData.com | apiKey | yes | yes | 1 | M+A | Connect your software to real-time company data from official trade registers. Search all active co… |
| M-0395 | CompanyEnrich | apiKey | ? | yes | 2 | M+A | API for B2B company data enrichment, domain enrichment, and website enrichment. |
| M-1903 | CompanyEnrich | apiKey | no | yes | 2 | M+A | API for B2B company data enrichment, domain enrichment, and website enrichment |
| M-1739 | Crustdata | apiKey | no | yes | 1 | M+A | People and company data covering profiles, headcount, funding and contacts |
| M-1437 | Domainsdb.info | ? | ? | ? | 2 | M | Registered Domain Names Search. |
| M-3419 | Domainsdb.info | none | no | no | 2 | M | Registered Domain Names Search |
| M-0067 | Fantastic Forms API | ? | ? | ? | 1 | M | REST API for Fantastic Forms — a modern form builder SaaS. Programmatically create forms, list subm… |
| M-1368 | Freelancer | OAuth | ? | unknown | 2 | M+A | Hire freelancers to get work done. |
| M-3418 | Freelancer | OAuth | no | no | 2 | M+A | Hire freelancers to get work done |
| M-1326 | Gmail | OAuth | ? | unknown | 2 | M+A | Flexible, RESTful access to the user&#x27;s inbox. |
| M-3417 | Gmail | OAuth | no | no | 2 | M+A | Flexible, RESTful access to the user&#x27;s inbox |
| M-1323 | Google Analytics | OAuth | ? | unknown | 2 | M+A | Collect, configure and analyze your data to reach the right audience. |
| M-3416 | Google Analytics | OAuth | no | no | 2 | M+A | Collect, configure and analyze your data to reach the right audience |
| M-1738 | Indexed | apiKey | no | no | 1 | M+A | Startup funding rounds, investors, and company tech stacks for founders, sales, and GTM engineers |
| M-1237 | Instatus | apiKey | ? | unknown | 2 | M+A | Post to and update maintenance and incidents on your status page through an HTTP REST API. |
| M-3415 | Instatus | apiKey | no | no | 2 | M+A | Post to and update maintenance and incidents on your status page through an HTTP REST API |
| M-0090 | Listings API | apiKey | ? | unknown | 2 | M+A | Manage business locations, sync listings across publishers, respond to reviews, publish posts, and … |
| M-1737 | Listings API | apiKey | no | no | 2 | M+A | Manage business locations, sync listings across publishers, respond to reviews, publish posts, and … |
| M-0300 | Logo.dev | apiKey | ? | yes | 2 | M+A | Automated company logo API that updates daily. Transform any domain or company name into verified l… |
| M-1889 | Logo.dev | apiKey | no | yes | 2 | M+A | Automated company logo API that updates daily. Transform any domain or company name into verified l… |
| M-0333 | LogoKit | apiKey | ? | unknown | 2 | M+A | Logo API for brands, stocks, and cryptocurrencies. |
| M-1888 | LogoKit | apiKey | no | no | 2 | M+A | Logo API for brands, stocks, and cryptocurrencies |
| M-1153 | Mailchimp | apiKey | ? | unknown | 2 | M+A | Send marketing campaigns and transactional mails. |
| M-3414 | Mailchimp | apiKey | no | no | 2 | M+A | Send marketing campaigns and transactional mails |
| M-1152 | mailjet | apiKey | ? | unknown | 2 | M+A | Marketing email can be sent and mail templates made in MJML or HTML can be sent using API. |
| M-3413 | mailjet | apiKey | no | no | 2 | M+A | Marketing email can be sent and mail templates made in MJML or HTML can be sent using API |
| M-1141 | markerapi | ? | ? | ? | 2 | M | Trademark Search. |
| M-3412 | markerapi | none | no | no | 2 | M | Trademark Search |
| M-0056 | Mydentify | ? | ? | ? | 2 | M | Startup-directory research and weekly product leaderboard data. |
| M-1736 | Mydentify | none | no | yes | 2 | M | Startup-directory research and weekly product leaderboard data |
| M-0375 | NioLeads | apiKey | ? | yes | 2 | M+A | LinkedIn Email Finder and Email Verifier. |
| M-1890 | NioLeads | apiKey | no | yes | 2 | M+A | LinkedIn Email Finder and Email Verifier |
| M-3411 | ORB Intelligence | apiKey | yes | no | 1 | M+A | Company lookup |
| M-1735 | Project Cost Estimator | apiKey | no | yes | 1 | M+A | Cost, timeline and complexity estimates for website, ecommerce and app projects |
| M-0906 | Redash | apiKey | ? | yes | 2 | M+A | Access your queries and dashboards on Redash. |
| M-3410 | Redash | apiKey | no | yes | 2 | M+A | Access your queries and dashboards on Redash |
| M-0143 | Renidly | apiKey | ? | yes | 1 | M+A | Resolve any B2B identityin milliseconds. |
| M-0856 | Smartsheet | OAuth | ? | no | 2 | M+A | Allows you to programmatically access and Smartsheet data and account information. |
| M-3409 | Smartsheet | OAuth | no | no | 2 | M+A | Allows you to programmatically access and Smartsheet data and account information |
| M-0840 | Square | OAuth | ? | unknown | 2 | M+A | Easy way to take payments, manage refunds, and help customers checkout online. |
| M-3408 | Square | OAuth | no | no | 2 | M+A | Easy way to take payments, manage refunds, and help customers checkout online |
| M-1734 | Statable | apiKey | no | no | 1 | M+A | Query cookieless, EU-hosted web analytics: visitors, traffic sources, campaigns, goals and funnels |
| M-0818 | SwiftKanban | apiKey | ? | unknown | 2 | M+A | Kanban software, Visualize Work, Increase Organizations Lead Time, Throughput &amp; Productivity. |
| M-3407 | SwiftKanban | apiKey | no | no | 2 | M+A | Kanban software, Visualize Work, Increase Organizations Lead Time, Throughput &amp; Productivity |
| M-3406 | Tenders in Hungary | none | yes | no | 1 | M | Get data for procurements in Hungary in JSON format |
| M-3405 | Tenders in Poland | none | yes | no | 1 | M | Get data for procurements in Poland in JSON format |
| M-3404 | Tenders in Romania | none | yes | no | 1 | M | Get data for procurements in Romania in JSON format |
| M-3403 | Tenders in Spain | none | yes | no | 1 | M | Get data for procurements in Spain in JSON format |
| M-3402 | Tenders in Ukraine | none | yes | no | 1 | M | Get data for procurements in Ukraine in JSON format |
| M-0779 | Tomba email finder | apiKey | ? | yes | 2 | M+A | Email Finder for B2B sales and email marketing and email verifier. |
| M-3401 | Tomba email finder | apiKey | no | yes | 2 | M+A | Email Finder for B2B sales and email marketing and email verifier |
| M-0737 | Trello | OAuth | ? | unknown | 2 | M+A | Boards, lists and cards to help you organize and prioritize your projects. |
| M-3400 | Trello | OAuth | no | no | 2 | M+A | Boards, lists and cards to help you organize and prioritize your projects |
| M-0238 | USPTO Trademark | apiKey | ? | yes | 2 | M+A | Trademark keyword search, availability, owner, serial search, attorney info, MCP ready. |
| M-1814 | USPTO Trademark | apiKey | no | yes | 2 | M+A | Trademark keyword search, availability, owner, serial search, attorney info, MCP ready |
| M-0111 | Zillapi | apiKey | ? | yes | 2 | M+A | US property data API — Zestimate, photos, taxes, price history. |
| M-1733 | Zillapi | apiKey | no | yes | 2 | M+A | US property data API — Zestimate, photos, taxes, price history |

### 3.x Calendar — 36 entri (no-auth 12, HTTPS-yes 1, auth-? 11)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1694 | Abstract Public Holidays | apiKey | ? | yes | 2 | M+A | National, regional, and religious holidays. 100 free requests on signup. |
| M-3399 | Abstract Public Holidays | apiKey | no | yes | 2 | M+A | Data on national, regional, and religious holidays via API |
| M-1585 | Calendarific | apiKey | ? | unknown | 2 | M+A | Worldwide Holidays. |
| M-3398 | Calendarific | apiKey | no | no | 2 | M+A | Worldwide Holidays |
| M-3397 | Checkiday - National Holiday API | apiKey | yes | no | 1 | M+A | Industry-leading Holiday API. Over 5,000 holidays and thousands of descriptions. Trusted by the Wor… |
| M-3396 | Church Calendar | none | no | no | 1 | M | Catholic liturgical calendar |
| M-1472 | Czech Namedays Calendar | ? | ? | ? | 2 | M | Lookup for a name and returns nameday date. |
| M-3395 | Czech Namedays Calendar | none | no | no | 2 | M | Lookup for a name and returns nameday date |
| M-0575 | DigiDates | ? | ? | ? | 2 | M | Various date and time calculations. |
| M-2110 | DigiDates | none | no | yes | 2 | M | Various date and time calculations |
| M-1394 | Festivo Public Holidays | apiKey | ? | yes | 2 | M+A | Fastest and most advanced public holiday and observance service on the market. |
| M-3394 | Festivo Public Holidays | apiKey | no | yes | 2 | M+A | Fastest and most advanced public holiday and observance service on the market |
| M-0492 | Generate iCAL | apiKey | ? | yes | 2 | M+A | Generates iCal calendar events that can be used across calendar applications. |
| M-2109 | Generate iCAL | apiKey | no | yes | 2 | M+A | Generates iCal calendar events that can be used across calendar applications |
| M-1321 | Google Calendar | OAuth | ? | unknown | 2 | M+A | Display, create and modify Google calendar events. |
| M-3393 | Google Calendar | OAuth | no | no | 2 | M+A | Display, create and modify Google calendar events |
| M-1287 | Hebrew Calendar | ? | ? | ? | 2 | M | Convert between Gregorian and Hebrew, fetch Shabbat and Holiday times, etc. |
| M-3392 | Hebrew Calendar | none | no | no | 2 | M | Convert between Gregorian and Hebrew, fetch Shabbat and Holiday times, etc |
| M-1281 | Holidays | apiKey | ? | unknown | 2 | M+A | Historical data regarding holidays. |
| M-3391 | Holidays | apiKey | no | no | 2 | M+A | Historical data regarding holidays |
| M-1175 | LectServe | ? | ? | ? | 2 | M | Protestant liturgical calendar. |
| M-3390 | LectServe | none | no | no | 2 | M | Protestant liturgical calendar |
| M-1099 | Nager.Date | ? | ? | ? | 2 | M | Public holidays for more than 90 countries. |
| M-3389 | Nager.Date | none | no | no | 2 | M | Public holidays for more than 90 countries |
| M-1098 | Namedays Calendar | ? | ? | ? | 2 | M | Provides namedays for multiple countries. |
| M-3388 | Namedays Calendar | none | no | yes | 2 | M | Provides namedays for multiple countries |
| M-1071 | Non-Working Days | ? | ? | ? | 3 | M | Database of ICS files for non working days. |
| M-1072 | Non-Working Days | ? | ? | ? | 3 | M | Simple REST API for checking working, non-working or short days for Russia, CIS, USA and other. |
| M-3387 | Non-Working Days | none | no | yes | 3 | M | Simple REST API for checking working, non-working or short days for Russia, CIS, USA and other |
| M-0525 | OpenHolidays API | ? | ? | ? | 2 | M | Public and school holidays for many countries via an open REST API. |
| M-2108 | OpenHolidays API | none | no | yes | 2 | M | Public and school holidays for many countries via an open REST API |
| M-2107 | Orthodox Church Calendar | none | no | no | 1 | M | Orthodox Church calendar |
| M-0889 | Russian Calendar | ? | ? | ? | 2 | M | Check if a date is a Russian holiday or not. |
| M-3386 | Russian Calendar | none | no | no | 2 | M | Check if a date is a Russian holiday or not |
| M-0724 | UK Bank Holidays | ? | ? | ? | 2 | M | Bank holidays in England and Wales, Scotland and Northern Ireland. |
| M-3385 | UK Bank Holidays | none | no | no | 2 | M | Bank holidays in England and Wales, Scotland and Northern Ireland |

### 3.x Cloud Storage & File Sharing — 43 entri (no-auth 6, HTTPS-yes 18, auth-? 3)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3384 | AnonFiles | none | yes | no | 1 | M | Upload and share your files anonymously |
| M-3383 | BayFiles | none | yes | no | 1 | M | Upload and share your files |
| M-1599 | Box | OAuth | ? | unknown | 2 | M+A | File Sharing and Storage. |
| M-3382 | Box | OAuth | no | no | 2 | M+A | File Sharing and Storage |
| M-0343 | Databricks | apiKey | ? | unknown | 4 | M+A | Manage Databricks workspaces, clusters, jobs, and notebooks via a Rest API. |
| M-1887 | Databricks | apiKey | no | no | 4 | M+A | Manage Databricks workspaces, clusters, jobs, and notebooks via a Rest API |
| M-1459 | ddownload | apiKey | ? | unknown | 2 | M+A | File Sharing and Storage. |
| M-3381 | ddownload | apiKey | no | no | 2 | M+A | File Sharing and Storage |
| M-0348 | Delta Lake | ? | ? | ? | 2 | M | Open-source storage framework enabling Lakehouse architecture with Spark, PrestoDB, Flink, Trino, H… |
| M-1886 | Delta Lake | none | no | no | 2 | M | Open-source storage framework enabling Lakehouse architecture with Spark, PrestoDB, Flink, Trino, H… |
| M-1434 | Dropbox | OAuth | ? | unknown | 2 | M+A | File Sharing and Storage. |
| M-3380 | Dropbox | OAuth | no | no | 2 | M+A | File Sharing and Storage |
| M-0668 | Fil One | apiKey | ? | yes | 2 | M+A | S3-compatible object storage API (formerly Web3 Storage). |
| M-1732 | Fil One | apiKey | no | yes | 2 | M+A | S3-compatible object storage API (formerly Web3 Storage) |
| M-1392 | File.io | ? | ? | ? | 2 | M | Super simple file sharing, convenient, anonymous and secure. |
| M-3379 | File.io | none | yes | no | 2 | M | Super simple file sharing, convenient, anonymous and secure |
| M-3378 | Filestack | apiKey | yes | no | 1 | M+A | Filestack File Uploader &amp; File Upload API |
| M-0585 | Gcore Storage | apiKey | ? | yes | 2 | M+A | S3-Compatible Object Storage is a fast and scalable cloud storage system by Gcore that gives you an… |
| M-2106 | Gcore Storage | apiKey | yes | yes | 2 | M+A | S3-Compatible Object Storage is a fast and scalable cloud storage system by Gcore that gives you an… |
| M-1324 | GoFile | apiKey | ? | unknown | 2 | M+A | Unlimited size file uploads for free. |
| M-3377 | GoFile | apiKey | yes | no | 2 | M+A | Unlimited size file uploads for free |
| M-1318 | Google Drive | OAuth | ? | unknown | 2 | M+A | File Sharing and Storage. |
| M-3376 | Google Drive | OAuth | yes | no | 2 | M+A | File Sharing and Storage |
| M-1298 | Gyazo | apiKey | ? | unknown | 2 | M+A | Save &amp; Share screen captures instantly. |
| M-3375 | Gyazo | apiKey | yes | no | 2 | M+A | Save &amp; Share screen captures instantly |
| M-1250 | Imgbb | apiKey | ? | unknown | 2 | M+A | Simple and quick private image sharing. |
| M-3374 | Imgbb | apiKey | yes | no | 2 | M+A | Simple and quick private image sharing |
| M-1058 | OneDrive | OAuth | ? | unknown | 2 | M+A | File Sharing and Storage. |
| M-3373 | OneDrive | OAuth | yes | no | 2 | M+A | File Sharing and Storage |
| M-3372 | Pantry | none | yes | yes | 1 | M | Free JSON storage for small projects |
| M-0981 | Pastebin | apiKey | ? | unknown | 2 | M+A | Plain Text Storage. |
| M-3371 | Pastebin | apiKey | yes | no | 2 | M+A | Plain Text Storage |
| M-0970 | Pinata | apiKey | ? | unknown | 2 | M+A | IPFS Pinning Services API. |
| M-3370 | Pinata | apiKey | yes | no | 2 | M+A | IPFS Pinning Services API |
| M-0929 | Quip | apiKey | ? | yes | 2 | M+A | File Sharing and Storage for groups. |
| M-3369 | Quip | apiKey | yes | yes | 2 | M+A | File Sharing and Storage for groups |
| M-0572 | Smash | apiKey | ? | yes | 2 | M+A | Upload large files on websites, mobile apps, SaaS solutions and custom workflows. |
| M-2105 | Smash | apiKey | yes | yes | 2 | M+A | Upload large files on websites, mobile apps, SaaS solutions and custom workflows |
| M-0829 | Storj | apiKey | ? | unknown | 2 | M+A | Decentralized Open-Source Cloud Storage. |
| M-3368 | Storj | apiKey | yes | no | 2 | M+A | Decentralized Open-Source Cloud Storage |
| M-0800 | The Null Pointer | ? | ? | ? | 2 | M | No-bullshit file hosting and URL shortening service. |
| M-3367 | The Null Pointer | none | yes | no | 2 | M | No-bullshit file hosting and URL shortening service |
| M-3366 | Web3 Storage | apiKey | yes | yes | 1 | M+A | File Sharing and Storage for Free with 1TB Space |

### 3.x Continuous Integration — 14 entri (no-auth 1, HTTPS-yes 5, auth-? 1)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1640 | Azure DevOps Health | apiKey | ? | no | 2 | M+A | Resource health helps you diagnose and get support when an Azure issue impacts your resources. |
| M-3365 | Azure DevOps Health | apiKey | no | no | 2 | M+A | Resource health helps you diagnose and get support when an Azure issue impacts your resources |
| M-1613 | Bitrise | apiKey | ? | unknown | 2 | M+A | Build tool and processes integrations to create efficient development pipelines. |
| M-3364 | Bitrise | apiKey | yes | no | 2 | M+A | Build tool and processes integrations to create efficient development pipelines |
| M-1587 | Buddy | OAuth | ? | unknown | 2 | M+A | The fastest continuous integration and continuous delivery platform. |
| M-3363 | Buddy | OAuth | yes | no | 2 | M+A | The fastest continuous integration and continuous delivery platform |
| M-1561 | CircleCI | apiKey | ? | unknown | 2 | M+A | Automate the software development process using continuous integration and continuous delivery. |
| M-3362 | CircleCI | apiKey | yes | no | 2 | M+A | Automate the software development process using continuous integration and continuous delivery |
| M-1530 | Codeship | apiKey | ? | unknown | 2 | M+A | Codeship is a Continuous Integration Platform in the cloud. |
| M-3361 | Codeship | apiKey | yes | no | 2 | M+A | Codeship is a Continuous Integration Platform in the cloud |
| M-0257 | EC2.shop API | ? | ? | ? | 2 | M | Get AWS service price right from your terminal. |
| M-1820 | EC2.shop API | none | no | no | 2 | M | Get AWS service price right from your terminal |
| M-0739 | Travis CI | apiKey | ? | unknown | 2 | M+A | Sync your GitHub projects with Travis CI to test your code in minutes. |
| M-3360 | Travis CI | apiKey | yes | no | 2 | M+A | Sync your GitHub projects with Travis CI to test your code in minutes |

### 3.x Cryptocurrency — 133 entri (no-auth 22, HTTPS-yes 68, auth-? 20)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3359 | 0x | none | yes | yes | 1 | M | API for querying token and pool stats across various liquidity pools |
| A-1035 | 0xArchive - Public APIs | apiKey | ? | no | 1 | A | Real-time and historical Hyperliquid and Lighter market data - A Collaborative List Of 1400+ Public… |
| M-0250 | 1inch | apiKey | ? | yes | 2 | M+A | API for querying decentralize exchange. |
| M-3358 | 1inch | apiKey | yes | yes | 2 | M+A | API for querying decentralize exchange |
| M-1675 | Alchemy Ethereum | apiKey | ? | yes | 2 | M+A | Ethereum Node-as-a-Service Provider. |
| M-3357 | Alchemy Ethereum | apiKey | yes | yes | 2 | M+A | Ethereum Node-as-a-Service Provider |
| M-3356 | apilayer coinlayer | apiKey | yes | no | 1 | M+A | Real-time Crypto Currency Exchange Rates |
| M-1622 | Binance | apiKey | ? | unknown | 2 | M+A | Exchange for Trading Cryptocurrencies based in China. |
| M-3355 | Binance | apiKey | yes | no | 2 | M+A | Exchange for Trading Cryptocurrencies based in China |
| M-3354 | Bitcambio | none | yes | no | 1 | M | Get the list of all traded assets in the exchange |
| M-3353 | BitcoinAverage | apiKey | yes | no | 1 | M+A | Digital Asset Price Data for the blockchain industry |
| M-3352 | BitcoinCharts | none | yes | no | 1 | M | Financial and Technical Data related to the Bitcoin Network |
| M-1617 | Bitfinex | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Trading Platform. |
| M-3351 | Bitfinex | apiKey | yes | no | 2 | M+A | Cryptocurrency Trading Platform |
| M-1615 | Bitmex | apiKey | ? | unknown | 2 | M+A | Real-Time Cryptocurrency derivatives trading platform based in Hong Kong. |
| M-3350 | Bitmex | apiKey | yes | no | 2 | M+A | Real-Time Cryptocurrency derivatives trading platform based in Hong Kong |
| M-3349 | Bittrex | apiKey | yes | no | 1 | M+A | Next Generation Crypto Trading Platform |
| M-3348 | Block | apiKey | yes | no | 1 | M+A | Bitcoin Payment, Wallet &amp; Transaction Data |
| M-0559 | BlockBee | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Payment Processor. |
| M-2104 | BlockBee | apiKey | yes | no | 2 | M+A | Cryptocurrency Payment Processor |
| M-1609 | Blockchain | apiKey | ? | unknown | 2 | M+A | Bitcoin Payment, Wallet &amp; Transaction Data. |
| M-3347 | Blockchain | apiKey | yes | no | 2 | M+A | Bitcoin Payment, Wallet &amp; Transaction Data |
| M-1608 | blockfrost Cardano | apiKey | ? | unknown | 2 | M+A | Interaction with the Cardano mainnet and several testnets. |
| M-3346 | blockfrost Cardano | apiKey | yes | no | 2 | M+A | Interaction with the Cardano mainnet and several testnets |
| M-1598 | Brave NewCoin | apiKey | ? | unknown | 2 | M+A | Real-time and historic crypto data from more than 200+ exchanges. |
| M-3345 | Brave NewCoin | apiKey | yes | no | 2 | M+A | Real-time and historic crypto data from more than 200+ exchanges |
| M-1588 | BtcTurk | apiKey | ? | yes | 2 | M+A | Real-time cryptocurrency data, graphs and API that allows buy&amp;sell. |
| M-3344 | BtcTurk | apiKey | yes | yes | 2 | M+A | Real-time cryptocurrency data, graphs and API that allows buy&amp;sell |
| M-0455 | Bybit | apiKey | ? | unknown | 2 | M+A | Cryptocurrency data feed and algorithmic trading. |
| M-3343 | Bybit | apiKey | yes | no | 2 | M+A | Cryptocurrency data feed and algorithmic trading |
| M-0025 | ByKaranteli | apiKey | ? | yes | 1 | M+A | Cross-exchange crypto derivatives data: funding rates, open interest, liquidation maps, options flo… |
| M-0077 | CabalSpy | apiKey | ? | unknown | 1 | M+A | Real-time KOL, smart money and whale wallet tracking across Solana, Ethereum, BNB Chain, Base and R… |
| M-0070 | Codex Data | apiKey | ? | yes | 1 | M+A | Real-time and historical token prices, charts and wallet data across 80+ blockchain networks. |
| M-1528 | CoinAPI | apiKey | ? | no | 2 | M+A | All Currency Exchanges integrate under a single api. |
| M-3342 | CoinAPI | apiKey | yes | no | 2 | M+A | All Currency Exchanges integrate under a single api |
| M-1527 | Coinbase | apiKey | ? | unknown | 2 | M+A | Bitcoin, Bitcoin Cash, Litecoin and Ethereum Prices. |
| M-3341 | Coinbase | apiKey | yes | no | 2 | M+A | Bitcoin, Bitcoin Cash, Litecoin and Ethereum Prices |
| M-1526 | Coinbase Pro | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Trading Platform. |
| M-3340 | Coinbase Pro | apiKey | yes | no | 2 | M+A | Cryptocurrency Trading Platform |
| M-1525 | CoinCap | ? | ? | ? | 2 | M | Real time Cryptocurrency prices through a RESTful API. |
| M-3339 | CoinCap | none | yes | no | 2 | M | Real time Cryptocurrency prices through a RESTful API |
| M-1524 | CoinDCX | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Trading Platform. |
| M-3338 | CoinDCX | apiKey | yes | no | 2 | M+A | Cryptocurrency Trading Platform |
| M-3337 | CoinDesk | none | yes | no | 1 | M | CoinDesk&#x27;s Bitcoin Price Index (BPI) in multiple currencies |
| M-1523 | CoinGecko | ? | ? | ? | 2 | M | Cryptocurrency Price, Market, and Developer/Social Data. |
| M-3336 | CoinGecko | none | yes | yes | 2 | M | Cryptocurrency Price, Market, and Developer/Social Data |
| M-1522 | Coinigy | apiKey | ? | unknown | 2 | M+A | Interacting with Coinigy Accounts and Exchange Directly. |
| M-3335 | Coinigy | apiKey | yes | no | 2 | M+A | Interacting with Coinigy Accounts and Exchange Directly |
| M-1521 | Coinlib | apiKey | ? | unknown | 2 | M+A | Crypto Currency Prices. |
| M-3334 | Coinlib | apiKey | yes | no | 2 | M+A | Crypto Currency Prices |
| M-0014 | CoinLobster | ? | ? | ? | 1 | M | Live executed whale trades across 15 exchanges and on-chain DEX with an unusualness radar. |
| M-1520 | Coinlore | ? | ? | ? | 2 | M | Cryptocurrencies prices, volume and more. |
| M-3333 | Coinlore | none | yes | no | 2 | M | Cryptocurrencies prices, volume and more |
| M-1519 | CoinMarketCap | apiKey | ? | unknown | 2 | M+A | Cryptocurrencies Prices. |
| M-3332 | CoinMarketCap | apiKey | yes | no | 2 | M+A | Cryptocurrencies Prices |
| M-1518 | Coinpaprika | ? | ? | ? | 2 | M | Cryptocurrencies prices, volume and more. |
| M-3331 | Coinpaprika | none | yes | yes | 2 | M | Cryptocurrencies prices, volume and more |
| M-1517 | CoinRanking | apiKey | ? | unknown | 2 | M+A | Live Cryptocurrency data. |
| M-3330 | CoinRanking | apiKey | yes | no | 2 | M+A | Live Cryptocurrency data |
| M-1516 | Coinremitter | apiKey | ? | unknown | 2 | M+A | Cryptocurrencies Payment &amp; Prices. |
| M-3329 | Coinremitter | apiKey | yes | no | 2 | M+A | Cryptocurrencies Payment &amp; Prices |
| M-0231 | CoinStats | apiKey | ? | yes | 2 | M+A | Blockchain and DeFi across 120+ chains, market, historical data, portfolio tracking, news, sentimen… |
| M-3328 | CoinStats | apiKey | yes | yes | 2 | M+A | Blockchain and DeFi across 120+ chains, market, historical data, portfolio tracking, news, sentimen… |
| M-1480 | CryptAPI | ? | ? | ? | 2 | M | Cryptocurrency Payment Processor. |
| M-3327 | CryptAPI | none | yes | no | 2 | M | Cryptocurrency Payment Processor |
| M-3326 | CryptingUp | none | yes | no | 1 | M | Cryptocurrency data |
| M-1479 | CryptoCompare | ? | ? | ? | 2 | M | Cryptocurrencies Comparison. |
| M-3325 | CryptoCompare | none | yes | no | 2 | M | Cryptocurrencies Comparison |
| M-0141 | CryptoLabel | ? | ? | ? | 1 | M | Free crypto address labels. Identify known addresses on major networks with a free API. |
| M-3324 | CryptoMarket | apiKey | yes | yes | 1 | M+A | Cryptocurrencies Trading platform |
| M-3323 | Cryptonator | none | yes | no | 1 | M | Cryptocurrencies Exchange Rates |
| M-0057 | DexPaprika | ? | ? | ? | 1 | M | DEX pools, tokens, prices and OHLCV across 36 blockchain networks. |
| M-1428 | dYdX | apiKey | ? | unknown | 2 | M+A | Decentralized cryptocurrency exchange. |
| M-3322 | dYdX | apiKey | yes | no | 2 | M+A | Decentralized cryptocurrency exchange |
| M-1412 | Ethplorer | apiKey | ? | unknown | 2 | M+A | Ethereum tokens, balances, addresses, history of transactions, contracts, and custom structures. |
| M-3321 | Ethplorer | apiKey | yes | no | 2 | M+A | Ethereum tokens, balances, addresses, history of transactions, contracts, and custom structures |
| M-1404 | EXMO | apiKey | ? | unknown | 2 | M+A | Cryptocurrencies exchange based in UK. |
| M-3320 | EXMO | apiKey | yes | no | 2 | M+A | Cryptocurrencies exchange based in UK |
| M-3319 | FTX | apiKey | yes | yes | 1 | M+A | Complete REST, websocket, and FTX APIs to suit your algorithmic trading needs |
| M-1356 | Gateio | apiKey | ? | unknown | 2 | M+A | API provides spot, margin and futures trading operations. |
| M-3318 | Gateio | apiKey | yes | no | 2 | M+A | API provides spot, margin and futures trading operations |
| M-1352 | Gemini | ? | ? | ? | 2 | M | Cryptocurrencies Exchange. |
| M-3317 | Gemini | none | yes | no | 2 | M | Cryptocurrencies Exchange |
| M-3316 | Hirak Exchange Rates | apiKey | yes | no | 1 | M+A | Exchange rates between 162 currency &amp; 300 crypto currency update each 5 min, accurate, no limits |
| M-1269 | Huobi | apiKey | ? | unknown | 2 | M+A | Seychelles based cryptocurrency exchange. |
| M-3315 | Huobi | apiKey | yes | no | 2 | M+A | Seychelles based cryptocurrency exchange |
| M-3314 | icy.tools | apiKey | yes | no | 1 | M+A | GraphQL based NFT API |
| M-1244 | Indodax | apiKey | ? | unknown | 3 | M+A | Trade your Bitcoin and other assets with rupiah. |
| M-3313 | Indodax | apiKey | yes | no | 3 | M+A | Trade your Bitcoin and other assets with rupiah |
| M-0448 | INFURA Ethereum | apiKey | ? | yes | 3 | M+A | Interaction with the Ethereum mainnet and several testnets. |
| M-1241 | INFURA Ethereum | apiKey | ? | yes | 3 | M+A | Interaction with the Ethereum mainnet and several testnets. |
| M-3312 | INFURA Ethereum | apiKey | yes | yes | 3 | M+A | Interaction with the Ethereum mainnet and several testnets |
| M-1185 | Kraken | apiKey | ? | unknown | 2 | M+A | Cryptocurrencies Exchange. |
| M-3311 | Kraken | apiKey | yes | no | 2 | M+A | Cryptocurrencies Exchange |
| M-1182 | KuCoin | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Trading Platform. |
| M-3310 | KuCoin | apiKey | yes | no | 2 | M+A | Cryptocurrency Trading Platform |
| M-3309 | Localbitcoins | none | yes | no | 1 | M | P2P platform to buy and sell Bitcoins |
| M-0004 | MadeOnSol | apiKey | ? | yes | 1 | M+A | Real-time Solana and Robinhood Chain data - KOL trades, deployer reputation, token risk, DEX stream… |
| M-1133 | Mempool | ? | ? | ? | 2 | M | Bitcoin API Service focusing on the transaction fee. |
| M-3308 | Mempool | none | yes | no | 2 | M | Bitcoin API Service focusing on the transaction fee |
| M-0397 | MercadoBitcoin | ? | ? | ? | 2 | M | Brazilian Cryptocurrency Information. |
| M-3307 | MercadoBitcoin | none | yes | no | 2 | M | Brazilian Cryptocurrency Information |
| M-1127 | Messari | ? | ? | ? | 2 | M | Provides API endpoints for thousands of crypto assets. |
| M-3306 | Messari | none | yes | no | 2 | M | Provides API endpoints for thousands of crypto assets |
| M-0165 | Mobula | apiKey | ? | yes | 1 | M+A | Real-time onchain market data, wallet portfolios, and trading streams across multiple chains. |
| M-1079 | Nexchange | ? | ? | ? | 2 | M | Automated cryptocurrency exchange service. |
| M-3305 | Nexchange | none | no | yes | 2 | M | Automated cryptocurrency exchange service |
| M-3304 | Nomics | apiKey | yes | yes | 1 | M+A | Historical and realtime cryptocurrency prices and market data |
| M-1068 | NovaDax | apiKey | ? | unknown | 2 | M+A | NovaDAX API to access all market data, trading management endpoints. |
| M-3303 | NovaDax | apiKey | yes | no | 2 | M+A | NovaDAX API to access all market data, trading management endpoints |
| M-0510 | OKEx | apiKey | ? | unknown | 2 | M+A | Cryptocurrency exchange based in Seychelles. |
| M-3302 | OKEx | apiKey | yes | no | 2 | M+A | Cryptocurrency exchange based in Seychelles |
| M-0534 | OpenSea | apiKey | ? | no | 2 | M+A | The Largest NFT Marketplace. |
| M-2103 | OpenSea | apiKey | yes | no | 2 | M+A | The Largest NFT Marketplace |
| M-0119 | Ophis | ? | ? | ? | 1 | M | Natural-language intent parser for DEX swaps across 11 EVM chains. |
| M-0953 | Poloniex | apiKey | ? | unknown | 2 | M+A | US based digital asset exchange. |
| M-3301 | Poloniex | apiKey | yes | no | 2 | M+A | US based digital asset exchange |
| M-1936 | Sellgate | none | yes | no | 1 | M | Cryptocurrency checkout creator |
| M-0134 | Sharpe | ? | ? | ? | 1 | M | Crypto market data for funding, futures, options, arbitrage, narratives, and news. |
| M-0854 | Solana JSON RPC | ? | ? | ? | 2 | M | Provides various endpoints to interact with the Solana Blockchain. |
| M-3300 | Solana JSON RPC | none | yes | no | 2 | M | Provides various endpoints to interact with the Solana Blockchain |
| M-3299 | Technical Analysis | apiKey | yes | no | 1 | M+A | Cryptocurrency prices and technical analysis |
| M-0590 | Trading View | OAuth | ? | unknown | 2 | M+A | Market price, data, graph for brokers and traders. |
| M-2102 | Trading View | OAuth | yes | no | 2 | M+A | Market price, data, graph for brokers and traders |
| M-0608 | Tron Network | ? | ? | ? | 2 | M | Provides various endpoints to interact with the Tron Blockchain. |
| M-2101 | Tron Network | none | yes | no | 2 | M | Provides various endpoints to interact with the Tron Blockchain |
| M-0693 | VALR | apiKey | ? | unknown | 2 | M+A | Cryptocurrency Exchange based in South Africa. |
| M-3298 | VALR | apiKey | yes | no | 2 | M+A | Cryptocurrency Exchange based in South Africa |
| M-0035 | VaultVision | ? | ? | ? | 1 | M | Read-only Hyperliquid vault data, risk rankings, and research signals. |
| M-0647 | WorldCoinIndex | apiKey | ? | unknown | 2 | M+A | Cryptocurrencies Prices. |
| M-3297 | WorldCoinIndex | apiKey | yes | no | 2 | M+A | Cryptocurrencies Prices |
| M-0604 | ZMOK | ? | ? | ? | 2 | M | Ethereum JSON RPC API and Web3 provider. |
| M-3296 | ZMOK | none | yes | no | 2 | M | Ethereum JSON RPC API and Web3 provider |

### 3.x Cuaca — 3 entri (no-auth 3, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-100 | API & Graphql Cuaca BMKG | none | ? | ? | 1 | ID | Ramalan Cuaca konversi dari format XML ke JSON sumber dari API BMKG. Sudah tersedia dalam versi Gra… |
| ID-101 | BMKG Json API | none | ? | ? | 1 | ID | Ramalan cuaca Indonesia sampai 3 hari kedepan Import dari BMKG dalam bentuk JSON. |
| ID-102 | Info Gempa & Cuaca API | none | ? | ? | 1 | ID | REST API informasi gempa terkini dan cuaca kota besar di 35 provinsi dalam 3 harian, sumber data BM… |

### 3.x Currency Exchange — 54 entri (no-auth 8, HTTPS-yes 27, auth-? 9)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1703 | 1Forge | apiKey | ? | unknown | 2 | M+A | Forex currency market data. |
| M-3295 | 1Forge | apiKey | yes | no | 2 | M+A | Forex currency market data |
| M-0126 | AllRatesToday | apiKey | ? | yes | 1 | M+A | Real-time exchange rates for 160+ currencies with historical data. |
| M-3294 | Amdoren | apiKey | yes | no | 1 | M+A | Free currency API with over 150 currencies |
| M-3293 | apilayer fixer.io | apiKey | no | no | 1 | M+A | Exchange rates and currency conversion |
| M-0131 | ApogeoAPI | apiKey | ? | yes | 1 | M+A | Geographic data, live rates and IP geo in one API. |
| M-1633 | Bank of Russia | ? | ? | ? | 2 | M | Exchange rates and currency conversion. |
| M-3292 | Bank of Russia | none | yes | no | 2 | M | Exchange rates and currency conversion |
| M-2100 | BCV (Banco Central de Venezuela) Exchange rate | apiKey | yes | no | 1 | M+A | Exchange rates of the BCV (Central Bank of Venezuela) API |
| M-0109 | Cambio Uruguay | ? | ? | ? | 1 | M | Real-time buy/sell rates from every Uruguayan exchange house, with conversion and history. |
| M-0493 | Convert Currency to Multiple Currencies | apiKey | ? | yes | 2 | M+A | Convert currencies from a source currency to multiple target currencies. |
| M-2094 | Convert Currency to Multiple Currencies | apiKey | yes | yes | 2 | M+A | Convert currencies from a source currency to multiple target currencies. |
| M-1477 | Currency-api | ? | ? | ? | 2 | M | Free Currency Exchange Rates API with 150+ Currencies &amp; No Rate Limits. |
| M-3291 | Currency-api | none | yes | yes | 2 | M | Free Currency Exchange Rates API with 150+ Currencies &amp; No Rate Limits |
| M-0579 | Currencyapi | apiKey | ? | yes | 2 | M+A | Currency Conversion API and cryptocurrency prices, updated minutely. |
| M-2099 | Currencyapi | apiKey | yes | yes | 2 | M+A | Currency Conversion API and cryptocurrency prices, updated minutely |
| M-1476 | CurrencyFreaks | apiKey | ? | yes | 2 | M+A | Provides current and historical currency exchange rates with free plan 1K requests/month. |
| M-3290 | CurrencyFreaks | apiKey | yes | yes | 2 | M+A | Provides current and historical currency exchange rates with free plan 1K requests/month |
| M-3289 | Currencylayer | apiKey | yes | no | 1 | M+A | Exchange rates and currency conversion |
| M-1475 | CurrencyScoop | apiKey | ? | yes | 2 | M+A | Real-time and historical currency rates JSON API. |
| M-3288 | CurrencyScoop | apiKey | yes | yes | 2 | M+A | Real-time and historical currency rates JSON API |
| M-1471 | Czech National Bank | ? | ? | ? | 2 | M | A collection of exchange rates. |
| M-3287 | Czech National Bank | none | yes | no | 2 | M | A collection of exchange rates |
| M-1423 | Economia.Awesome | ? | ? | ? | 2 | M | Portuguese free currency prices and conversion with no rate limits. |
| M-3286 | Economia.Awesome | none | yes | no | 2 | M | Portuguese free currency prices and conversion with no rate limits |
| M-0248 | EuroRates | ? | ? | ? | 2 | M | Exchange rates for EUR pairs, historical and real-time data. |
| M-1813 | EuroRates | none | yes | no | 2 | M | Exchange rates for EUR pairs, historical and real-time data |
| M-0125 | Exchange-Rate | apiKey | ? | yes | 1 | M+A | Live currency exchange rates and conversion for 160+ currencies. |
| M-1406 | ExchangeRate-API | apiKey | ? | yes | 2 | M+A | Free currency conversion. |
| M-3285 | ExchangeRate-API | apiKey | yes | yes | 2 | M+A | Free currency conversion |
| M-1405 | Exchangerate.host | apiKey | ? | unknown | 2 | M+A | Free foreign exchange &amp; crypto rates API. |
| M-3284 | Exchangerate.host | apiKey | yes | no | 2 | M+A | Free foreign exchange &amp; crypto rates API |
| M-3283 | Exchangeratesapi.io | apiKey | yes | yes | 1 | M+A | Exchange rates with currency conversion |
| M-1373 | Frankfurter | ? | ? | ? | 2 | M | Exchange rates, currency conversion and time series. |
| M-3282 | Frankfurter | none | yes | yes | 2 | M | Exchange rates, currency conversion and time series |
| M-3281 | FreeForexAPI | apiKey | yes | no | 1 | M+A | Real-time foreign exchange rates for major currency pairs |
| M-0423 | FxFeed.io | apiKey | ? | yes | 2 | M+A | Foreign exchange rates, currency conversion and time series data. |
| M-1935 | FxFeed.io | apiKey | yes | yes | 2 | M+A | Foreign exchange rates, currency conversion and time series data |
| M-0538 | FxRatesAPI | apiKey | ? | no | 2 | M+A | Real-time exchange rates, historical rates and currency conversion. |
| M-2098 | FxRatesAPI | apiKey | yes | no | 2 | M+A | Real-time exchange rates, historical rates and currency conversion |
| M-2097 | FyGraph | apiKey | yes | yes | 1 | M+A | GraphQL API of latest 1.000+ crypto and 167+ fiat updated every minute |
| M-0514 | Manyapis | apiKey | ? | yes | 3 | M+A | Exchange rates and currency conversion with free plan 50 requests/day. |
| M-2096 | Manyapis | apiKey | yes | yes | 3 | M+A | Exchange rates and currency conversion with free plan 50 requests/day |
| M-0616 | MetalpriceAPI | apiKey | ? | unknown | 2 | M+A | Real-time and historical exchange rates and currency conversion API. |
| M-2095 | MetalpriceAPI | apiKey | yes | no | 2 | M+A | Real-time and historical exchange rates and currency conversion API |
| M-1094 | National Bank of Poland | ? | ? | ? | 2 | M | A collection of currency exchange rates (data in XML and JSON). |
| M-3280 | National Bank of Poland | none | yes | yes | 2 | M | A collection of currency exchange rates (data in XML and JSON) |
| M-0289 | RBA Exchange Rates API | apiKey | ? | yes | 2 | M+A | Real-time and historical Reserve Bank of Australia (RBA) exchange rates API. |
| M-1885 | RBA Exchange Rates API | apiKey | yes | yes | 2 | M+A | Real-time and historical Reserve Bank of Australia (RBA) exchange rates API |
| M-0044 | RealMarketAPI | apiKey | ? | unknown | 1 | M+A | Access real-time gold, forex, crypto, and stock market data with ultra-low latency and simple REST … |
| M-0360 | Unirate | apiKey | ? | yes | 2 | M+A | Free Exchange Rates and Currency Conversion. |
| M-1884 | Unirate | apiKey | yes | yes | 2 | M+A | Free Exchange Rates and Currency Conversion |
| M-0692 | VATComply.com | ? | ? | ? | 2 | M | Exchange rates, geolocation and VAT number validation. |
| M-3279 | VATComply.com | none | yes | yes | 2 | M | Exchange rates, geolocation and VAT number validation |

### 3.x Data Validation — 25 entri (no-auth 3, HTTPS-yes 11, auth-? 3)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0149 | ApexVerify | X-Mashape-Key | ? | no | 1 | M+A | Verify emails, phone numbers, and addresses with real-time accuracy. Keep your contact data clean, … |
| M-0530 | API Adresse | ? | ? | ? | 2 | M | Official French address validation service. |
| M-2093 | API Adresse | none | yes | no | 2 | M | Official French address validation service |
| M-0504 | Brevo Suit | apiKey | ? | yes | 2 | M+A | Connection for brevo CRM suite. |
| M-2092 | Brevo Suit | apiKey | yes | yes | 2 | M+A | Connection for brevo CRM suite |
| M-1168 | Lob.com | apiKey | ? | unknown | 2 | M+A | US Address Verification. |
| M-3278 | Lob.com | apiKey | yes | no | 2 | M+A | US Address Verification |
| M-0344 | Nonprofit Check Plus | apiKey | ? | unknown | 2 | M+A | Verify charities via EIN using IRS, PUB78, BMF &amp; OFAC data for compliance and legitimacy. |
| M-1883 | Nonprofit Check Plus | apiKey | yes | no | 2 | M+A | Verify charities via EIN using IRS, PUB78, BMF &amp; OFAC data for compliance and legitimacy |
| M-0947 | Postman Echo | ? | ? | ? | 2 | M | Test api server to receive and return value from HTTP method. |
| M-3277 | Postman Echo | none | yes | no | 2 | M | Test api server to receive and return value from HTTP method |
| M-0937 | PurgoMalum | ? | ? | ? | 2 | M | Content validator against profanity &amp; obscenity. |
| M-3276 | PurgoMalum | none | no | no | 2 | M | Content validator against profanity &amp; obscenity |
| M-0707 | US Autocomplete | apiKey | ? | yes | 2 | M+A | Enter address data quickly with real-time address suggestions. |
| M-3275 | US Autocomplete | apiKey | yes | yes | 2 | M+A | Enter address data quickly with real-time address suggestions |
| M-0706 | US Extract | apiKey | ? | yes | 2 | M+A | Extract postal addresses from any text including emails. |
| M-3274 | US Extract | apiKey | yes | yes | 2 | M+A | Extract postal addresses from any text including emails |
| M-0705 | US Street Address | apiKey | ? | yes | 2 | M+A | Validate and append data for any US postal address. |
| M-3273 | US Street Address | apiKey | yes | yes | 2 | M+A | Validate and append data for any US postal address |
| M-0488 | Validate UK Postcodes | apiKey | ? | yes | 2 | M+A | This API validates postal codes within UK. |
| M-2091 | Validate UK Postcodes | apiKey | yes | yes | 2 | M+A | This API validates postal codes within UK |
| M-0577 | VatcheckAPI | apiKey | ? | yes | 2 | M+A | VAT Number Validation &amp; Lookup REST API. |
| M-2090 | VatcheckAPI | apiKey | yes | yes | 2 | M+A | VAT Number Validation &amp; Lookup REST API |
| M-3272 | vatlayer | apiKey | yes | no | 1 | M+A | VAT number validation |
| M-0194 | VerifyEd | apiKey | ? | yes | 1 | M+A | Verify academic credentials — search 912K+ schools, detect diploma mills worldwide. |

### 3.x Development — 365 entri (no-auth 65, HTTPS-yes 191, auth-? 57)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1701 | 24 Pull Requests | ? | ? | ? | 2 | M | Project to promote open source collaboration during December. |
| M-3271 | 24 Pull Requests | none | yes | yes | 2 | M | Project to promote open source collaboration during December |
| M-0411 | Abacus | ? | ? | ? | 2 | M | Free and simple counting service. You can use it to track page hits and specific events. |
| M-1922 | Abacus | none | yes | yes | 2 | M | Free and simple counting service. You can use it to track page hits and specific events |
| M-1693 | Abstract Screenshot | apiKey | ? | yes | 2 | M+A | Programmatic screenshots of a web page. 100 free requests on signup. |
| M-3270 | Abstract Screenshot | apiKey | yes | yes | 2 | M+A | Take programmatic screenshots of web pages from any website |
| M-0226 | Agent Gateway | apiKey | ? | yes | 2 | M+A | 34+ AI agent infrastructure services including memory, wallets, and scheduling. |
| M-1812 | Agent Gateway | apiKey | yes | yes | 2 | M+A | 34+ AI agent infrastructure services including memory, wallets, and scheduling |
| M-0108 | AgentDeals | ? | ? | ? | 1 | M | Search and compare developer free tiers, startup credits, and pricing changes. |
| M-1681 | Agify.io | ? | ? | ? | 2 | M | Estimates the age from a first name. |
| M-3269 | Agify.io | none | yes | yes | 2 | M | Estimates the age from a first name |
| M-0133 | Amazonscraperapi | apiKey | ? | no | 1 | M+A | Amazon product, search &amp; batch scraping API with residential proxies (1000 free). |
| M-1715 | AnyAPI | API Key | yes | no | 1 | M+A | Collection of RESTful APIs |
| M-1665 | API Grátis | ? | ? | ? | 2 | M | Multiples services and public APIs. |
| M-3268 | API Grátis | none | yes | no | 2 | M | Multiples services and public APIs |
| M-0314 | API League | apiKey | ? | yes | 2 | M+A | World-class APIs in a single hub. |
| M-1882 | API League | apiKey | yes | yes | 2 | M+A | World-class APIs in a single hub |
| M-0189 | API Status Check | ? | ? | ? | 1 | M | Real-time status and uptime monitoring for 270+ APIs and services. |
| M-1662 | ApicAgent | ? | ? | ? | 2 | M | Extract device details from user-agent string. |
| M-3267 | ApicAgent | none | yes | yes | 2 | M | Extract device details from user-agent string |
| M-1661 | ApiFlash | apiKey | ? | unknown | 2 | M+A | Chrome based screenshot API for developers. |
| M-3266 | ApiFlash | apiKey | yes | no | 2 | M+A | Chrome based screenshot API for developers |
| M-0160 | APILayer | ? | ? | ? | 1 | M | APILayer is a unified API marketplace with 40+ production-ready APIs for finance, geolocation, weat… |
| M-3265 | apilayer userstack | OAuth | yes | no | 1 | M+A | Secure User-Agent String Lookup JSON API |
| M-1660 | APIs.guru | ? | ? | ? | 2 | M | Wikipedia for Web APIs, OpenAPI/Swagger specs for public APIs. |
| M-3264 | APIs.guru | none | yes | no | 2 | M | Wikipedia for Web APIs, OpenAPI/Swagger specs for public APIs |
| M-2089 | ApyHub | apiKey | yes | yes | 1 | M+A | 110+ APIs to add to your next software application |
| M-1881 | ApyHub APIs: A Complete API Catalog | apiKey | yes | yes | 1 | M+A | Build and ship faster with 150+ APIs to connect to your application |
| M-1838 | ApyHub APIs: Secure APIs for Every Application | apiKey | yes | yes | 1 | M+A | Build and ship faster with 150+ APIs to connect to your application |
| M-0471 | ApyHub: A Complete API Catalog | apiKey | ? | yes | 2 | M+A | Build and ship applications that scale using certified APIs for every use case. |
| M-1811 | ApyHub: A Complete API Catalog | apiKey | yes | yes | 2 | M+A | Build and ship applications that scale using certified APIs for every use case |
| M-0102 | ASORadar | apiKey | ? | unknown | 1 | M+A | App Store and Google Play reviews, ratings, rankings and app metadata. |
| M-0276 | AutoChangelog | apiKey | ? | yes | 2 | M+A | Automatically creates changelog entries from deployments by analyzing pull requests, commits, and c… |
| M-1880 | AutoChangelog | apiKey | yes | yes | 2 | M+A | Automatically creates changelog entries from deployments by analyzing pull requests, commits, and c… |
| M-0318 | Autom | apiKey | ? | yes | 2 | M+A | Our SERP API delivers lightning-fast Google search results at unbeatable prices. Built for develope… |
| M-1879 | Autom | apiKey | yes | yes | 2 | M+A | Our SERP API delivers lightning-fast Google search results at unbeatable prices. Built for develope… |
| M-1641 | Azure DevOps | apiKey | ? | unknown | 2 | M+A | The Azure DevOps basic components of a REST API request/response pair. |
| M-3263 | Azure DevOps | apiKey | yes | no | 2 | M+A | The Azure DevOps basic components of a REST API request/response pair |
| M-3262 | Base | apiKey | yes | yes | 1 | M+A | Building quick backends |
| M-1628 | Beeceptor | ? | ? | ? | 2 | M | Build a mock Rest API endpoint in seconds. |
| M-3261 | Beeceptor | none | yes | yes | 2 | M | Build a mock Rest API endpoint in seconds |
| M-1618 | Bitbucket | OAuth | ? | unknown | 2 | M+A | Bitbucket API. |
| M-3260 | Bitbucket | OAuth | yes | no | 2 | M+A | Bitbucket API |
| M-3259 | Blague.xyz | apiKey | yes | yes | 1 | M+A | La plus grande API de Blagues FR/The biggest FR jokes API |
| M-1610 | Blitapp | apiKey | ? | unknown | 2 | M+A | Schedule screenshots of web pages and sync them to your cloud. |
| M-3258 | Blitapp | apiKey | yes | no | 2 | M+A | Schedule screenshots of web pages and sync them to your cloud |
| M-1606 | Blynk-Cloud | apiKey | ? | unknown | 2 | M+A | Control IoT Devices from Blynk IoT Cloud. |
| M-3257 | Blynk-Cloud | apiKey | no | no | 2 | M+A | Control IoT Devices from Blynk IoT Cloud |
| M-3256 | Bored | none | yes | no | 1 | M | Find random activities to fight boredom |
| M-3255 | Brainshop.ai | apiKey | yes | yes | 1 | M+A | Make A Free A.I Brain |
| M-0263 | Brand.dev | apiKey | ? | yes | 2 | M+A | API to personalize your product with logos, colors, and company info from any domain. |
| M-1866 | Brand.dev | apiKey | yes | yes | 2 | M+A | API to personalize your product with logos, colors, and company info from any domain |
| M-0002 | Brandfetch Logo API | apiKey | ? | yes | 1 | M+A | Brand logo api for designed for developers supports over 5 million brands. |
| M-0464 | Brave Search API | apiKey | ? | no | 2 | M+A | An index of billions of pages in a single call. |
| M-1958 | Brave Search API | apiKey | yes | no | 2 | M+A | An index of billions of pages in a single call |
| M-0515 | BrowserCat | apiKey | ? | yes | 2 | M+A | Headless browser API for automation, scraping, and more. |
| M-2088 | BrowserCat | apiKey | yes | yes | 2 | M+A | Headless browser API for automation, scraping, and more |
| M-1589 | Browshot | apiKey | ? | yes | 2 | M+A | Easily make screenshots of web pages in any screen size, as any device. |
| M-3254 | Browshot | apiKey | yes | yes | 2 | M+A | Easily make screenshots of web pages in any screen size, as any device |
| M-1878 | Cache Horse | apiKey | yes | yes | 1 | M+A | Combine/batch &amp; cache multiple HTTP requests to save on API quotas, speed up &amp; simplify you… |
| M-1575 | CDNJS | ? | ? | ? | 2 | M | Library info on CDNJS. |
| M-3253 | CDNJS | none | yes | no | 2 | M | Library info on CDNJS |
| M-3252 | Changelogs.md | none | yes | no | 1 | M | Structured changelog metadata from open source projects |
| M-1877 | ChatterBox | apiKey | yes | yes | 1 | M+A | One API for meeting bots on Zoom, Meet &amp; Teams |
| M-1562 | Ciprand | ? | ? | ? | 2 | M | Secure random string generator. |
| M-3251 | Ciprand | none | yes | no | 2 | M | Secure random string generator |
| M-0183 | Citability | ? | ? | ? | 1 | M | AI visibility scoring for domains: ADP, llms.txt, Schema.org, MCP endpoints. |
| M-1541 | Cloudflare Trace | ? | ? | ? | 2 | M | Get IP Address, Timestamp, User Agent, Country Code, IATA, HTTP Version, TLS/SSL Version &amp; More. |
| M-3250 | Cloudflare Trace | none | yes | yes | 2 | M | Get IP Address, Timestamp, User Agent, Country Code, IATA, HTTP Version, TLS/SSL Version &amp; More |
| M-3249 | Codex | none | yes | no | 1 | M | Online Compiler for Various Languages |
| M-1506 | Contentful Images | apiKey | ? | yes | 2 | M+A | Used to retrieve and apply transformations to images. |
| M-3248 | Contentful Images | apiKey | yes | yes | 2 | M+A | Used to retrieve and apply transformations to images |
| M-0180 | CoreClaw | apiKey | ? | unknown | 1 | M+A | Real-time public data, ready to use. Extract web data from Amazon, TikTok, Google Maps and more wit… |
| M-1500 | CORS Proxy | ? | ? | ? | 2 | M | Get around the dreaded CORS error by using this proxy as a middle man. |
| M-3247 | CORS Proxy | none | yes | yes | 2 | M | Get around the dreaded CORS error by using this proxy as a middle man |
| M-0369 | Corsfix | ? | ? | ? | 2 | M | Corsfix lets you fetch any resource and bypass CORS errors, free for development environment. |
| M-1876 | Corsfix | none | yes | yes | 2 | M | Corsfix lets you fetch any resource and bypass CORS errors, free for development environment |
| M-3246 | CountAPI | none | yes | yes | 1 | M | Free and simple counting service. You can use it to track page hits and specific events |
| M-1837 | CSC to JSON API | apiKey | yes | yes | 1 | M+A | Convert CSV files to JSON with this API. Ideal for developers who want to automate data workflows a… |
| M-0259 | CSV to JSON API | apiKey | ? | yes | 1 | M+A | Convert CSV files to JSON with this API. Ideal for developers who want to automate data workflows a… |
| M-1462 | Databricks | apiKey | ? | yes | 4 | M+A | Service to manage your databricks account,clusters, notebooks, jobs and workspaces. |
| M-3245 | Databricks | apiKey | yes | no | 4 | M+A | Service to manage your databricks account,clusters, notebooks, jobs and workspaces |
| M-0203 | DATPAQ | apiKey | ? | yes | 1 | M+A | Developer-first APIs. Enterprise-ready infrastructure. Sampla data, avatars, image processing and a… |
| M-1447 | DigitalOcean Status | ? | ? | ? | 2 | M | Status of all DigitalOcean services. |
| M-3244 | DigitalOcean Status | none | yes | no | 2 | M | Status of all DigitalOcean services |
| M-1440 | Docker Hub | apiKey | ? | yes | 2 | M+A | Interact with Docker Hub. |
| M-3243 | Docker Hub | apiKey | yes | yes | 2 | M+A | Interact with Docker Hub |
| M-1438 | DomainDb Info | ? | ? | ? | 2 | M | Domain name search to find all domains containing particular words/phrases/etc. |
| M-3242 | DomainDb Info | none | yes | no | 2 | M | Domain name search to find all domains containing particular words/phrases/etc |
| M-0075 | DownStatus | ? | ? | ? | 1 | M | Real-time status for GitHub, AWS, Discord and 90+ services. |
| M-1403 | ExtendsClass JSON Storage | ? | ? | ? | 2 | M | A simple JSON store API. |
| M-3241 | ExtendsClass JSON Storage | none | yes | yes | 2 | M | A simple JSON store API |
| M-0081 | FireDash Fire Hydrant Public API | apiKey | ? | yes | 1 | M+A | Live fire hydrant data: location, flow rate in GPM, and whether each hydrant is in or out of servic… |
| M-0354 | Form Creation API | apiKey | ? | yes | 2 | M+A | Create and manage customizable forms within your applications. |
| M-1875 | Form Creation API | apiKey | yes | yes | 2 | M+A | Create and manage customizable forms within your applications |
| M-0307 | Format JSON Online Dummy API | ? | ? | ? | 2 | M | A free tool to generate dummy JSON data for testing and prototyping. |
| M-1874 | Format JSON Online Dummy API | none | yes | yes | 2 | M | A free tool to generate dummy JSON data for testing and prototyping. |
| M-0225 | FormForge | ? | ? | ? | 2 | M | Generate styled, accessible HTML forms from JSON definitions with validation. |
| M-1810 | FormForge | none | yes | yes | 2 | M | Generate styled, accessible HTML forms from JSON definitions with validation |
| M-0583 | Gcore CDN | apiKey | ? | yes | 2 | M+A | Make your app fast and responsive for a global audience with Gcore CDN. |
| M-2086 | Gcore CDN | apiKey | yes | yes | 2 | M+A | Make your app fast and responsive for a global audience with Gcore CDN. |
| M-0582 | Gcore Cloud | apiKey | ? | yes | 2 | M+A | Scalable, secure, and reliable hybrid cloud services anywhere in the world. |
| M-2085 | Gcore Cloud | apiKey | yes | yes | 2 | M+A | Scalable, secure, and reliable hybrid cloud services anywhere in the world. |
| M-0586 | Gcore DNS | apiKey | ? | yes | 2 | M+A | Fast and resilient DNS hosting service by Gcore. Improve the performance and availability of your o… |
| M-2084 | Gcore DNS | apiKey | yes | yes | 2 | M+A | Fast and resilient DNS hosting service by Gcore. Improve the performance and availability of your o… |
| M-3240 | GeekFlare | apiKey | yes | no | 3 | M+A | Provide numerous capabilities for important testing and monitoring methods for websites |
| M-1713 | Geekflare API | API Key | yes | no | 1 | M+A | Web scraping, screenshots, and DNS tools via API. |
| M-1351 | Genderize.io | ? | ? | ? | 2 | M | Estimates a gender from a first name. |
| M-3239 | Genderize.io | none | yes | yes | 2 | M | Estimates a gender from a first name |
| M-0475 | Generate Full Webpage Screenshot | apiKey | ? | yes | 2 | M+A | Dynamically capture full page screenshots of websites. |
| M-2087 | Generate Full Webpage Screenshot | apiKey | yes | yes | 2 | M+A | Dynamically capture full page screenshots of websites. |
| M-3238 | GETPing | apiKey | yes | no | 1 | M+A | Trigger an email notification with a simple GET request |
| M-1333 | Ghost | apiKey | ? | yes | 2 | M+A | Get Published content into your Website, App or other embedded media. |
| M-3237 | Ghost | apiKey | yes | yes | 2 | M+A | Get Published content into your Website, App or other embedded media |
| M-1330 | GitHub | OAuth | ? | yes | 2 | M+A | Make use of GitHub repositories, code and user info programmatically. |
| M-3236 | GitHub | OAuth | yes | yes | 2 | M+A | Make use of GitHub repositories, code and user info programmatically |
| M-1327 | Gitlab | OAuth | ? | unknown | 2 | M+A | Automate GitLab interaction programmatically. |
| M-3235 | Gitlab | OAuth | yes | no | 2 | M+A | Automate GitLab interaction programmatically |
| M-3234 | Gitter | OAuth | yes | no | 1 | M+A | Chat for Developers |
| M-3233 | Glitterly | apiKey | yes | yes | 1 | M+A | Image generation API |
| M-1319 | Google Docs | OAuth | ? | unknown | 2 | M+A | API to read, write, and format Google Docs documents. |
| M-3232 | Google Docs | OAuth | yes | no | 2 | M+A | API to read, write, and format Google Docs documents |
| M-1316 | Google Firebase | apiKey | ? | yes | 2 | M+A | Google&#x27;s mobile application development platform that helps build, improve, and grow app. |
| M-3231 | Google Firebase | apiKey | yes | yes | 2 | M+A | Google&#x27;s mobile application development platform that helps build, improve, and grow app |
| M-1315 | Google Fonts | apiKey | ? | unknown | 2 | M+A | Metadata for all families served by Google Fonts. |
| M-3230 | Google Fonts | apiKey | yes | no | 2 | M+A | Metadata for all families served by Google Fonts |
| M-1314 | Google Keep | OAuth | ? | unknown | 2 | M+A | API to read, write, and format Google Keep notes. |
| M-3229 | Google Keep | OAuth | yes | no | 2 | M+A | API to read, write, and format Google Keep notes |
| M-1310 | Google Sheets | OAuth | ? | unknown | 2 | M+A | API to read, write, and format Google Sheets data. |
| M-3228 | Google Sheets | OAuth | yes | no | 2 | M+A | API to read, write, and format Google Sheets data |
| M-1309 | Google Slides | OAuth | ? | unknown | 2 | M+A | API to read, write, and format Google Slides presentations. |
| M-3227 | Google Slides | OAuth | yes | no | 2 | M+A | API to read, write, and format Google Slides presentations |
| M-1308 | Gorest | OAuth | ? | unknown | 2 | M+A | Online REST API for Testing and Prototyping. |
| M-3226 | Gorest | OAuth | yes | no | 2 | M+A | Online REST API for Testing and Prototyping |
| M-1290 | Hasura | apiKey | ? | yes | 2 | M+A | GraphQL and REST API Engine with built in Authorization. |
| M-3225 | Hasura | apiKey | yes | yes | 2 | M+A | GraphQL and REST API Engine with built in Authorization |
| M-1283 | Heroku | OAuth | ? | yes | 2 | M+A | REST API to programmatically create apps, provision add-ons and perform other task on Heroku. |
| M-3224 | Heroku | OAuth | yes | yes | 2 | M+A | REST API to programmatically create apps, provision add-ons and perform other task on Heroku |
| M-0461 | Hoppscotch | ? | ? | ? | 2 | M | A lightweight, fast, and customizable app for testing and designing APIs. A free, fast, and beautif… |
| M-1948 | Hoppscotch | none | yes | no | 2 | M | A lightweight, fast, and customizable app for testing and designing APIs. A free, fast, and beautif… |
| M-3223 | host-t.com | none | yes | no | 1 | M | Basic DNS query via HTTP GET request |
| M-1279 | Host.io | apiKey | ? | yes | 2 | M+A | Domains Data API for Developers. |
| M-3222 | Host.io | apiKey | yes | yes | 2 | M+A | Domains Data API for Developers |
| M-1275 | HTTP2.Pro | ? | ? | ? | 2 | M | Test endpoints for client and server HTTP/2 protocol support. |
| M-3221 | HTTP2.Pro | none | yes | no | 2 | M | Test endpoints for client and server HTTP/2 protocol support |
| M-1274 | Httpbin | ? | ? | ? | 2 | M | A Simple HTTP Request &amp; Response Service. |
| M-3220 | Httpbin | none | yes | yes | 2 | M | A Simple HTTP Request &amp; Response Service |
| M-3219 | Httpbin Cloudflare | none | yes | yes | 1 | M | A Simple HTTP Request &amp; Response Service with HTTP/3 Support by Cloudflare |
| M-0460 | HTTPie | ? | ? | ? | 2 | M | A free command-line HTTP client for the API era. |
| M-1947 | HTTPie | none | yes | no | 2 | M | a free command-line HTTP client for the API era |
| M-0426 | httpSMS | apiKey | ? | yes | 2 | M+A | Use your Android phone as an SMS gateway to send and receive SMS messages via a simple HTTP API. |
| M-1934 | httpSMS | apiKey | yes | yes | 2 | M+A | Use your Android phone as an SMS gateway to send and receive SMS messages via a simple HTTP API |
| M-1270 | Hunter | apiKey | ? | unknown | 2 | M+A | API for domain search, professional email finder, author finder and email verifier. |
| M-3218 | Hunter | apiKey | yes | no | 2 | M+A | API for domain search, professional email finder, author finder and email verifier |
| M-1265 | IBM Text to Speech | apiKey | ? | yes | 2 | M+A | Convert text to speech. |
| M-3217 | IBM Text to Speech | apiKey | yes | yes | 2 | M+A | Convert text to speech |
| M-3216 | Icanhazepoch | none | yes | yes | 1 | M | Get Epoch time |
| M-3215 | Icanhazip | none | yes | yes | 1 | M | IP Address API |
| M-1257 | IFTTT | ? | ? | ? | 2 | M | IFTTT Connect API. |
| M-3214 | IFTTT | none | yes | no | 2 | M | IFTTT Connect API |
| M-1253 | Image-Charts | ? | ? | ? | 2 | M | Generate charts, QR codes and graph images. |
| M-3213 | Image-Charts | none | yes | yes | 2 | M | Generate charts, QR codes and graph images |
| M-1247 | import.io | apiKey | ? | unknown | 2 | M+A | Retrieve structured data from a website or RSS feed. |
| M-3212 | import.io | apiKey | yes | no | 2 | M+A | Retrieve structured data from a website or RSS feed |
| M-0459 | Insomnia | OAuth | ? | unknown | 2 | M+A | A free API client that allows you to design, debug, test, and mock APIs locally, on Git, or cloud. |
| M-1946 | Insomnia | OAuth | yes | no | 2 | M+A | A free API client that allows you to design, debug, test, and mock APIs locally, on Git, or cloud. |
| M-0368 | IP Details API | apiKey | ? | unknown | 2 | M+A | Geographic location of an IP address or any domain name along with some other useful information. |
| M-1873 | IP Details API | apiKey | yes | no | 2 | M+A | Geographic location of an IP address or any domain name along with some other useful information |
| M-3211 | ip-fast.com | none | yes | yes | 1 | M | IP address, country and city |
| M-1228 | IP2WHOIS Information Lookup | apiKey | ? | unknown | 2 | M+A | WHOIS domain name lookup. |
| M-3210 | IP2WHOIS Information Lookup | apiKey | yes | no | 2 | M+A | WHOIS domain name lookup |
| M-1226 | ipfind.io | apiKey | ? | yes | 2 | M+A | Geographic location of an IP address or any domain name along with some other useful information. |
| M-3209 | ipfind.io | apiKey | yes | yes | 2 | M+A | Geographic location of an IP address or any domain name along with some other useful information |
| M-1223 | IPify | ? | ? | ? | 2 | M | A simple IP Address API. |
| M-3208 | IPify | none | yes | no | 2 | M | A simple IP Address API |
| M-1222 | IPinfo | ? | ? | ? | 2 | M | Another simple IP Address API. |
| M-3207 | IPinfo | none | yes | no | 2 | M | Another simple IP Address API |
| M-0335 | IPLocate | ? | ? | ? | 2 | M | IP geolocation and threat data API. |
| M-1872 | IPLocate | none | yes | yes | 2 | M | IP geolocation and threat data API |
| M-0388 | IPQuery | ? | ? | ? | 2 | M | A free IP Geolocation and proxy/tor/VPN detection API. |
| M-1871 | IPQuery | none | yes | yes | 2 | M | A free IP Geolocation and proxy/tor/VPN detection API |
| M-1203 | jsDelivr | ? | ? | ? | 2 | M | Package info and download stats on jsDelivr CDN. |
| M-3206 | jsDelivr | none | yes | yes | 2 | M | Package info and download stats on jsDelivr CDN |
| M-1202 | JSON 2 JSONP | ? | ? | ? | 2 | M | Convert JSON to JSONP (on-the-fly) for easy cross-domain data requests using client-side JavaScript. |
| M-3205 | JSON 2 JSONP | none | yes | no | 2 | M | Convert JSON to JSONP (on-the-fly) for easy cross-domain data requests using client-side JavaScript |
| M-1200 | JSONbin.io | apiKey | ? | yes | 2 | M+A | Free JSON storage service. Ideal for small scale Web apps, Websites and Mobile apps. |
| M-3204 | JSONbin.io | apiKey | yes | yes | 2 | M+A | Free JSON storage service. Ideal for small scale Web apps, Websites and Mobile apps |
| M-0536 | JSONsilo.com | apiKey | ? | yes | 2 | M+A | Hassle-free JSON hosting. Convert your JSON file to an API in minutes at no cost. |
| M-2083 | JSONsilo.com | apiKey | yes | yes | 2 | M+A | Hassle-free JSON hosting. Convert your JSON file to an API in minutes at no cost. |
| M-1183 | Kroki | ? | ? | ? | 2 | M | Creates diagrams from textual descriptions. |
| M-3203 | Kroki | none | yes | yes | 2 | M | Creates diagrams from textual descriptions |
| M-3202 | License-API | none | yes | no | 1 | M | Unofficial REST API for choosealicense.com |
| M-3201 | Logs.to | apiKey | yes | no | 1 | M+A | Generate logs |
| M-3200 | Lua Decompiler | none | yes | yes | 1 | M | Online Lua 5.1 Decompiler |
| M-1159 | MAC address vendor lookup | apiKey | ? | yes | 2 | M+A | Retrieve vendor details and other information regarding a given MAC address or an OUI. |
| M-3199 | MAC address vendor lookup | apiKey | yes | yes | 2 | M+A | Retrieve vendor details and other information regarding a given MAC address or an OUI |
| M-0336 | Markdown to HTML API | apiKey | ? | yes | 2 | M+A | This API lets you upload and transform a Markdown file to HTML. |
| M-1870 | Markdown to HTML API | apiKey | yes | yes | 2 | M+A | This API lets you upload and transform a Markdown file to HTML |
| M-0258 | Markdown to JSON API | apiKey | ? | yes | 2 | M+A | Upload Markdown and get JSON with one API call. |
| M-1836 | Markdown to JSON API | apiKey | yes | yes | 2 | M+A | Upload Markdown and get JSON with one API call |
| M-0234 | MetaScrape | apiKey | ? | yes | 2 | M+A | Extract metadata, Open Graph tags, and structured data from any URL. |
| M-1809 | MetaScrape | apiKey | yes | yes | 2 | M+A | Extract metadata, Open Graph tags, and structured data from any URL |
| M-3198 | Micro DB | apiKey | yes | no | 1 | M+A | Simple database service |
| M-3197 | MicroENV | none | yes | no | 1 | M | Fake Rest API for developers |
| M-3196 | Mocky | none | yes | yes | 1 | M | Mock user defined test JSON for REST API endpoints |
| M-1102 | MY IP | ? | ? | ? | 2 | M | Get IP address information. |
| M-3195 | MY IP | none | yes | no | 2 | M | Get IP address information |
| M-0417 | MySQL Visual EXPLAIN | ? | ? | ? | 2 | M | Transform MySQL EXPLAIN output to interactive graphs. |
| M-1921 | MySQL Visual EXPLAIN | none | yes | yes | 2 | M | Transform MySQL EXPLAIN output to interactive graphs |
| M-1091 | Nationalize.io | ? | ? | ? | 2 | M | Estimate the nationality of a first name. |
| M-3194 | Nationalize.io | none | yes | yes | 2 | M | Estimate the nationality of a first name |
| M-0147 | Netbait IP Scorer | ? | ? | ? | 1 | M | Netbait is a free IP reputation API designed to help users determine whether an IP address has been… |
| M-1086 | Netlify | OAuth | ? | unknown | 2 | M+A | Netlify is a hosting service for the programmable web. |
| M-3193 | Netlify | OAuth | yes | no | 2 | M+A | Netlify is a hosting service for the programmable web |
| M-1085 | NetworkCalc | ? | ? | ? | 2 | M | Network calculators, including subnets, DNS, binary, and security tools. |
| M-3192 | NetworkCalc | none | yes | yes | 2 | M | Network calculators, including subnets, DNS, binary, and security tools |
| M-0137 | NiuProxy | apiKey | ? | no | 1 | M+A | Residential proxies for web scraping, AI agents and automation, with flexible IP rotation, 190+ cou… |
| M-1066 | npm Registry | ? | ? | ? | 2 | M | Query information about your favorite Node.js libraries programmatically. |
| M-3191 | npm Registry | none | yes | no | 2 | M | Query information about your favorite Node.js libraries programmatically |
| M-0023 | OllaDNS | apiKey | ? | yes | 1 | M+A | API-first DNS security platform for developers to manage DNS filtering, policies, devices, threats,… |
| M-0240 | Olostep | apiKey | ? | yes | 2 | M+A | AI-native web search, scraping, and crawling API that delivers clean, structured, real-time web dat… |
| M-1808 | Olostep | apiKey | yes | yes | 2 | M+A | AI-native web search, scraping, and crawling API that delivers clean, structured, real-time web dat… |
| M-0444 | OneSignal | apiKey | ? | unknown | 2 | M+A | Self-serve customer engagement solution for Push Notifications, Email, SMS &amp; In-App. |
| M-3190 | OneSignal | apiKey | yes | no | 2 | M+A | Self-serve customer engagement solution for Push Notifications, Email, SMS &amp; In-App |
| M-1005 | Open Page Rank | apiKey | ? | unknown | 2 | M+A | API for calculating and comparing metrics of different websites using Page Rank algorithm. |
| M-3189 | Open Page Rank | apiKey | yes | no | 2 | M+A | API for calculating and comparing metrics of different websites using Page Rank algorithm |
| M-0999 | OpenAPIHub | X-Mashape-Key | ? | unknown | 2 | M+A | The All-in-one API Platform. |
| M-3188 | OpenAPIHub | X-Mashape-Key | yes | no | 2 | M+A | The All-in-one API Platform |
| M-3187 | OpenGraphr | apiKey | yes | no | 1 | M+A | Really simple API to retrieve Open Graph data from an URL |
| M-0145 | OpenWeb Ninja | apiKey | ? | yes | 1 | M+A | The web data &amp; SERP API stack for AI engineers, app developers, and GTM teams. 40+ fast and rel… |
| M-3186 | oyyi | none | yes | yes | 1 | M | API for Fake Data, image/video conversion, optimization, pdf optimization and thumbnail generation |
| M-0213 | PageBolt | apiKey | ? | yes | 2 | M+A | Screenshot, PDF, video recording, OG image, and page inspection via REST API. |
| M-1807 | PageBolt | apiKey | yes | yes | 2 | M+A | Screenshot, PDF, video recording, OG image, and page inspection via REST API |
| M-3185 | PageCDN | apiKey | yes | yes | 1 | M+A | Public API for javascript, css and font libraries on PageCDN |
| M-0241 | PayUs-as-a-Service (PUaaS) | ? | ? | ? | 2 | M | A self-hostable API that returns randomized messages for past-due invoices. |
| M-1806 | PayUs-as-a-Service (PUaaS) | none | yes | no | 2 | M | A self-hostable API that returns randomized messages for past-due invoices |
| M-0322 | Piloterr | apiKey | ? | yes | 2 | M+A | Piloterr web scraping API handles headless browsers, rotates proxies for you, and offers json-parse… |
| M-1869 | Piloterr | apiKey | yes | yes | 2 | M+A | Piloterr web scraping API handles headless browsers, rotates proxies for you, and offers json-parse… |
| M-0458 | PipeDream | OAuth | ? | unknown | 2 | M+A | Pipedream is the fastest way to build powerful applications that connect all the services in your s… |
| M-1945 | PipeDream | OAuth | yes | no | 2 | M+A | Pipedream is the fastest way to build powerful applications that connect all the services in your s… |
| M-0187 | Posthook | apiKey | ? | no | 1 | M+A | Schedule webhooks for future delivery with retries and delivery tracking. |
| M-0948 | Postman | apiKey | ? | unknown | 2 | M+A | Tool for testing APIs. |
| M-3184 | Postman | apiKey | yes | no | 2 | M+A | Tool for testing APIs |
| M-0361 | Proxed AI | apiKey | ? | yes | 2 | M+A | Secure AI APIs in iOS - No SDK, Just Change Your API URL. |
| M-1868 | Proxed AI | apiKey | yes | yes | 2 | M+A | Secure AI APIs in iOS - No SDK, Just Change Your API URL |
| M-0400 | Proxmox VE API | apiKey | ? | unknown | 2 | M+A | API of self-hosted Proxmox VE. Address: https://your.server:8006/api2/json/ (configuring in install… |
| M-1920 | Proxmox VE API | apiKey | yes | no | 2 | M+A | API of self-hosted Proxmox VE. Address: https://your.server:8006/api2/json/ (configuring in install… |
| M-0942 | ProxyCrawl | apiKey | ? | unknown | 2 | M+A | Scraping and crawling anticaptcha service. |
| M-3183 | ProxyCrawl | apiKey | yes | no | 2 | M+A | Scraping and crawling anticaptcha service |
| M-0941 | ProxyKingdom | apiKey | ? | yes | 2 | M+A | Rotating Proxy API that produces a working proxy on every request. |
| M-3182 | ProxyKingdom | apiKey | yes | yes | 2 | M+A | Rotating Proxy API that produces a working proxy on every request |
| M-0935 | Pusher Beams | apiKey | ? | unknown | 2 | M+A | Push notifications for Android &amp; iOS. |
| M-3181 | Pusher Beams | apiKey | yes | no | 2 | M+A | Push notifications for Android &amp; iOS |
| M-0569 | Pusher Channels | apiKey | ? | unknown | 2 | M+A | Realtime features. |
| M-2082 | Pusher Channels | apiKey | yes | no | 2 | M+A | Realtime features |
| M-0932 | QR code | ? | ? | ? | 3 | M | Create an easy to read QR code and URL shortener. |
| M-0933 | QR code | ? | ? | ? | 3 | M | Generate and decode / read QR code graphics. |
| M-3180 | QR code | none | yes | no | 3 | M | Generate and decode / read QR code graphics |
| M-0532 | QR code Generator | apiKey | ? | unknown | 2 | M+A | Static and Dynamic QR code generator with custom and unique QR code design. |
| M-2081 | QR code Generator | apiKey | yes | no | 2 | M+A | Static and Dynamic QR code generator with custom and unique QR code design |
| M-0931 | Qrcode Monkey | ? | ? | ? | 2 | M | Integrate custom and unique looking QR codes into your system or workflow. |
| M-3179 | Qrcode Monkey | none | yes | no | 2 | M | Integrate custom and unique looking QR codes into your system or workflow |
| M-0930 | QuickChart | ? | ? | ? | 2 | M | Generate chart and graph images. |
| M-3178 | QuickChart | none | yes | yes | 2 | M | Generate chart and graph images |
| M-3177 | Random Stuff | apiKey | yes | yes | 1 | M+A | Can be used to get AI Response, jokes, memes, and much more at lightning-fast speed |
| M-3176 | Rejax | apiKey | yes | no | 1 | M+A | Reverse AJAX service to notify clients |
| M-0367 | Render API | apiKey | ? | unknown | 2 | M+A | Lets you programmatically manage your Render services (web apps, APIs, and static sites) including … |
| M-1867 | Render API | apiKey | yes | no | 2 | M+A | Lets you programmatically manage your Render services (web apps, APIs, and static sites) including … |
| M-0900 | ReqRes | ? | ? | ? | 2 | M | A hosted REST-API ready to respond to your AJAX requests. |
| M-3175 | ReqRes | none | yes | no | 2 | M | A hosted REST-API ready to respond to your AJAX requests |
| M-3174 | RSS feed to JSON | none | yes | yes | 1 | M | Returns RSS feed in JSON format using feed URL |
| M-0613 | RSS to JSON | ? | ? | ? | 2 | M | Returns RSS feed in JSON format using feed URL. |
| M-2080 | RSS to JSON | none | yes | yes | 2 | M | Returns RSS feed in JSON format using feed URL |
| M-3173 | SavePage.io | apiKey | yes | yes | 1 | M+A | A free, RESTful API used to screenshot any desktop, or mobile website |
| M-0882 | ScrapeNinja | apiKey | ? | unknown | 2 | M+A | Scraping API with Chrome fingerprint and residential proxies. |
| M-3172 | ScrapeNinja | apiKey | yes | no | 2 | M+A | Scraping API with Chrome fingerprint and residential proxies |
| M-0881 | ScraperApi | apiKey | ? | unknown | 2 | M+A | Easily build scalable web scrapers. |
| M-3171 | ScraperApi | apiKey | yes | no | 2 | M+A | Easily build scalable web scrapers |
| M-0880 | scraperBox | apiKey | ? | yes | 2 | M+A | Undetectable web scraping API. |
| M-3170 | scraperBox | apiKey | yes | yes | 2 | M+A | Undetectable web scraping API |
| M-3169 | scrapestack | apiKey | yes | no | 1 | M+A | Real-time, Scalable Proxy &amp; Web Scraping REST API |
| M-0465 | Scrapfly | apiKey | ? | no | 2 | M+A | Scrapfly is an enterprise-grade solution providing Web Scraping API that aims to simplify the scrap… |
| M-1957 | Scrapfly | apiKey | yes | no | 2 | M+A | Scrapfly is an enterprise-grade solution providing Web Scraping API that aims to simplify the scrap… |
| M-0879 | ScrapingAnt | apiKey | ? | unknown | 2 | M+A | Headless Chrome scraping with a simple API. |
| M-3168 | ScrapingAnt | apiKey | yes | no | 2 | M+A | Headless Chrome scraping with a simple API |
| M-0878 | ScrapingDog | apiKey | ? | unknown | 2 | M+A | Proxy API for Web scraping. |
| M-3167 | ScrapingDog | apiKey | yes | no | 2 | M+A | Proxy API for Web scraping |
| M-0251 | Screenshot Scout | apiKey | ? | unknown | 2 | M+A | Screenshot API for developers that captures any URL in one HTTP request with predictable output. |
| M-1712 | Screenshot Scout | API Key | yes | no | 2 | M+A | Managed screenshot automation service built for developers |
| M-0058 | ScreenshotAPI | apiKey | ? | yes | 1 | M+A | Website screenshots, PDFs, HTML rendering, caching, and webhooks. |
| M-0877 | ScreenshotAPI.net | apiKey | ? | yes | 2 | M+A | Create pixel-perfect website screenshots. |
| M-3166 | ScreenshotAPI.net | apiKey | yes | yes | 2 | M+A | Create pixel-perfect website screenshots |
| M-0527 | Screenshotbase | apiKey | ? | yes | 2 | M+A | Screenshot API, 1000 free requests per month. |
| M-2079 | Screenshotbase | apiKey | yes | yes | 2 | M+A | Screenshot API, 1000 free requests per month |
| M-0568 | ScreenshotOne.com | apiKey | ? | yes | 2 | M+A | Convert URLs, HTML, or Markdown into PNG, JPEG, WebP, or PDF with a simple screenshot API. |
| M-2078 | ScreenshotOne.com | apiKey | yes | yes | 2 | M+A | Convert URLs, HTML, or Markdown into PNG, JPEG, WebP, or PDF with a simple screenshot API |
| M-0373 | Scrnify | apiKey | ? | yes | 2 | M+A | Screenshot and video capture API to transform any URL into high-quality images and recordings. |
| M-1865 | Scrnify | apiKey | yes | yes | 2 | M+A | Screenshot and video capture API to transform any URL into high-quality images and recordings |
| M-0557 | SearchApi | apiKey | ? | no | 2 | M+A | Real-Time Google SERP API. |
| M-1716 | SearchApi | API Key, Bearer Token | yes | no | 2 | M+A | Real-time SERP API for easy SERP scraping |
| M-0042 | SearXNG | ? | ? | ? | 1 | M | Open-source meta-search engine aggregating results from multiple sources. |
| M-0325 | Sent.dm | apiKey | ? | yes | 2 | M+A | Sent is a unified API for messaging across SMS and apps like WhatsApp. |
| M-1863 | Sent.dm | apiKey | yes | yes | 2 | M+A | Sent is a unified API for messaging across SMS and apps like WhatsApp |
| M-0223 | SEO Score | apiKey | ? | yes | 2 | M+A | Comprehensive SEO audit with 28 checks, scoring, and prioritized recommendations. |
| M-1805 | SEO Score | apiKey | yes | yes | 2 | M+A | Comprehensive SEO audit with 28 checks, scoring, and prioritized recommendations |
| M-0419 | SEO Tags Generator API | apiKey | ? | yes | 2 | M+A | The Generate SEO Tags API generates all the most important META tags based on any content. |
| M-1933 | SEO Tags Generator API | apiKey | yes | yes | 2 | M+A | The Generate SEO Tags API generates all the most important META tags based on any content |
| M-0871 | Serialif Color | ? | ? | ? | 2 | M | Color conversion, complementary, grayscale and contrasted text. |
| M-3165 | Serialif Color | none | yes | no | 2 | M | Color conversion, complementary, grayscale and contrasted text |
| M-0473 | SERP Rank Checker | apiKey | ? | yes | 2 | M+A | Check realtime Google SERP Rank of any keywords. |
| M-2076 | SERP Rank Checker | apiKey | yes | yes | 2 | M+A | Check realtime Google SERP Rank of any keywords |
| M-2077 | SerpApi | apiKey | yes | no | 1 | M+A | Scrape Google and other search engines |
| M-0480 | SerpApi - Search API | apiKey | ? | no | 2 | M+A | SerpApi&#x27;s Search API makes it easy and fast to scrape Google and other search engines. |
| M-1864 | SerpApi - Search API | apiKey | yes | no | 2 | M+A | SerpApi&#x27;s Search API makes it easy and fast to scrape Google and other search engines |
| M-3164 | serpstack | apiKey | yes | yes | 1 | M+A | Real-Time &amp; Accurate Google Search Results API |
| M-0601 | Shadify | ? | ? | ? | 2 | M | Service for generating data and executing logic to create various games and puzzles. |
| M-2075 | Shadify | none | yes | yes | 2 | M | Service for generating data and executing logic to create various games and puzzles |
| M-0415 | Sheet2API | apiKey | ? | unknown | 2 | M+A | Easy Google Sheets and Excel Online API. |
| M-1919 | Sheet2API | apiKey | yes | no | 2 | M+A | Easy Google Sheets and Excel Online API |
| M-0869 | Sheetsu | apiKey | ? | unknown | 2 | M+A | Easy google sheets integration. |
| M-3163 | Sheetsu | apiKey | yes | no | 2 | M+A | Easy google sheets integration |
| M-3162 | SHOUTCLOUD | none | no | no | 1 | M | ALL-CAPS AS A SERVICE |
| M-0191 | SnapAPI | apiKey | ? | yes | 1 | M+A | Developer utility API with 13+ tools: QR codes, screenshots, image processing, hashing, and more. |
| M-0026 | SocialScrape | apiKey | ? | unknown | 1 | M+A | Scrape profiles, posts, comments and transcripts from 29 platforms through one API. 100 free credit… |
| M-0853 | Sonar | ? | ? | ? | 2 | M | Project Sonar DNS Enumeration API. |
| M-3161 | Sonar | none | yes | yes | 2 | M | Project Sonar DNS Enumeration API |
| M-0852 | SonarQube | OAuth | ? | unknown | 2 | M+A | SonarQube REST APIs to detect bugs, code smells &amp; security vulnerabilities. |
| M-3160 | SonarQube | OAuth | yes | no | 2 | M+A | SonarQube REST APIs to detect bugs, code smells &amp; security vulnerabilities |
| M-0264 | SQLable | ? | ? | ? | 2 | M | CSV to JSONL conversion API. |
| M-1862 | SQLable | none | yes | yes | 2 | M | CSV to JSONL conversion API |
| M-0837 | StackExchange | OAuth | ? | unknown | 2 | M+A | Q&amp;A forum for developers. |
| M-3159 | StackExchange | OAuth | yes | no | 2 | M+A | Q&amp;A forum for developers |
| M-0835 | Statically | ? | ? | ? | 2 | M | A free CDN for developers. |
| M-3158 | Statically | none | yes | yes | 2 | M | A free CDN for developers |
| M-0379 | Supadata | apiKey | ? | yes | 2 | M+A | Scrape YouTube, web, and files into text. Get AI-ready, clean data for your next project. |
| M-1861 | Supadata | apiKey | yes | yes | 2 | M+A | Scrape YouTube, web, and files into text. Get AI-ready, clean data for your next project. |
| M-0822 | Supportivekoala | apiKey | ? | yes | 2 | M+A | Autogenerate images with template. |
| M-3157 | Supportivekoala | apiKey | yes | yes | 2 | M+A | Autogenerate images with template |
| M-0517 | Svix | apiKey | ? | unknown | 2 | M+A | Webhooks as a Service. |
| M-2074 | Svix | apiKey | yes | no | 2 | M+A | Webhooks as a Service |
| M-0215 | TalorData | apiKey | ? | no | 3 | M+A | Get structured results from Google, Bing, Yandex, and DuckDuckGo through one API, with fast, reliab… |
| M-1710 | Talordata | API Key | yes | no | 3 | M+A | Talordata provides real-time structured SERP data from Google and major search engines, including B… |
| M-1804 | TalorData | apiKey | yes | no | 3 | M+A | Get structured results from Google, Bing, Yandex, and DuckDuckGo through one API, with fast, reliab… |
| M-0091 | Thordata | apiKey | ? | no | 1 | M+A | Scrap any webpage or search engine with built-in residential proxies across 190+ countries. Web Scr… |
| M-1704 | Thordata SERP API | Bearer Token | yes | no | 1 | M+A | Thordata SERP API provides real-time, geo-targeted search results from Google, Bing, Yandex and oth… |
| M-0565 | Tolgee | apiKey | ? | no | 2 | M+A | Open-source localization (i18n) platform enabling you to translate you app fast. |
| M-2073 | Tolgee | apiKey | yes | no | 2 | M+A | Open-source localization (i18n) platform enabling you to translate you app fast |
| M-0728 | Tyk | apiKey | ? | yes | 2 | M+A | Api and service management platform. |
| M-3156 | Tyk | apiKey | yes | yes | 2 | M+A | Api and service management platform |
| M-0357 | UserAgent | apiKey | ? | yes | 2 | M+A | User agent parsing API is designed to help you better understand and interact with your users. By i… |
| M-1860 | UserAgent | apiKey | yes | yes | 2 | M+A | User agent parsing API is designed to help you better understand and interact with your users. By i… |
| M-0032 | Utilorax | apiKey | ? | yes | 1 | M+A | 203 JSON endpoints: hashing, encoding, unit conversion, text, dates and file conversion. |
| M-0678 | Wandbox | ? | ? | ? | 2 | M | Code compiler supporting 35+ languages mentioned at wandbox.org. |
| M-3155 | Wandbox | none | yes | no | 2 | M | Code compiler supporting 35+ languages mentioned at wandbox.org |
| M-0323 | Web Scraping API | apiKey | ? | yes | 2 | M+A | Extract structured data from any public URL. |
| M-1859 | Web Scraping API | apiKey | yes | yes | 2 | M+A | Extract structured data from any public URL |
| M-0666 | WebScraping.AI | apiKey | ? | yes | 2 | M+A | Web Scraping API with built-in proxies and JS rendering. |
| M-3154 | WebScraping.AI | apiKey | yes | yes | 2 | M+A | Web Scraping API with built-in proxies and JS rendering |
| M-2072 | YADG | apiKey | yes | no | 1 | M+A | An API that scrapes music release data and renders it using different templates |
| M-0366 | YAMLine | ? | ? | ? | 2 | M | Convert YAML to JSON (on-the-fly). |
| M-1858 | YAMLine | none | yes | yes | 2 | M | Convert YAML to JSON (on-the-fly) |
| M-0638 | ZenRows | apiKey | ? | unknown | 2 | M+A | Web Scraping API that bypasses anti-bot solutions while offering JS rendering, and rotating proxies. |
| M-3153 | ZenRows | apiKey | yes | no | 2 | M+A | Web Scraping API that bypasses anti-bot solutions while offering JS rendering, and rotating proxies |
| M-0421 | Zuplo | apiKey | ? | unknown | 2 | M+A | API platform for Development, Deployment, and Docs - add auth, rate-limiting, and monetization fast. |
| M-1932 | Zuplo | apiKey | yes | no | 2 | M+A | API platform for Development, Deployment, and Docs - add auth, rate-limiting, and monetization fast |

### 3.x Dictionaries — 23 entri (no-auth 5, HTTPS-yes 12, auth-? 4)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-3152 | Chinese Character Web | none | no | no | 1 | M | Chinese character definitions and pronunciations |
| M-1566 | Chinese Text Project | ? | ? | ? | 2 | M | Online open-access digital library for pre-modern Chinese texts. |
| M-3151 | Chinese Text Project | none | yes | no | 2 | M | Online open-access digital library for pre-modern Chinese texts |
| M-1513 | Collins | apiKey | ? | unknown | 2 | M+A | Bilingual Dictionary and Thesaurus Data. |
| M-3150 | Collins | apiKey | yes | no | 2 | M+A | Bilingual Dictionary and Thesaurus Data |
| M-1370 | Free Dictionary | ? | ? | ? | 2 | M | Definitions, phonetics, pronounciations, parts of speech, examples, synonyms. |
| M-3149 | Free Dictionary | none | yes | no | 2 | M | Definitions, phonetics, pronounciations, parts of speech, examples, synonyms |
| M-3148 | Indonesia Dictionary | none | yes | no | 1 | M | Indonesia dictionary many words |
| M-3147 | Lingua Robot | apiKey | yes | yes | 1 | M+A | Word definitions, pronunciations, synonyms, antonyms and others |
| M-1128 | Merriam-Webster | apiKey | ? | unknown | 2 | M+A | Dictionary and Thesaurus Data. |
| M-3146 | Merriam-Webster | apiKey | yes | no | 2 | M+A | Dictionary and Thesaurus Data |
| M-3145 | OwlBot | apiKey | yes | yes | 1 | M+A | Definitions with example sentence and photo if available |
| M-0985 | Oxford | apiKey | ? | no | 2 | M+A | Dictionary Data. |
| M-3144 | Oxford | apiKey | yes | no | 2 | M+A | Dictionary Data |
| M-0817 | Synonyms | apiKey | ? | unknown | 2 | M+A | Synonyms, thesaurus and antonyms information for any given word. |
| M-3143 | Synonyms | apiKey | yes | no | 2 | M+A | Synonyms, thesaurus and antonyms information for any given word |
| M-0655 | Wiktionary | ? | ? | ? | 2 | M | Collaborative dictionary data. |
| M-3142 | Wiktionary | none | yes | yes | 2 | M | Collaborative dictionary data |
| M-0650 | Wordnik | apiKey | ? | unknown | 2 | M+A | Dictionary Data. |
| M-3141 | Wordnik | apiKey | yes | no | 2 | M+A | Dictionary Data |
| M-0649 | Words | ? | ? | ? | 1 | M | Definitions and synonyms for more than 150,000 words. |
| M-3140 | WordsAPI | apiKey | yes | no | 1 | M+A | An API for the English Language. Find definitions, related words, and more |
| A-1036 | WordsAPI - Public APIs | apiKey | ? | unknown | 1 | A | An API for the English Language. Find definitions, related words, and more - A Collaborative List O… |

### 3.x Documents & Productivity — 107 entri (no-auth 6, HTTPS-yes 54, auth-? 6)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0277 | AI Meeting Minutes Suite | apiKey | ? | yes | 2 | M+A | Generate summaries, templates, and redact sensitive data from meeting notes. |
| M-1857 | AI Meeting Minutes Suite | apiKey | yes | yes | 2 | M+A | Generate summaries, templates, and redact sensitive data from meeting notes |
| M-1677 | Airtable | apiKey | ? | unknown | 2 | M+A | Integrate with Airtable. |
| M-3139 | Airtable | apiKey | yes | no | 2 | M+A | Integrate with Airtable |
| M-1663 | Api2Convert | apiKey | ? | unknown | 2 | M+A | Online File Conversion API. |
| M-3138 | Api2Convert | apiKey | yes | no | 2 | M+A | Online File Conversion API |
| M-3137 | apilayer pdflayer | apiKey | yes | no | 1 | M+A | HTML/URL to PDF |
| M-1650 | Asana | apiKey | ? | yes | 2 | M+A | Programmatic access to all data in your asana system. |
| M-3136 | Asana | apiKey | yes | yes | 2 | M+A | Programmatic access to all data in your asana system |
| M-1546 | ClickUp | OAuth | ? | unknown | 2 | M+A | ClickUp is a robust, cloud-based project management tool for boosting productivity. |
| M-3135 | ClickUp | OAuth | yes | no | 2 | M+A | ClickUp is a robust, cloud-based project management tool for boosting productivity |
| M-0098 | Clipform | apiKey | ? | no | 1 | M+A | Create and manage interactive video-style forms, quizzes, and surveys. |
| M-1544 | Clockify | apiKey | ? | unknown | 2 | M+A | Clockify&#x27;s REST-based API can be used to push/pull data to/from it &amp; integrate it with oth… |
| M-3134 | Clockify | apiKey | yes | no | 2 | M+A | Clockify&#x27;s REST-based API can be used to push/pull data to/from it &amp; integrate it with oth… |
| M-1542 | CloudConvert | apiKey | ? | unknown | 2 | M+A | Online file converter for audio, video, document, ebook, archive, image, spreadsheet, presentation. |
| M-3133 | CloudConvert | apiKey | yes | no | 2 | M+A | Online file converter for audio, video, document, ebook, archive, image, spreadsheet, presentation |
| M-1539 | Cloudmersive Document and Data Conversion | apiKey | ? | yes | 2 | M+A | HTML/URL to PDF/PNG, Office documents to PDF, image conversion. |
| M-3132 | Cloudmersive Document and Data Conversion | apiKey | yes | yes | 2 | M+A | HTML/URL to PDF/PNG, Office documents to PDF, image conversion |
| M-1533 | Code::Stats | apiKey | ? | no | 2 | M+A | Automatic time tracking for programmers. |
| M-3131 | Code::Stats | apiKey | yes | no | 2 | M+A | Automatic time tracking for programmers |
| M-0320 | Convert HTML to PDF API | apiKey | ? | yes | 2 | M+A | This API converts any HTML (file, url, base64) to a PDF. |
| M-1855 | Convert HTML to PDF API | apiKey | yes | yes | 2 | M+A | This API converts any HTML (file, url, base64) to a PDF |
| M-0477 | Convert RSS to JSON | apiKey | ? | yes | 2 | M+A | Transform raw RSS data into structured JSON. |
| M-2070 | Convert RSS to JSON | apiKey | yes | yes | 2 | M+A | Transform raw RSS data into structured JSON |
| M-0303 | Convert Speech to Text API | apiKey | ? | yes | 2 | M+A | This API converts any speech to text multiple languages and dialects. |
| M-1854 | Convert Speech to Text API | apiKey | yes | yes | 2 | M+A | This API converts any speech to text multiple languages and dialects |
| M-0476 | Convert Word to PDF | apiKey | ? | yes | 2 | M+A | Convert a Word document (doc, docx, or ODF formats) to a PDF document. |
| M-2071 | Convert Word to PDF | apiKey | yes | yes | 2 | M+A | Convert a Word document (doc, docx, or ODF formats) to a PDF document |
| M-0311 | ConvertHub API | apiKey | ? | no | 2 | M+A | File Conversion API for Developers - Powerful REST API for file conversion. Convert documents, imag… |
| M-1856 | ConvertHub API | apiKey | yes | no | 2 | M+A | File Conversion API for Developers - Powerful REST API for file conversion. Convert documents, imag… |
| M-1484 | CraftMyPDF | apiKey | ? | no | 2 | M+A | Generate PDF documents from templates with a drop-and-drop editor and a simple API. |
| M-3130 | CraftMyPDF | apiKey | yes | no | 2 | M+A | Generate PDF documents from templates with a drop-and-drop editor and a simple API |
| M-0288 | CustomJS | apiKey | ? | unknown | 2 | M+A | HTML to PDF or PDF to PNG/Text &amp; PDF merging/extraction/merging APIs. |
| M-1853 | CustomJS | apiKey | yes | no | 2 | M+A | HTML to PDF or PDF to PNG/Text &amp; PDF merging/extraction/merging APIs |
| M-0430 | CV / Resume Parsing API | apiKey | ? | yes | 2 | M+A | The Resume Parser API parses a resume (CV) file from multiple formats (PDF/DOC/DOCX/TXT/RTF) and re… |
| M-1944 | CV / Resume Parsing API | apiKey | yes | yes | 2 | M+A | The Resume Parser API parses a resume (CV) file from multiple formats (PDF/DOC/DOCX/TXT/RTF) and re… |
| M-0228 | DocForge | ? | ? | ? | 2 | M | Convert between Markdown, HTML, CSV, JSON, and YAML formats. |
| M-1803 | DocForge | none | yes | yes | 2 | M | Convert between Markdown, HTML, CSV, JSON, and YAML formats |
| M-0054 | DocSpring | apiKey | ? | yes | 1 | M+A | Fill PDF forms, generate PDFs and Word documents, and collect e-signatures with one API. Free plan,… |
| M-0502 | FastApi Simple Calculator | ? | ? | ? | 2 | M | Math, Stadistics, Conversions, Currency and more. |
| M-2069 | FastApi Simple Calculator | none | yes | no | 2 | M | Math, Stadistics, Conversions, Currency and more |
| M-0284 | File Conversions API | apiKey | ? | yes | 2 | M+A | APIs to handle all your file transformations. Word to PDF, Markdown to HTML, CSV to JSON, audio and… |
| M-1852 | File Conversions API | apiKey | yes | yes | 2 | M+A | APIs to handle all your file transformations. Word to PDF, Markdown to HTML, CSV to JSON, audio and… |
| M-1381 | Flowdash | apiKey | ? | unknown | 2 | M+A | Automate business workflows. |
| M-3129 | Flowdash | apiKey | yes | no | 2 | M+A | Automate business workflows |
| M-0293 | fynk | apiKey | ? | yes | 2 | M+A | Generate, update, and manage contracts from your own systems with a secure and scalable REST API. |
| M-1851 | fynk | apiKey | yes | yes | 2 | M+A | Generate, update, and manage contracts from your own systems with a secure and scalable REST API |
| M-1278 | Html2PDF | apiKey | ? | unknown | 2 | M+A | HTML/URL to PDF. |
| M-3128 | Html2PDF | apiKey | yes | no | 2 | M+A | HTML/URL to PDF |
| M-1254 | iLovePDF | apiKey | ? | yes | 2 | M+A | Convert, merge, split, extract text and add page numbers for PDFs. Free for 250 documents/month. |
| M-3127 | iLovePDF | apiKey | yes | yes | 2 | M+A | Convert, merge, split, extract text and add page numbers for PDFs. Free for 250 documents/month |
| M-0245 | Invoice Parsing API | apiKey | ? | yes | 2 | M+A | Extract structured invoice data using AI with this API. Multiple formats supported. |
| M-1802 | Invoice Parsing API | apiKey | yes | yes | 2 | M+A | Extract structured invoice data using AI with this API. Multiple formats supported |
| M-1208 | JIRA | OAuth | ? | unknown | 2 | M+A | JIRA is a proprietary issue tracking product that allows bug tracking and agile project management. |
| M-3126 | JIRA | OAuth | yes | no | 2 | M+A | JIRA is a proprietary issue tracking product that allows bug tracking and agile project management |
| M-1138 | Mattermost | OAuth | ? | unknown | 2 | M+A | An open source platform for developer collaboration. |
| M-3125 | Mattermost | OAuth | yes | no | 2 | M+A | An open source platform for developer collaboration |
| M-0249 | MConverter | apiKey | ? | unknown | 2 | M+A | File converter and PDF compressor. Extract images from video, convert documents, Markdown and more. |
| M-1819 | MConverter | apiKey | yes | no | 2 | M+A | File converter and PDF compressor. Extract images from video, convert documents, Markdown and more |
| M-3124 | Mercury | apiKey | yes | no | 1 | M+A | Web parser |
| M-0446 | Monday | apiKey | ? | unknown | 2 | M+A | Programmatically access and update data inside a monday.com account. |
| M-3123 | Monday | apiKey | yes | no | 2 | M+A | Programmatically access and update data inside a monday.com account |
| M-1070 | Notion | OAuth | ? | unknown | 2 | M+A | Integrate with Notion. |
| M-3122 | Notion | OAuth | yes | no | 2 | M+A | Integrate with Notion |
| M-0033 | Nutrient Data Extraction API | apiKey | ? | unknown | 1 | M+A | Extract AI-ready JSON or Markdown from PDFs, scans, images, and Office files with OCR, schemas, sou… |
| M-1850 | OCR AI | apiKey | yes | no | 1 | M+A | Document validation API using OCR and AI. Automatically extracts data from documents and compares i… |
| M-0984 | PandaDoc | apiKey | ? | no | 2 | M+A | DocGen and eSignatures API. |
| M-3121 | PandaDoc | apiKey | yes | no | 2 | M+A | DocGen and eSignatures API |
| M-0184 | PaperClean | apiKey | ? | yes | 1 | M+A | Clean document photos for printing, remove shadows and fix lighting. |
| M-0420 | Paraphrase Text API | apiKey | ? | yes | 2 | M+A | The Paraphrase Text Generator API generates a paraphrased version of the provided text. |
| M-1931 | Paraphrase Text API | apiKey | yes | yes | 2 | M+A | The Paraphrase Text Generator API generates a paraphrased version of the provided text |
| M-0352 | Pdfblocks | apiKey | ? | yes | 2 | M+A | Generate PDF documents using API. |
| M-1849 | Pdfblocks | apiKey | yes | yes | 2 | M+A | Generate PDF documents using API |
| M-0219 | PDFBolt | apiKey | ? | yes | 2 | M+A | High-quality HTML to PDF conversion with templates and AI generation. |
| M-1801 | PDFBolt | apiKey | yes | yes | 2 | M+A | High-quality HTML to PDF conversion with templates and AI generation |
| M-0550 | PDFEndpoint | apiKey | ? | no | 2 | M+A | HTML and URL to PDF API. |
| M-2068 | PDFEndpoint | apiKey | yes | no | 2 | M+A | HTML and URL to PDF API |
| M-0315 | PDFGate | apiKey | ? | yes | 2 | M+A | HTML to PDF API with support for custom headers, footers, fillable form fields, and encryption. |
| M-1714 | PDFGate | API Key | yes | no | 2 | M+A | Automate Document and PDF Workflows at Scale |
| M-0959 | Pocket | OAuth | ? | unknown | 2 | M+A | Bookmarking service. |
| M-3120 | Pocket | OAuth | yes | no | 2 | M+A | Bookmarking service |
| M-0958 | Podio | OAuth | ? | unknown | 2 | M+A | File sharing and productivity. |
| M-3119 | Podio | OAuth | yes | no | 2 | M+A | File sharing and productivity |
| M-0945 | PrexView | apiKey | ? | unknown | 2 | M+A | Data from XML or JSON to PDF, HTML or Image. |
| M-3118 | PrexView | apiKey | yes | no | 2 | M+A | Data from XML or JSON to PDF, HTML or Image |
| M-0481 | RenderPDF.io | apiKey | ? | yes | 2 | M+A | HTML to PDF crazy fast, 500 pdfs/month + CDN-ready. |
| M-2067 | RenderPDF.io | apiKey | yes | yes | 2 | M+A | HTML to PDF crazy fast, 500 pdfs/month + CDN-ready |
| M-0227 | ReportForge | ? | ? | ? | 2 | M | Generate styled HTML reports from CSV or JSON data with built-in templates. |
| M-1800 | ReportForge | none | yes | yes | 2 | M | Generate styled HTML reports from CSV or JSON data with built-in templates |
| M-0896 | Restpack | apiKey | ? | unknown | 2 | M+A | Provides screenshot, HTML to PDF and content extraction APIs. |
| M-3117 | Restpack | apiKey | yes | no | 2 | M+A | Provides screenshot, HTML to PDF and content extraction APIs |
| M-3115 | Smart Image Enhancement API | apiKey | yes | no | 1 | M+A | Performs image upscaling by adding detail to images through multiple super-resolution algorithms |
| M-0781 | Todoist | OAuth | ? | unknown | 2 | M+A | Todo Lists. |
| M-3116 | Todoist | OAuth | yes | no | 2 | M+A | Todo Lists |
| M-0478 | URL to Markdown | ? | ? | ? | 2 | M | Convert web page to MarkDown. |
| M-2066 | URL to Markdown | none | yes | yes | 2 | M | Convert web page to MarkDown |
| M-0691 | Vector Express v2.0 | ? | ? | ? | 2 | M | Free vector file converting API. |
| M-3114 | Vector Express v2.0 | none | yes | no | 2 | M | Free vector file converting API |
| M-0571 | Vertopal | apiKey | ? | no | 2 | M+A | Convert your files to a variety of formats using Vertopal API. |
| M-2065 | Vertopal | apiKey | yes | no | 2 | M+A | Convert your files to a variety of formats using Vertopal API |
| M-0681 | WakaTime | ? | ? | ? | 2 | M | Automated time tracking leaderboards for programmers. |
| M-3113 | WakaTime | none | yes | no | 2 | M | Automated time tracking leaderboards for programmers |
| M-0328 | WAV to MP3 API | apiKey | ? | yes | 2 | M+A | This API lets you convert wav files to mp3. |
| M-1848 | WAV to MP3 API | apiKey | yes | yes | 2 | M+A | This API lets you convert wav files to mp3 |
| M-2064 | WebPDF | apiKey | yes | no | 1 | M+A | Work with PDF files via API |
| M-0632 | Zube | OAuth | ? | unknown | 2 | M+A | Full stack project management. |
| M-3112 | Zube | OAuth | yes | no | 2 | M+A | Full stack project management |

### 3.x Email — 65 entri (no-auth 9, HTTPS-yes 33, auth-? 8)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1697 | Abstract Email Validation | apiKey | ? | yes | 2 | M+A | Validate email deliverability. 100 free requests on signup. |
| M-3111 | Abstract Email Validation | apiKey | yes | yes | 2 | M+A | Validate email addresses for deliverability and spam |
| M-0295 | Academic Email API | apiKey | ? | yes | 2 | M+A | This API allows you to verify whether an email belongs to a recognized educational institution. |
| M-1847 | Academic Email API | apiKey | yes | yes | 2 | M+A | This API allows you to verify whether an email belongs to a recognized educational institution |
| M-3110 | apilayer mailboxlayer | apiKey | yes | no | 1 | M+A | Email address validation |
| M-0020 | Atomic Mail | apiKey | ? | unknown | 1 | M+A | Email for AI agents with programmatic inbox creation and send/receive over the open JMAP standard. |
| M-1537 | Cloudmersive Validate | apiKey | ? | yes | 4 | M+A | Validate email addresses, phone numbers, VAT numbers and domain names. |
| M-3109 | Cloudmersive Validate | apiKey | yes | yes | 4 | M+A | Validate email addresses, phone numbers, VAT numbers and domain names |
| M-1444 | Disify | ? | ? | ? | 2 | M | Validate and detect disposable and temporary email addresses. |
| M-3108 | Disify | none | yes | yes | 2 | M | Validate and detect disposable and temporary email addresses |
| M-1433 | DropMail | ? | ? | ? | 2 | M | GraphQL API for creating and managing ephemeral e-mail inboxes. |
| M-3107 | DropMail | none | yes | no | 2 | M | GraphQL API for creating and managing ephemeral e-mail inboxes |
| M-0596 | Emailvalidation | apiKey | ? | yes | 2 | M+A | E-Mail address validation. |
| M-2063 | Emailvalidation | apiKey | yes | yes | 2 | M+A | E-Mail address validation |
| M-2062 | Enveloop | apiKey | yes | yes | 1 | M+A | Design, host, and send emails and texts. All from one place - with a simple API |
| M-3106 | EVA | none | yes | yes | 1 | M | Validate email addresses |
| M-0211 | FreeCustom.Email | apiKey | ? | yes | 2 | M+A | Disposable email inboxes with OTP extraction and real-time WebSocket events. |
| M-1799 | FreeCustom.Email | apiKey | yes | yes | 2 | M+A | Disposable email inboxes with OTP extraction and real-time WebSocket events |
| M-1301 | Guerrilla Mail | ? | ? | ? | 2 | M | Disposable temporary Email addresses. |
| M-3105 | Guerrilla Mail | none | yes | no | 2 | M | Disposable temporary Email addresses |
| M-0408 | Heybounce | ? | ? | ? | 2 | M | Email Verification API. |
| M-1918 | Heybounce | none | yes | yes | 2 | M | Email Verification API |
| M-1246 | ImprovMX | apiKey | ? | unknown | 2 | M+A | API for free email forwarding service. |
| M-3104 | ImprovMX | apiKey | yes | no | 2 | M+A | API for free email forwarding service |
| M-0394 | IndiePitcher | apiKey | ? | yes | 2 | M+A | Everything email for your startup with markdown support. |
| M-1902 | IndiePitcher | apiKey | yes | yes | 2 | M+A | Everything email for your startup with markdown support |
| M-1189 | Kickbox | ? | ? | ? | 2 | M | Email verification API. |
| M-3103 | Kickbox | none | yes | yes | 2 | M | Email verification API |
| M-1157 | mail.gw | ? | ? | ? | 2 | M | 10 Minute Mail. |
| M-3102 | mail.gw | none | yes | yes | 2 | M | 10 Minute Mail |
| M-1156 | mail.tm | ? | ? | ? | 2 | M | Temporary Email Service. |
| M-3101 | mail.tm | none | yes | yes | 2 | M | Temporary Email Service |
| M-1155 | MailboxValidator | apiKey | ? | unknown | 2 | M+A | Validate email address to improve deliverability. |
| M-3100 | MailboxValidator | apiKey | yes | no | 2 | M+A | Validate email address to improve deliverability |
| M-0059 | MailChannels | apiKey | ? | no | 1 | M+A | Send transactional email over HTTPS with official JavaScript, Python and PHP SDKs. |
| M-1154 | MailCheck.ai | ? | ? | ? | 2 | M | Prevent users to sign up with temporary email addresses. |
| M-3099 | MailCheck.ai | none | yes | no | 2 | M | Prevent users to sign up with temporary email addresses |
| M-0066 | MailTester Ninja | apiKey | ? | yes | 1 | M+A | Real-time email verification checked live against the mail server: valid, invalid or catch-all, dis… |
| M-1150 | Mailtrap | apiKey | ? | unknown | 2 | M+A | A service for the safe testing of emails sent from the development and staging environments. |
| M-3098 | Mailtrap | apiKey | yes | no | 2 | M+A | A service for the safe testing of emails sent from the development and staging environments |
| M-0155 | MailValid | apiKey | ? | yes | 1 | M+A | Real-time email verification API with SMTP, MX, disposable, role-based, and catch-all detection. Ve… |
| M-0265 | NoParam | apiKey | ? | unknown | 2 | M+A | Email validation API for real-time &amp; bulk checking. |
| M-1846 | NoParam | apiKey | yes | no | 2 | M+A | Email validation API for real-time &amp; bulk checking |
| M-0467 | Notilify | apiKey | ? | yes | 2 | M+A | A seamless messaging platform &amp; API to send all types of SMS. |
| M-1956 | Notilify | apiKey | yes | yes | 2 | M+A | A seamless messaging platform &amp; API to send all types of SMS |
| M-0521 | Proweblook Email Checker | apiKey | ? | yes | 2 | M+A | Validate email addresses without sending. |
| M-2061 | Proweblook Email Checker | apiKey | yes | yes | 2 | M+A | Validate email addresses without sending |
| M-0509 | Resend | apiKey | ? | yes | 2 | M+A | Email API for developers. |
| M-2060 | Resend | apiKey | yes | yes | 2 | M+A | Email API for developers |
| M-0873 | Sendgrid | apiKey | ? | unknown | 2 | M+A | A cloud-based SMTP provider that allows you to send emails without having to maintain email servers. |
| M-3097 | Sendgrid | apiKey | yes | no | 2 | M+A | A cloud-based SMTP provider that allows you to send emails without having to maintain email servers |
| M-0872 | Sendinblue | apiKey | ? | unknown | 2 | M+A | A service that provides solutions relating to marketing and/or transactional email and/or SMS. |
| M-3096 | Sendinblue | apiKey | yes | no | 2 | M+A | A service that provides solutions relating to marketing and/or transactional email and/or SMS |
| M-0431 | Sweego | apiKey | ? | yes | 2 | M+A | Self-serve multichannel notification platform for transactional email, SMS, push web&amp; mobile, c… |
| M-1943 | Sweego | apiKey | yes | yes | 2 | M+A | Self-serve multichannel notification platform for transactional email, SMS, push web&amp; mobile, c… |
| M-0326 | Sweep Emails | apiKey | ? | no | 2 | M+A | Reliable email validation API with Free tier. |
| M-1845 | Sweep Emails | apikey | yes | no | 2 | M+A | Reliable email validation API with Free tier |
| M-0302 | Temporary and Disposable emails API | apiKey | ? | yes | 2 | M+A | This API provides temporary &amp; disposable email addresses. |
| M-1844 | Temporary and Disposable emails API | apiKey | yes | yes | 2 | M+A | This API provides temporary &amp; disposable email addresses |
| M-0401 | Trueguard | apiKey | ? | no | 2 | M+A | Trueguard offers API for detecting temporary emails, free-tier abusers and automated bots. |
| M-1917 | Trueguard | apiKey | yes | no | 2 | M+A | Trueguard offers API for detecting temporary emails, free-tier abusers and automated bots |
| M-2059 | Valid Email | apiKey | yes | no | 1 | M+A | Verify email addresses for spam and delivery |
| M-3095 | Verifier | apiKey | yes | yes | 1 | M+A | Verifies that a given email is real |
| M-0331 | Zyntra | apiKey | ? | unknown | 2 | M+A | Unlimited e-mail inboxes with API access. Catch OTPs, reset links, and sign-up emails in test flows. |
| M-1843 | Zyntra | apiKey | yes | no | 2 | M+A | Unlimited e-mail inboxes with API access. Catch OTPs, reset links, and sign-up emails in test flows |

### 3.x Entertainment — 36 entri (no-auth 17, HTTPS-yes 19, auth-? 15)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1563 | chucknorris.io | ? | ? | ? | 2 | M | JSON API for hand curated Chuck Norris jokes. |
| M-3094 | chucknorris.io | none | yes | no | 2 | M | JSON API for hand curated Chuck Norris jokes |
| M-1502 | Corporate Buzz Words | ? | ? | ? | 2 | M | REST API for Corporate Buzz Words. |
| M-3093 | Corporate Buzz Words | none | yes | yes | 2 | M | REST API for Corporate Buzz Words |
| M-0104 | Deny By Default as a Service | ? | ? | ? | 1 | M | Random creative rejection and acceptance reasons. |
| M-0580 | elonmu.sh | ? | ? | ? | 2 | M | Get random news article featuring Elon Musk. |
| M-2058 | elonmu.sh | none | yes | no | 2 | M | Get random news article featuring Elon Musk |
| M-3092 | Excuser | none | yes | no | 1 | M | Get random excuses for various situations |
| M-2057 | Fuck Off As A Service | none | yes | no | 2 | M | FOAAS (Fuck Off As A Service) provides a modern, RESTful, scalable solution to the common problem o… |
| M-3091 | Fun Fact | none | yes | yes | 1 | M | A simple HTTPS api that can randomly select and return a fact from the FFA database |
| M-1249 | Imgflip | ? | ? | ? | 2 | M | Gets an array of popular memes. |
| M-3090 | Imgflip | none | yes | no | 2 | M | Gets an array of popular memes |
| M-0512 | JokeAPI | ? | ? | ? | 4 | M | Jokes in multiple formats. |
| M-2056 | JokeAPI | none | yes | yes | 4 | M | Jokes in multiple formats |
| M-0490 | Keanu Reeves Whoa | ? | ? | ? | 2 | M | JSON API for every &quot;whoa&quot; said by actor Keanu Reeves in his movies. |
| M-2055 | Keanu Reeves Whoa | none | yes | no | 2 | M | JSON API for every &quot;whoa&quot; said by actor Keanu Reeves in his movies |
| M-1134 | Meme Maker | ? | ? | ? | 2 | M | REST API for create your own meme. |
| M-3089 | Meme Maker | none | yes | no | 2 | M | REST API for create your own meme |
| M-0164 | Memesio | ? | ? | ? | 1 | M | Meme creation API with templates, editable captions and hosted share links. |
| M-0275 | Multilingual AI Zodiac | apiKey | ? | yes | 2 | M+A | Personalized daily horoscopes and zodiac insights in 100+ languages. |
| M-1842 | Multilingual AI Zodiac | apiKey | yes | yes | 2 | M+A | Personalized daily horoscopes and zodiac insights in 100+ languages |
| M-3088 | NaMoMemes | none | yes | no | 1 | M | Memes on Narendra Modi |
| M-0537 | Official Joke | ? | ? | ? | 2 | M | API for random and programming jokes. |
| M-2054 | Official Joke | none | yes | no | 2 | M | API for random and programming jokes |
| M-2053 | Puns | none | yes | yes | 1 | M | Puns and pun based memes. REST API |
| M-0540 | Random Dad Joke | ? | ? | ? | 2 | M | API for largest selection of dad jokes on the internet. |
| M-2052 | Random Dad Joke | none | yes | no | 2 | M | API for largest selection of dad jokes on the internet |
| M-0919 | Random Useless Facts | ? | ? | ? | 2 | M | Get useless, but true facts. |
| M-3087 | Random Useless Facts | none | yes | no | 2 | M | Get useless, but true facts |
| M-0097 | Rope Drop News | ? | ? | ? | 1 | M | Live Disney and Universal theme park wait times, ride reliability, crowds, and Lightning Lane price… |
| M-0627 | Techy | ? | ? | ? | 2 | M | JSON and Plaintext API for tech-savvy sounding phrases. |
| M-3086 | Techy | none | yes | no | 2 | M | JSON and Plaintext API for tech-savvy sounding phrases |
| M-0280 | World Fun Facts (RapidAPI) | apiKey | ? | yes | 2 | M+A | Fun and interesting facts with multi-language support. |
| M-1841 | World Fun Facts (RapidAPI) | apiKey | yes | yes | 2 | M+A | Fun and interesting facts with multi-language support |
| M-0197 | Yo Momma Jokes | ? | ? | ? | 2 | M | REST API for Yo Momma Jokes. |
| M-3085 | Yo Momma Jokes | none | yes | no | 2 | M | REST API for Yo Momma Jokes |

### 3.x Environment — 38 entri (no-auth 8, HTTPS-yes 19, auth-? 7)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0301 | 1ClickImpact | apiKey | ? | yes | 2 | M+A | Environmental impact API for tree planting, carbon offsetting and ocean cleanup. |
| M-1840 | 1ClickImpact | apiKey | yes | yes | 2 | M+A | Environmental impact API for tree planting, carbon offsetting and ocean cleanup |
| M-1839 | Air Quality Index | none | yes | no | 1 | M | Real-time air quality data including AQI and pollutant concentrations for worldwide locations |
| M-1590 | BreezoMeter Pollen | apiKey | ? | unknown | 2 | M+A | Daily Forecast pollen conditions data for a specific location. |
| M-3084 | BreezoMeter Pollen | apiKey | yes | no | 2 | M+A | Daily Forecast pollen conditions data for a specific location |
| M-1582 | Carbon Interface | apiKey | ? | yes | 2 | M+A | API to calculate carbon (C02) emissions estimates for common C02 emitting activities. |
| M-3083 | Carbon Interface | apiKey | yes | yes | 2 | M+A | API to calculate carbon (C02) emissions estimates for common C02 emitting activities |
| M-1545 | Climatiq | apiKey | ? | yes | 2 | M+A | Calculate the environmental footprint created by a broad range of emission-generating activities. |
| M-3082 | Climatiq | apiKey | yes | yes | 2 | M+A | Calculate the environmental footprint created by a broad range of emission-generating activities |
| M-1535 | Cloverly | apiKey | ? | unknown | 2 | M+A | API calculates the impact of common carbon-intensive activities in real time. |
| M-3081 | Cloverly | apiKey | yes | no | 2 | M+A | API calculates the impact of common carbon-intensive activities in real time |
| M-3080 | CO2 Offset | none | yes | no | 1 | M | API calculates and validates the carbon footprint |
| M-1466 | Danish data service Energi | ? | ? | ? | 2 | M | Open energy data from Energinet to society. |
| M-3079 | Danish data service Energi | none | yes | no | 2 | M | Open energy data from Energinet to society |
| M-1302 | GrünstromIndex | ? | ? | ? | 2 | M | Green Power Index for Germany (Grünstromindex/GSI). |
| M-3078 | GrünstromIndex | none | no | yes | 2 | M | Green Power Index for Germany (Grünstromindex/GSI) |
| M-1220 | IQAir | apiKey | ? | unknown | 2 | M+A | Air quality and weather data. |
| M-3077 | IQAir | apiKey | yes | no | 2 | M+A | Air quality and weather data |
| M-1161 | Luchtmeetnet | ? | ? | ? | 2 | M | Predicted and actual air quality components for The Netherlands (RIVM). |
| M-3076 | Luchtmeetnet | none | yes | no | 2 | M | Predicted and actual air quality components for The Netherlands (RIVM) |
| M-1093 | National Grid ESO | ? | ? | ? | 2 | M | Open data from Great Britain’s Electricity System Operator. |
| M-3075 | National Grid ESO | none | yes | no | 2 | M | Open data from Great Britain’s Electricity System Operator |
| M-0998 | OpenAQ | apiKey | ? | unknown | 2 | M+A | Open air quality data. |
| M-3074 | OpenAQ | apiKey | yes | no | 2 | M+A | Open air quality data |
| M-0960 | PM2.5 Open Data Portal | ? | ? | ? | 2 | M | Open low-cost PM2.5 sensor data. |
| M-3073 | PM2.5 Open Data Portal | none | yes | no | 2 | M | Open low-cost PM2.5 sensor data |
| M-3072 | PM25.in | apiKey | no | no | 1 | M+A | Air quality of China |
| M-3071 | PVWatts | apiKey | yes | no | 1 | M+A | Energy production photovoltaic (PV) energy systems |
| M-0037 | Solematica | ? | ? | ? | 1 | M | Compare Italian solar installer offers, energy prices (PUN/ARERA) and satellite roof data. |
| M-0838 | Srp Energy | apiKey | ? | no | 2 | M+A | Hourly usage energy report for Srp customers. |
| M-3070 | Srp Energy | apiKey | yes | no | 2 | M+A | Hourly usage energy report for Srp customers |
| M-0595 | Thames Water Open Data | apiKey | ? | unknown | 2 | M+A | Open Data from the UK&#x27;s largest water and wastewater services company. |
| M-2051 | Thames Water Open Data | apiKey | yes | no | 2 | M+A | Open Data from the UK&#x27;s largest water and wastewater services company |
| M-0723 | UK Carbon Intensity | ? | ? | ? | 2 | M | The Official Carbon Intensity API for Great Britain developed by National Grid. |
| M-3069 | UK Carbon Intensity | none | yes | no | 2 | M | The Official Carbon Intensity API for Great Britain developed by National Grid |
| M-0589 | WattBuy | apiKey | ? | yes | 2 | M+A | Electricity usage estimations, carbon footprint estimations, and utility data. |
| M-2050 | WattBuy | apiKey | yes | yes | 2 | M+A | Electricity usage estimations, carbon footprint estimations, and utility data |
| M-3068 | Website Carbon | apiKey | yes | yes | 1 | M+A | API to estimate the carbon footprint of loading web pages |

### 3.x Events — 6 entri (no-auth 0, HTTPS-yes 3, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1408 | Eventbrite | OAuth | ? | unknown | 2 | M+A | Find events. |
| M-3067 | Eventbrite | OAuth | yes | no | 2 | M+A | Find events |
| M-0875 | SeatGeek | apiKey | ? | unknown | 2 | M+A | Search events, venues and performers. |
| M-3066 | SeatGeek | apiKey | yes | no | 2 | M+A | Search events, venues and performers |
| M-0788 | Ticketmaster | apiKey | ? | unknown | 2 | M+A | Search events, attractions, or venues. |
| M-3065 | Ticketmaster | apiKey | yes | no | 2 | M+A | Search events, attractions, or venues |

### 3.x Finance — 149 entri (no-auth 12, HTTPS-yes 67, auth-? 19)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1692 | Abstract VAT Validation | apiKey | ? | yes | 2 | M+A | Validate VAT numbers and return VAT rates. 100 free requests on signup. |
| M-3064 | Abstract VAT Validation | apiKey | yes | yes | 2 | M+A | Validate VAT numbers and calculate VAT rates |
| M-0073 | Adanos | apiKey | ? | yes | 1 | M+A | Stock and crypto sentiment from Reddit, X, financial news, and Polymarket. |
| M-0096 | Aegwah Actuals | apiKey | ? | no | 1 | M+A | Aegwah Actuals: as-filed GAAP EPS for S&amp;P 500/400 with EDGAR accession on every row, plus BMO/A… |
| M-0118 | Agent Toolbelt | apiKey | ? | unknown | 1 | M+A | AI-generated stock analysis (investment thesis, valuation, insider signal, earnings) from live fund… |
| M-1674 | Aletheia | apiKey | ? | yes | 2 | M+A | Insider trading data, earnings call analysis, financial statements, and more. |
| M-3063 | Aletheia | apiKey | yes | yes | 2 | M+A | Insider trading data, earnings call analysis, financial statements, and more |
| M-3062 | Alpaca | apiKey | yes | yes | 1 | M+A | Realtime and historical market data on all US equities and ETFs |
| M-1672 | Alpha Vantage | apiKey | ? | unknown | 2 | M+A | Realtime and historical stock data. |
| M-3061 | Alpha Vantage | apiKey | yes | no | 2 | M+A | Realtime and historical stock data |
| M-0190 | AlphaAI | apiKey | ? | unknown | 1 | M+A | AI-enriched financial &amp; insider-trading news, scored for relevance. |
| M-0146 | AlphaSMO | ? | ? | ? | 1 | M | SEC 13F institutional holdings, Form 4 insider trading, and smart money convergence signals. Free a… |
| M-0065 | AlQANAAS Gold Data | ? | ? | ? | 1 | M | Live XAUUSD, country gold prices, and weekly gold research in JSON and CSV. |
| M-3060 | apilayer marketstack | apiKey | yes | no | 1 | M+A | Real-Time, Intraday &amp; Historical Market Data API |
| M-0048 | APIllow | apiKey | ? | yes | 1 | M+A | Zillow property data with 50+ fields per listing. |
| M-0428 | ArgentoFX | ? | ? | ? | 2 | M | Real-time foreign exchange rates for Argentina. |
| M-1930 | ArgentoFX | none | yes | yes | 2 | M | Real-time foreign exchange rates for Argentina |
| M-2049 | Atom Finance | apiKey | yes | yes | 1 | M+A | Atom Finance provides access to market, earnings and news data |
| M-0456 | Banco do Brasil | OAuth | ? | yes | 2 | M+A | All Banco do Brasil financial transaction APIs. |
| M-3059 | Banco do Brasil | OAuth | yes | yes | 2 | M+A | All Banco do Brasil financial transaction APIs |
| M-3058 | Bank Data API | apiKey | yes | no | 1 | M+A | Instant IBAN and SWIFT number validation across the globe |
| M-0105 | Bargo Congress Trades | ? | ? | ? | 1 | M | U.S. Congress STOCK Act stock trades with per-trade performance. |
| M-1623 | Billplz | apiKey | ? | unknown | 2 | M+A | Payment platform. |
| M-3057 | Billplz | apiKey | yes | no | 2 | M+A | Payment platform |
| M-1619 | Binlist | ? | ? | ? | 2 | M | Public access to a database of IIN/BIN information. |
| M-3056 | Binlist | none | yes | no | 2 | M | Public access to a database of IIN/BIN information |
| M-1603 | Boleto.Cloud | apiKey | ? | unknown | 2 | M+A | A api to generate boletos in Brazil. |
| M-3055 | Boleto.Cloud | apiKey | yes | no | 2 | M+A | A api to generate boletos in Brazil |
| M-0393 | Bullbear Advisors | ? | ? | ? | 2 | M | See strong buy and sell signals the day they occur. Get today&#x27;s stocks that closed with a stro… |
| M-1900 | Bullbear Advisors | none | yes | no | 2 | M | See strong buy and sell signals the day they occur. Get today&#x27;s stocks that closed with a stro… |
| M-0113 | Casheva | ? | ? | ? | 1 | M | Financial data for Argentina, Spain and Mexico: USD rates, inflation, Euribor, ICL. |
| M-1560 | Citi | apiKey | ? | unknown | 2 | M+A | All Citigroup account and statement data APIs. |
| M-3054 | Citi | apiKey | yes | no | 2 | M+A | All Citigroup account and statement data APIs |
| M-0427 | DolarAPI | ? | ? | ? | 2 | M | Real-time exchange rates for Latin American currencies. |
| M-1929 | DolarAPI | none | yes | yes | 2 | M | Real-time exchange rates for Latin American currencies |
| M-0260 | Earnings Feed | apiKey | ? | no | 2 | M+A | SEC filings, insider transactions, institutional holdings. |
| M-1835 | Earnings Feed | apiKey | yes | no | 2 | M+A | SEC filings, insider transactions, institutional holdings |
| M-1424 | Econdb | ? | ? | ? | 2 | M | Global macroeconomic data. |
| M-3053 | Econdb | none | yes | yes | 2 | M | Global macroeconomic data |
| M-0151 | eunormia E-Invoice API | apiKey | ? | unknown | 1 | M+A | Eunormia turns your invoice data into a ZUGFeRD/Factur-X PDF/A-3 per EN 16931 — and validates every… |
| M-1397 | Fed Treasury | ? | ? | ? | 2 | M | U.S. Department of the Treasury Data. |
| M-3052 | Fed Treasury | none | yes | no | 2 | M | U.S. Department of the Treasury Data |
| M-0011 | Filingrail | apiKey | ? | unknown | 1 | M+A | SEC EDGAR filings, XBRL financials, Form 4 insider trades, 8-K events and 13F holdings, each record… |
| M-1391 | Finage | apiKey | ? | unknown | 2 | M+A | Finage is a stock, currency, cryptocurrency, indices, and ETFs real-time &amp; historical data prov… |
| M-3051 | Finage | apiKey | yes | no | 2 | M+A | Finage is a stock, currency, cryptocurrency, indices, and ETFs real-time &amp; historical data prov… |
| M-0376 | Financial Data | apiKey | ? | unknown | 2 | M+A | Stock market and financial data. |
| M-1834 | Financial Data | apiKey | yes | no | 2 | M+A | Stock market and financial data |
| M-1388 | Financial Modeling Prep | apiKey | ? | unknown | 2 | M+A | Realtime and historical stock data. |
| M-3050 | Financial Modeling Prep | apiKey | yes | no | 2 | M+A | Realtime and historical stock data |
| M-0334 | FinFeedAPI | apiKey | ? | unknown | 2 | M+A | Developer-first market data API. |
| M-1833 | FinFeedAPI | apiKey | yes | no | 2 | M+A | Developer-first market data API |
| M-1385 | Finnhub | apiKey | ? | unknown | 2 | M+A | Real-Time RESTful APIs and Websocket for Stocks, Currencies, and Crypto. |
| M-3049 | Finnhub | apiKey | yes | no | 2 | M+A | Real-Time RESTful APIs and Websocket for Stocks, Currencies, and Crypto |
| M-0198 | FinSignals | apiKey | ? | yes | 1 | M+A | Sentiment, direction &amp; quality classification for Reddit financial social posts. |
| M-1832 | Finturest IBAN | apiKey | yes | no | 1 | M+A | Fast, accurate IBAN validation and generation |
| M-1371 | FRED | apiKey | ? | yes | 2 | M+A | Economic data from the Federal Reserve Bank of St. Louis. |
| M-3048 | FRED | apiKey | yes | yes | 2 | M+A | Economic data from the Federal Reserve Bank of St. Louis |
| M-1364 | Front Accounting APIs | OAuth | ? | yes | 2 | M+A | Front accounting is multilingual and multicurrency software for small businesses. |
| M-3047 | Front Accounting APIs | OAuth | yes | yes | 2 | M+A | Front accounting is multilingual and multicurrency software for small businesses |
| M-0244 | FXMacroData | apiKey | ? | yes | 2 | M+A | Real-time forex macroeconomic API for all major currency pairs sourced from central bank announceme… |
| M-1798 | FXMacroData | apiKey | yes | yes | 2 | M+A | Real-time forex macroeconomic API for all major currency pairs sourced from central bank announceme… |
| M-0050 | German Tax Calculator | apiKey | ? | no | 1 | M+A | Tax calculations for Germany: income tax, crypto, commuter allowance, and more. |
| M-3046 | Hotstoks | apiKey | yes | yes | 1 | M+A | Stock market data powered by SQL |
| M-0185 | IBANforge | apiKey | ? | no | 1 | M+A | IBAN and bank/BIC reference checks, with sourced results and a keyless validation trial. |
| M-1258 | IEX Cloud | apiKey | ? | yes | 2 | M+A | Realtime &amp; Historical Stock and Market Data. |
| M-3045 | IEX Cloud | apiKey | yes | yes | 2 | M+A | Realtime &amp; Historical Stock and Market Data |
| M-1256 | IG | apiKey | ? | unknown | 2 | M+A | Spreadbetting and CFD Market Data. |
| M-3044 | IG | apiKey | yes | no | 2 | M+A | Spreadbetting and CFD Market Data |
| M-0359 | IIN API | apiKey | ? | yes | 2 | M+A | IIN API allows you to accurately identify the issuing bank, card type, country of origin, and other… |
| M-1831 | IIN API | apiKey | yes | yes | 2 | M+A | IIN API allows you to accurately identify the issuing bank, card type, country of origin, and other… |
| M-1245 | Indian Mutual Fund | ? | ? | ? | 2 | M | Get complete history of India Mutual Funds Data. |
| M-3043 | Indian Mutual Fund | none | yes | no | 2 | M | Get complete history of India Mutual Funds Data |
| M-1234 | Intrinio | apiKey | ? | unknown | 2 | M+A | A wide selection of financial data feeds. |
| M-3042 | Intrinio | apiKey | yes | no | 2 | M+A | A wide selection of financial data feeds |
| M-0195 | KeepRule | ? | ? | ? | 1 | M | Investment principles and quotes from Buffett, Munger, and other masters. |
| M-0576 | Kite Connect | apiKey | ? | no | 2 | M+A | Stock market investment and trading platform. |
| M-2048 | Kite Connect | apiKey | yes | no | 2 | M+A | Stock market investment and trading platform |
| M-1186 | Klarna | apiKey | ? | unknown | 2 | M+A | Klarna payment and shopping service. |
| M-3041 | Klarna | apiKey | yes | no | 2 | M+A | Klarna payment and shopping service |
| M-1130 | MercadoPago | apiKey | ? | unknown | 2 | M+A | Mercado Pago API reference - all the information you need to develop your integrations. |
| M-3040 | MercadoPago | apiKey | yes | no | 2 | M+A | Mercado Pago API reference - all the information you need to develop your integrations |
| M-0177 | Metal Sentinel | apiKey | ? | unknown | 1 | M+A | Real-time precious and base metals prices. One API. Zero cost. |
| M-1110 | Mono | apiKey | ? | unknown | 2 | M+A | Connect with users’ bank accounts and access transaction data in Africa. |
| M-3039 | Mono | apiKey | yes | no | 2 | M+A | Connect with users’ bank accounts and access transaction data in Africa |
| M-1108 | Moov | apiKey | ? | unknown | 2 | M+A | The Moov API makes it simple for platforms to send, receive, and store money. |
| M-3038 | Moov | apiKey | yes | no | 2 | M+A | The Moov API makes it simple for platforms to send, receive, and store money |
| M-1095 | Nasdaq Data Link | apiKey | ? | unknown | 2 | M+A | Stock market data. |
| M-3037 | Nordigen | apiKey | yes | no | 1 | M+A | Connect to bank accounts using official bank APIs and get raw transaction data |
| M-0229 | Open Bank Project | apiKey | ? | yes | 2 | M+A | Enable account holders to interact with their banks using a wider range of applications and service… |
| M-1797 | Open Bank Project | apiKey | yes | yes | 2 | M+A | Enable account holders to interact with their banks using a wider range of applications and services |
| M-0994 | OpenFIGI | apiKey | ? | yes | 2 | M+A | Equity, index, futures, options symbology from Bloomberg LP. |
| M-3036 | OpenFIGI | apiKey | yes | yes | 2 | M+A | Equity, index, futures, options symbology from Bloomberg LP |
| M-0404 | ParityVend | apiKey | ? | yes | 2 | M+A | Globalize your business by auto-adapting pricing for each visitor with Purchasing Power Parity. |
| M-1916 | ParityVend | apiKey | yes | yes | 2 | M+A | Globalize your business by auto-adapting pricing for each visitor with Purchasing Power Parity |
| M-0962 | Plaid | apiKey | ? | unknown | 2 | M+A | Connect with user&#x27;s bank accounts and access transaction data. |
| M-3035 | Plaid | apiKey | yes | no | 2 | M+A | Connect with user&#x27;s bank accounts and access transaction data |
| M-0952 | Polygon | apiKey | ? | unknown | 2 | M+A | Historical stock market data. |
| M-3034 | Polygon | apiKey | yes | no | 2 | M+A | Historical stock market data |
| M-0047 | Polymarket | apiKey | ? | yes | 1 | M+A | Prediction market data including markets, prices, and order book. |
| M-0951 | Portfolio Optimizer | ? | ? | ? | 2 | M | Portfolio analysis and optimization. |
| M-3033 | Portfolio Optimizer | none | yes | yes | 2 | M | Portfolio analysis and optimization |
| M-0911 | Razorpay IFSC | ? | ? | ? | 2 | M | Indian Financial Systems Code (Bank Branch Codes). |
| M-3032 | Razorpay IFSC | none | yes | no | 2 | M | Indian Financial Systems Code (Bank Branch Codes) |
| M-0909 | Real Time Finance | apiKey | ? | unknown | 2 | M+A | Websocket API to access realtime stock data. |
| M-3031 | Real Time Finance | apiKey | no | no | 2 | M+A | Websocket API to access realtime stock data |
| M-0392 | Realie Property Data API | apiKey | ? | no | 2 | M+A | Realie&#x27;s property data is directly sourced from local municipalities and contains over 100 dat… |
| M-1830 | Realie Property Data API | apiKey | yes | no | 2 | M+A | Realie&#x27;s property data is directly sourced from local municipalities and contains over 100 dat… |
| M-0069 | ReceiptEdit Sales Tax API | ? | ? | ? | 1 | M | Free sales-tax lookup API covering all US states + zip-level city/county rates. No signup, no rate … |
| M-0439 | RentCast | apiKey | ? | yes | 2 | M+A | Retrieve real-time property and rental data for real estate in the United States. |
| M-1942 | RentCast | apiKey | yes | yes | 2 | M+A | Retrieve real-time property and rental data for real estate in the United States |
| M-2047 | Repetiti | apiKey | yes | yes | 1 | M+A | Repetiti 3d Printer Management Service |
| M-0089 | Salary API | apiKey | ? | yes | 1 | M+A | The REST API returns structured JSON responses containing salary ranges, hourly rates, compensation… |
| M-0437 | SEC EDGAR Data | ? | ? | ? | 2 | M | API to access annual reports of public US companies. |
| M-3030 | SEC EDGAR Data | none | yes | yes | 2 | M | API to access annual reports of public US companies |
| M-0188 | SiftingIO | apiKey | ? | yes | 1 | M+A | Market data for stocks, forex, crypto, commodities and DEX. |
| M-0858 | SmartAPI | apiKey | ? | unknown | 2 | M+A | Gain access to set of &lt;SmartAPI&gt; and create end-to-end broking services. |
| M-3029 | SmartAPI | apiKey | yes | no | 2 | M+A | Gain access to set of &lt;SmartAPI&gt; and create end-to-end broking services |
| M-0034 | Statistics of the World | ? | ? | ? | 1 | M | GDP, population, inflation &amp; 440+ indicators for 218 countries. |
| M-0831 | StockData | apiKey | ? | yes | 2 | M+A | Real-Time, Intraday &amp; Historical Market Data, News and Sentiment API. |
| M-3028 | StockData | apiKey | yes | yes | 2 | M+A | Real-Time, Intraday &amp; Historical Market Data, News and Sentiment API |
| M-0346 | Stripe | apiKey | ? | unknown | 2 | M+A | Payment processing, subscriptions, and financial management. |
| M-1829 | Stripe | apiKey | yes | no | 2 | M+A | Payment processing, subscriptions, and financial management |
| M-3027 | Styvio | apiKey | yes | no | 1 | M+A | Realtime and historical stock data and current stock sentiment |
| M-0206 | Sugra API | apiKey | ? | yes | 2 | M+A | One API across markets, economics, commodities, climate, government, and global news. 1,400+ endpoi… |
| M-1796 | Sugra API | apiKey | yes | yes | 2 | M+A | One API across markets, economics, commodities, climate, government, and global news. 1,400+ endpoi… |
| M-0094 | Svensk Skatte-API | apiKey | ? | unknown | 1 | M+A | Swedish tax calculations: ISK, VAT, income tax, employer contributions. |
| M-3026 | Tax Data API | apiKey | yes | no | 1 | M+A | Instant VAT number and tax validation across the globe |
| M-0387 | TradeWatch | apiKey | ? | yes | 2 | M+A | Real time financial market data. |
| M-1828 | TradeWatch | apiKey | yes | yes | 2 | M+A | Real time financial market data |
| M-0775 | Tradier | OAuth | ? | yes | 2 | M+A | US equity/option market data (delayed, intraday, historical). |
| M-3025 | Tradier | OAuth | yes | yes | 2 | M+A | US equity/option market data (delayed, intraday, historical) |
| M-0731 | Twelve Data | apiKey | ? | unknown | 2 | M+A | Stock market data (real-time &amp; historical). |
| M-3024 | Twelve Data | apiKey | yes | no | 2 | M+A | Stock market data (real-time &amp; historical) |
| M-0364 | Validate IBAN API | apiKey | ? | yes | 2 | M+A | This API lets you quickly validate IBAN bank codes. |
| M-1827 | Validate IBAN API | apiKey | yes | yes | 2 | M+A | This API lets you quickly validate IBAN bank codes |
| M-0489 | Validate Swift/BIC | apiKey | ? | yes | 2 | M+A | Validates BIC/SWIFT code. |
| M-2046 | Validate Swift/BIC | apiKey | yes | yes | 2 | M+A | Validates BIC/SWIFT code |
| M-0222 | ValueRay | ? | ? | ? | 2 | M | Technical, quantitative and sentiment data for stocks and ETFs, optimized for AI/LLM. |
| M-1795 | ValueRay | none | yes | yes | 2 | M | Technical, quantitative and sentiment data for stocks and ETFs, optimized for AI/LLM |
| M-0679 | WallstreetBets | ? | ? | ? | 2 | M | WallstreetBets Stock Comments Sentiment Analysis. |
| M-3023 | WallstreetBets | none | yes | no | 2 | M | WallstreetBets Stock Comments Sentiment Analysis |
| M-0135 | WealthTools \| Personal Finance API | apiKey | ? | yes | 1 | M+A | Free REST API for personal finance calculations — mortgage payments, investment growth projections,… |
| M-0386 | xChangeApi | apiKey | ? | yes | 2 | M+A | Exchange rates &amp; real time market data. |
| M-1826 | xChangeApi | apiKey | yes | yes | 2 | M+A | Exchange rates &amp; real time market data |
| M-3022 | Yahoo Finance | apiKey | yes | yes | 1 | M+A | Real time low latency Yahoo Finance API for stock market, crypto currencies, and currency exchange |
| M-0642 | YNAB | OAuth | ? | yes | 2 | M+A | Budgeting &amp; Planning. |
| M-3021 | YNAB | OAuth | yes | yes | 2 | M+A | Budgeting &amp; Planning |
| M-0633 | Zoho Books | OAuth | ? | unknown | 2 | M+A | Online accounting software, built for your business. |
| M-3020 | Zoho Books | OAuth | yes | no | 2 | M+A | Online accounting software, built for your business |

### 3.x Finansial — 4 entri (no-auth 4, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-040 | API Harga Emas/Logam Mulia | none | ? | ? | 1 | ID | API untuk mengecek harga emas/logam mulia dari berbagai website yang menampilkan info harga beli/ju… |
| ID-041 | Currency Exchange | none | ? | ? | 1 | ID | Currency Exchange. |
| ID-042 | Harga Emas | none | ? | ? | 1 | ID | API untuk melihat update harga emas. |
| ID-043 | OJK Investasi API | none | ? | ? | 1 | ID | Sebuah API yang menampilkan daftar investasi legal dan ilegal di Indonesia. Bersumber dari data Oto… |

### 3.x Food & Drink — 52 entri (no-auth 14, HTTPS-yes 24, auth-? 12)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1638 | BaconMockup | ? | ? | ? | 2 | M | Resizable bacon placeholder images. |
| M-3019 | BaconMockup | none | yes | yes | 2 | M | Resizable bacon placeholder images |
| M-1565 | Chomp | apiKey | ? | unknown | 2 | M+A | Data about various grocery products and foods. |
| M-3018 | Chomp | apiKey | yes | no | 2 | M+A | Data about various grocery products and foods |
| M-1529 | Coffee | ? | ? | ? | 2 | M | Random pictures of coffee. |
| M-3017 | Coffee | none | yes | no | 2 | M | Random pictures of coffee |
| M-0150 | DietlyAPI | apiKey | ? | yes | 1 | M+A | Food &amp; nutrition API with 4.2M+ foods (Open Food Facts + community, normalized and confidence-r… |
| M-1422 | Edamam nutrition | apiKey | ? | unknown | 2 | M+A | Nutrition Analysis. |
| M-3016 | Edamam nutrition | apiKey | yes | no | 2 | M+A | Nutrition Analysis |
| M-1421 | Edamam recipes | apiKey | ? | unknown | 2 | M+A | Recipe Search. |
| M-3015 | Edamam recipes | apiKey | yes | no | 2 | M+A | Recipe Search |
| M-1380 | Foodish | ? | ? | ? | 2 | M | Random pictures of food dishes. |
| M-3014 | Foodish | none | yes | yes | 2 | M | Random pictures of food dishes |
| M-3013 | Fruityvice | none | yes | no | 1 | M | Data about all kinds of fruit |
| M-0498 | Jelly Belly Wiki | ? | ? | ? | 2 | M | Data about Jelly Belly beans- flavores, facts, history and more endpoints. |
| M-2045 | Jelly Belly Wiki | none | yes | yes | 2 | M | Data about Jelly Belly beans- flavores, facts, history and more endpoints |
| M-1184 | Kroger | apiKey | ? | unknown | 2 | M+A | Supermarket Data. |
| M-3012 | Kroger | apiKey | yes | no | 2 | M+A | Supermarket Data |
| M-0261 | LCBO | ? | ? | ? | 2 | M | Alcohol. |
| M-3011 | LCBO | none | yes | yes | 2 | M | Alcohol |
| M-1056 | Open Brewery DB | ? | ? | ? | 2 | M | Breweries, Cideries and Craft Beer Bottle Shops. |
| M-3010 | Open Brewery DB | none | yes | yes | 2 | M | Breweries, Cideries and Craft Beer Bottle Shops |
| M-1050 | Open Food Facts | ? | ? | ? | 2 | M | Food Products Database. |
| M-3009 | Open Food Facts | none | yes | no | 2 | M | Food Products Database |
| M-0390 | PunkAPI | ? | ? | ? | 2 | M | BrewDog&#x27;s DIY Dog beer catalogue as an API. |
| M-3008 | PunkAPI | none | yes | yes | 2 | M | BrewDog&#x27;s DIY Dog beer catalogue as an API |
| M-0182 | RecipeAPI | apiKey | ? | yes | 1 | M+A | Recipes, ingredients, nutrition data and cooking instructions. |
| M-3007 | Rustybeer | none | yes | no | 1 | M | Beer brewing tools |
| M-0845 | Spoonacular | apiKey | ? | unknown | 2 | M+A | Recipes, Food Products, and Meal Planning. |
| M-3006 | Spoonacular | apiKey | yes | no | 2 | M+A | Recipes, Food Products, and Meal Planning |
| M-0611 | Status Pizza | ? | ? | ? | 2 | M | Pizza for every HTTP Status. |
| M-2044 | Status Pizza | none | yes | no | 2 | M | Pizza for every HTTP Status |
| M-3005 | Systembolaget | apiKey | yes | no | 1 | M+A | Govornment owned liqour store in Sweden |
| M-0816 | TacoFancy | ? | ? | ? | 2 | M | Community-driven taco database. |
| M-3004 | TacoFancy | none | no | no | 2 | M | Community-driven taco database |
| M-0812 | Tasty | apiKey | ? | unknown | 2 | M+A | API to query data about recipe, plan, ingredients. |
| M-3003 | Tasty | apiKey | yes | no | 2 | M+A | API to query data about recipe, plan, ingredients |
| M-0798 | The Report of the Week | ? | ? | ? | 2 | M | Food &amp; Drink Reviews. |
| M-3002 | The Report of the Week | none | yes | no | 2 | M | Food &amp; Drink Reviews |
| M-0795 | TheCocktailDB | apiKey | ? | yes | 2 | M+A | Cocktail Recipes. |
| M-3001 | TheCocktailDB | apiKey | yes | yes | 2 | M+A | Cocktail Recipes |
| M-0794 | TheMealDB | apiKey | ? | yes | 2 | M+A | Meal Recipes. |
| M-3000 | TheMealDB | apiKey | yes | yes | 2 | M+A | Meal Recipes |
| M-0713 | Untappd | OAuth | ? | unknown | 2 | M+A | Social beer sharing. |
| M-2999 | Untappd | OAuth | yes | no | 2 | M+A | Social beer sharing |
| M-0662 | What&#x27;s on the menu? | apiKey | ? | unknown | 2 | M+A | NYPL human-transcribed historical menu collection. |
| M-2998 | What&#x27;s on the menu? | apiKey | no | no | 2 | M+A | NYPL human-transcribed historical menu collection |
| M-0658 | WhiskyHunter | ? | ? | ? | 2 | M | Past online whisky auctions statistical data. |
| M-2997 | WhiskyHunter | none | yes | no | 2 | M | Past online whisky auctions statistical data |
| M-0201 | Your Move - Nutrition API | apiKey | ? | yes | 1 | M+A | A complete nutrition API. Search foods, get nutrition facts and values. Generate meal plans and loo… |
| M-0637 | Zestful | apiKey | ? | yes | 2 | M+A | Parse recipe ingredients. |
| M-2996 | Zestful | apiKey | yes | yes | 2 | M+A | Parse recipe ingredients |

### 3.x Games & Comics — 202 entri (no-auth 73, HTTPS-yes 106, auth-? 60)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-2995 | Age of Empires II | none | yes | no | 1 | M | Get information about Age of Empires II resources |
| M-2994 | AmiiboAPI | none | yes | yes | 1 | M | Nintendo Amiibo Information |
| M-2993 | Animal Crossing: New Horizons | none | yes | no | 1 | M | API for critters, fossils, art, music, furniture and villagers |
| M-0574 | Atlas Academy | ? | ? | ? | 2 | M | API for Fate/Grand Order game data. |
| M-2043 | Atlas Academy | none | yes | no | 2 | M | API for Fate/Grand Order game data |
| M-1646 | Autochess VNG | ? | ? | ? | 2 | M | Rest Api for Autochess VNG. |
| M-2992 | Autochess VNG | none | yes | yes | 2 | M | Rest Api for Autochess VNG |
| M-1632 | Barter.VG | ? | ? | ? | 2 | M | Provides information about Game, DLC, Bundles, Giveaways, Trading. |
| M-2991 | Barter.VG | none | yes | yes | 2 | M | Provides information about Game, DLC, Bundles, Giveaways, Trading |
| M-1631 | Battle.net | OAuth | ? | yes | 2 | M+A | Diablo III, Hearthstone, StarCraft II and World of Warcraft game data APIs. |
| M-2990 | Battle.net | OAuth | yes | yes | 2 | M+A | Diablo III, Hearthstone, StarCraft II and World of Warcraft game data APIs |
| M-0597 | Blue Archive | ? | ? | ? | 2 | M | Provides Blue Archive characters information. |
| M-2042 | Blue Archive | none | yes | yes | 2 | M | Provides Blue Archive characters information |
| M-1604 | Board Game Geek | ? | ? | ? | 2 | M | Board games, RPG and videogames. |
| M-2989 | Board Game Geek | none | yes | no | 2 | M | Board games, RPG and videogames |
| M-1597 | Brawl Stars | apiKey | ? | unknown | 2 | M+A | Brawl Stars Game Information. |
| M-2988 | Brawl Stars | apiKey | yes | no | 2 | M+A | Brawl Stars Game Information |
| M-2987 | Bugsnax | none | yes | yes | 1 | M | Get information about Bugsnax |
| M-0469 | Call of Duty | ? | ? | ? | 2 | M | Unofficial wrapper for the Call of Duty API with multi-language support. |
| M-1955 | Call of Duty | none | yes | no | 2 | M | Unofficial wrapper for the Call of Duty API with multi-language support. |
| M-1568 | CheapShark | ? | ? | ? | 2 | M | Steam/PC Game Prices and Deals. |
| M-2986 | CheapShark | none | yes | yes | 2 | M | Steam/PC Game Prices and Deals |
| M-1567 | Chess.com | ? | ? | ? | 2 | M | Chess.com read-only REST API. |
| M-2985 | Chess.com | none | yes | no | 2 | M | Chess.com read-only REST API |
| M-2984 | Chuck Norris Database | none | no | no | 1 | M | Jokes |
| M-1549 | Clash of Clans | apiKey | ? | unknown | 2 | M+A | Clash of Clans Game Information. |
| M-2983 | Clash of Clans | apiKey | yes | no | 2 | M+A | Clash of Clans Game Information |
| M-1548 | Clash Royale | apiKey | ? | unknown | 2 | M+A | Clash Royale Game Information. |
| M-2982 | Clash Royale | apiKey | yes | no | 2 | M+A | Clash Royale Game Information |
| M-1509 | Comic Vine | ? | ? | ? | 2 | M | Comics. |
| M-2981 | Comic Vine | none | yes | no | 2 | M | Comics |
| M-1485 | Crafatar | ? | ? | ? | 2 | M | API for Minecraft skins and faces. |
| M-2980 | Crafatar | none | yes | yes | 2 | M | API for Minecraft skins and faces |
| M-1482 | Cross Universe | ? | ? | ? | 2 | M | Cross Universe Card Data. |
| M-2979 | Cross Universe | none | yes | yes | 2 | M | Cross Universe Card Data |
| M-0620 | CSGO | ? | ? | ? | 2 | M | An unofficial JSON API for Counter-Strike: Global Offensive. |
| M-2041 | CSGO | none | yes | no | 2 | M | An unofficial JSON API for Counter-Strike: Global Offensive |
| M-0503 | Deck of Cards | ? | ? | ? | 2 | M | Deck of Cards. |
| M-2978 | Deck of Cards | none | yes | no | 2 | M | Deck of Cards |
| M-1457 | Destiny The Game | apiKey | ? | unknown | 2 | M+A | Bungie Platform API. |
| M-2977 | Destiny The Game | apiKey | yes | no | 2 | M+A | Bungie Platform API |
| M-1449 | Digimon Information | ? | ? | ? | 2 | M | Provides information about digimon creatures. |
| M-2976 | Digimon Information | none | yes | no | 2 | M | Provides information about digimon creatures |
| M-1448 | Digimon TCG | ? | ? | ? | 2 | M | Search for Digimon cards in digimoncard.io. |
| M-2975 | Digimon TCG | none | yes | no | 2 | M | Search for Digimon cards in digimoncard.io |
| M-1443 | Disney | ? | ? | ? | 2 | M | Information of Disney characters. |
| M-2974 | Disney | none | yes | yes | 2 | M | Information of Disney characters |
| M-1436 | Dota 2 | apiKey | ? | unknown | 2 | M+A | Provides information about Player stats, Match stats, Rankings for Dota 2. |
| M-2973 | Dota 2 | apiKey | yes | no | 2 | M+A | Provides information about Player stats, Match stats, Rankings for Dota 2 |
| M-1430 | Dungeons and Dragons | ? | ? | ? | 2 | M | Reference for 5th edition spells, classes, monsters, and more. |
| M-2972 | Dungeons and Dragons | none | yes | no | 2 | M | Reference for 5th edition spells, classes, monsters, and more |
| M-1429 | Dungeons and Dragons (Alternate) | ? | ? | ? | 2 | M | Includes all monsters and spells from the SRD (System Reference Document) as well as a search API. |
| M-2971 | Dungeons and Dragons (Alternate) | none | yes | yes | 2 | M | Includes all monsters and spells from the SRD (System Reference Document) as well as a search API |
| M-0327 | Eight Ball | ? | ? | ? | 2 | M | Fortune-telling API with random, sentiment-biased, and multi-language responses. |
| M-1825 | Eight Ball | none | yes | yes | 2 | M | Fortune-telling API with random, sentiment-biased, and multi-language responses |
| M-2970 | Eve Online | OAuth | yes | no | 1 | M+A | Third-Party Developer Documentation |
| M-1393 | FFXIV Collect | ? | ? | ? | 2 | M | Final Fantasy XIV data on collectables. |
| M-2969 | FFXIV Collect | none | yes | yes | 2 | M | Final Fantasy XIV data on collectables |
| M-2968 | FIFA Ultimate Team | none | yes | no | 1 | M | FIFA Ultimate Team items API |
| M-1390 | Final Fantasy XIV | ? | ? | ? | 2 | M | Final Fantasy XIV Game data API. |
| M-2967 | Final Fantasy XIV | none | yes | yes | 2 | M | Final Fantasy XIV Game data API |
| M-2966 | Fortnite | apiKey | yes | no | 1 | M+A | Fortnite Stats |
| M-2965 | Forza | none | yes | no | 1 | M | Show random image of car from Forza |
| M-1366 | FreeToGame | ? | ? | ? | 2 | M | Free-To-Play Games Database. |
| M-2964 | FreeToGame | none | yes | yes | 2 | M | Free-To-Play Games Database |
| M-2963 | Fun Facts | none | yes | yes | 1 | M | Random Fun Facts |
| M-1361 | FunTranslations | ? | ? | ? | 2 | M | Translate Text into funny languages. |
| M-2962 | FunTranslations | none | yes | yes | 2 | M | Translate Text into funny languages |
| M-0310 | Game Brain | apiKey | ? | yes | 2 | M+A | Search and discover video games with AI. |
| M-1824 | Game Brain | apiKey | yes | yes | 2 | M+A | Search and discover video games with AI |
| M-1358 | GamerPower | ? | ? | ? | 2 | M | Game Giveaways Tracker. |
| M-2961 | GamerPower | none | yes | yes | 2 | M | Game Giveaways Tracker |
| M-2960 | GDBrowser | none | yes | no | 1 | M | Easy way to use the Geometry Dash Servers |
| M-1353 | Geek-Jokes | ? | ? | ? | 2 | M | Fetch a random geeky/programming related joke for use in all sorts of applications. |
| M-2959 | Geek-Jokes | none | yes | yes | 2 | M | Fetch a random geeky/programming related joke for use in all sorts of applications |
| M-1347 | Genshin Impact | ? | ? | ? | 2 | M | Genshin Impact game data. |
| M-2958 | Genshin Impact | none | yes | yes | 2 | M | Genshin Impact game data |
| M-1332 | Giant Bomb | apiKey | ? | unknown | 2 | M+A | Video Games. |
| M-2957 | Giant Bomb | apiKey | yes | no | 2 | M+A | Video Games |
| M-1304 | GraphQL Pokemon | ? | ? | ? | 2 | M | GraphQL powered Pokemon API. Supports generations 1 through 8. |
| M-2956 | GraphQL Pokemon | none | yes | yes | 2 | M | GraphQL powered Pokemon API. Supports generations 1 through 8 |
| M-1300 | Guild Wars 2 | apiKey | ? | unknown | 2 | M+A | Guild Wars 2 Game Information. |
| M-2955 | Guild Wars 2 | apiKey | yes | no | 2 | M+A | Guild Wars 2 Game Information |
| M-2954 | GW2Spidy | none | yes | no | 1 | M | GW2Spidy API, Items data on the Guild Wars 2 Trade Market |
| M-1294 | Halo | apiKey | ? | unknown | 2 | M+A | Halo 5 and Halo Wars 2 Information. |
| M-2953 | Halo | apiKey | yes | no | 2 | M+A | Halo 5 and Halo Wars 2 Information |
| M-2952 | Hearthstone | X-Mashape-Key | yes | no | 1 | M+A | Hearthstone Cards Information |
| M-1272 | Humble Bundle | apiKey | ? | unknown | 2 | M+A | Humble Bundle&#x27;s current bundles. |
| M-2951 | Humble Bundle | apiKey | yes | no | 2 | M+A | Humble Bundle&#x27;s current bundles |
| M-1271 | Humor | apiKey | ? | unknown | 2 | M+A | Humor, Jokes, and Memes. |
| M-2950 | Humor | apiKey | yes | no | 2 | M+A | Humor, Jokes, and Memes |
| M-1268 | Hypixel | apiKey | ? | unknown | 2 | M+A | Hypixel player stats. |
| M-2949 | Hypixel | apiKey | yes | no | 2 | M+A | Hypixel player stats |
| M-1267 | Hyrule Compendium | ? | ? | ? | 2 | M | Data on all interactive items from The Legend of Zelda: BOTW. |
| M-2948 | Hyrule Compendium | none | yes | no | 2 | M | Data on all interactive items from The Legend of Zelda: BOTW |
| M-2947 | Hytale | none | yes | no | 1 | M | Hytale blog posts and jobs |
| M-1708 | iGaming Tools | API Key | yes | no | 1 | M+A | REST API for structured iGaming data. Providers and their full catalogues, individual titles with m… |
| M-1255 | IGDB.com | apiKey | ? | unknown | 2 | M+A | Video Game Database. |
| M-2946 | IGDB.com | apiKey | yes | no | 2 | M+A | Video Game Database |
| M-0561 | Italian Jokes | ? | ? | ? | 2 | M | JSON API for getting jokes about Italians. |
| M-2040 | Italian Jokes | none | yes | no | 2 | M | JSON API for getting jokes about Italians |
| M-1207 | JokeAPI | ? | ? | ? | 4 | M | Programming, Miscellaneous and Dark Jokes. |
| M-2945 | JokeAPI | none | yes | yes | 4 | M | Programming, Miscellaneous and Dark Jokes |
| M-1206 | Jokes One | apiKey | ? | yes | 2 | M+A | Joke of the day and large category of jokes accessible via REST API. |
| M-2944 | Jokes One | apiKey | yes | yes | 2 | M+A | Joke of the day and large category of jokes accessible via REST API |
| M-2943 | Jservice | none | no | no | 1 | M | Jeopardy Question Database |
| M-0012 | KrakenKeys API - Free Steam game price comparison API | apiKey | ? | no | 1 | M+A | Free Steam game price comparison API, comparing prices from over 25 stores. |
| M-1172 | Lichess | OAuth | ? | unknown | 2 | M+A | Access to all data of users, games, puzzles and etc on Lichess. |
| M-2942 | Lichess | OAuth | yes | no | 2 | M+A | Access to all data of users, games, puzzles and etc on Lichess |
| M-1158 | Magic The Gathering | ? | ? | ? | 2 | M | Magic The Gathering Game Information. |
| M-2941 | Magic The Gathering | none | no | no | 2 | M | Magic The Gathering Game Information |
| M-2940 | Mario Kart Tour | OAuth | yes | no | 1 | M+A | API for Drivers, Karts, Gliders and Courses |
| M-2939 | Marvel | apiKey | yes | no | 1 | M+A | Marvel Comics |
| M-1117 | Minecraft Server Status | ? | ? | ? | 2 | M | API to get Information about a Minecraft Server. |
| M-2938 | Minecraft Server Status | none | yes | no | 2 | M | API to get Information about a Minecraft Server |
| M-0230 | Minecraft ServerHub | ? | ? | ? | 2 | M | Minecraft server status, player counts, MOTD, and live status badges. |
| M-1794 | Minecraft ServerHub | none | yes | yes | 2 | M | Minecraft server status, player counts, MOTD, and live status badges |
| M-1114 | MMO Games | ? | ? | ? | 2 | M | MMO Games Database, News and Giveaways. |
| M-2937 | MMO Games | none | yes | no | 2 | M | MMO Games Database, News and Giveaways |
| M-1112 | mod.io | apiKey | ? | unknown | 2 | M+A | Cross Platform Mod API. |
| M-2936 | mod.io | apiKey | yes | no | 2 | M+A | Cross Platform Mod API |
| M-2935 | Mojang | apiKey | yes | no | 1 | M+A | Mojang / Minecraft API |
| M-1109 | Monster Hunter World | ? | ? | ? | 2 | M | Monster Hunter World data. |
| M-2934 | Monster Hunter World | none | yes | yes | 2 | M | Monster Hunter World data |
| M-0615 | moogleAPI | ? | ? | ? | 2 | M | Final Fantasy franchise data. |
| M-2039 | moogleAPI | none | yes | no | 2 | M | Final Fantasy franchise data |
| M-0274 | Multilingual Truth or Dare Game | apiKey | ? | yes | 2 | M+A | Truth or Dare party/date game with multilingual support and random challenges. |
| M-1823 | Multilingual Truth or Dare Game | apiKey | yes | yes | 2 | M+A | Truth or Dare party/date game with multilingual support and random challenges |
| M-0019 | Nookipedia | apiKey | ? | unknown | 1 | M+A | Animal Crossing game data including villagers, items, and events. |
| M-1002 | Open Trivia | ? | ? | ? | 2 | M | Trivia Questions. |
| M-2933 | Open Trivia | none | yes | no | 2 | M | Trivia Questions |
| M-0983 | PandaScore | apiKey | ? | unknown | 2 | M+A | E-sports games and results. |
| M-2932 | PandaScore | apiKey | yes | no | 2 | M+A | E-sports games and results |
| M-0979 | Path of Exile | OAuth | ? | unknown | 2 | M+A | Path of Exile Game Information. |
| M-2931 | Path of Exile | OAuth | yes | no | 2 | M+A | Path of Exile Game Information |
| M-0961 | PlayerDB | ? | ? | ? | 2 | M | Query Minecraft, Steam and XBox Accounts. |
| M-2930 | PlayerDB | none | yes | no | 2 | M | Query Minecraft, Steam and XBox Accounts |
| M-0282 | Poker Odds Equity EV Calculator &amp; Advice | apiKey | ? | yes | 2 | M+A | Poker odds, equity &amp; EV calculator with hand/decision advice. |
| M-1822 | Poker Odds Equity EV Calculator &amp; Advice | apiKey | yes | yes | 2 | M+A | Poker odds, equity &amp; EV calculator with hand/decision advice |
| M-0956 | Pokéapi | ? | ? | ? | 3 | M | Pokémon Information. |
| M-2929 | Pokéapi | none | yes | no | 3 | M | Pokémon Information |
| M-0955 | PokéAPI (GraphQL) | ? | ? | ? | 2 | M | The Unofficial GraphQL for PokeAPI. |
| M-2928 | PokéAPI (GraphQL) | none | yes | yes | 2 | M | The Unofficial GraphQL for PokeAPI |
| M-0954 | Pokémon TCG | ? | ? | ? | 2 | M | Pokémon TCG Information. |
| M-2927 | Pokémon TCG | none | yes | no | 2 | M | Pokémon TCG Information |
| M-0940 | Psychonauts | ? | ? | ? | 2 | M | Psychonauts World Characters Information and PSI Powers. |
| M-2926 | Psychonauts | none | yes | yes | 2 | M | Psychonauts World Characters Information and PSI Powers |
| M-0939 | PUBG | apiKey | ? | yes | 2 | M+A | Access in-game PUBG data. |
| M-2925 | PUBG | apiKey | yes | yes | 2 | M+A | Access in-game PUBG data |
| M-0934 | Puyo Nexus | ? | ? | ? | 2 | M | Puyo Puyo information from Puyo Nexus Wiki. |
| M-2924 | Puyo Nexus | none | yes | yes | 2 | M | Puyo Puyo information from Puyo Nexus Wiki |
| M-0928 | quizapi.io | apiKey | ? | yes | 2 | M+A | Access to various kind of quiz questions. |
| M-2923 | quizapi.io | apiKey | yes | yes | 2 | M+A | Access to various kind of quiz questions |
| M-0129 | QuizBase | apiKey | ? | yes | 1 | M+A | Trivia questions API: 1.1M+ items, full EN + PL parity, OpenAPI 3.1, TypeScript SDK, MCP server. |
| M-0921 | Raider | ? | ? | ? | 2 | M | Provides detailed character and guild rankings for Raiding and Mythic+ content in World of Warcraft. |
| M-2922 | Raider | none | yes | no | 2 | M | Provides detailed character and guild rankings for Raiding and Mythic+ content in World of Warcraft |
| M-0912 | RAWG.io | apiKey | ? | unknown | 2 | M+A | 500,000+ games for 50 platforms including mobiles. |
| M-2921 | RAWG.io | apiKey | yes | no | 2 | M+A | 500,000+ games for 50 platforms including mobiles |
| M-0895 | Rick and Morty | ? | ? | ? | 2 | M | All the Rick and Morty information, including images. |
| M-2920 | Rick and Morty | none | yes | yes | 2 | M | All the Rick and Morty information, including images |
| M-0894 | Riot Games | apiKey | ? | unknown | 2 | M+A | League of Legends, Teamfight Tactics, Legends of Runetera and Valorant information. |
| M-2919 | Riot Games | apiKey | yes | no | 2 | M+A | League of Legends, Teamfight Tactics, Legends of Runetera and Valorant information |
| M-2918 | RPS 101 | none | yes | yes | 1 | M | Rock, Paper, Scissors with 101 objects |
| M-0890 | RuneScape | ? | ? | ? | 2 | M | RuneScape and OSRS RPGs information. |
| M-2917 | RuneScape | none | yes | no | 2 | M | RuneScape and OSRS RPGs information |
| M-0886 | Sakura CardCaptor | ? | ? | ? | 2 | M | Sakura CardCaptor Cards Information. |
| M-2916 | Sakura CardCaptor | none | yes | no | 2 | M | Sakura CardCaptor Cards Information |
| M-0876 | Scryfall | ? | ? | ? | 2 | M | Magic: The Gathering database. |
| M-2915 | Scryfall | none | yes | yes | 2 | M | Magic: The Gathering database |
| M-0039 | slot.report | ? | ? | ? | 1 | M | Online slot machine data: RTP, volatility, max win and features for 6,000+ games. |
| M-0847 | SpaceTradersAPI | OAuth | ? | yes | 2 | M+A | A playable inter-galactic space trading MMOAPI. |
| M-2914 | SpaceTradersAPI | OAuth | yes | yes | 2 | M+A | A playable inter-galactic space trading MMOAPI |
| M-0833 | Steam | ? | ? | ? | 3 | M | Internal Steam Web API documentation. |
| M-0834 | Steam | apiKey | ? | no | 3 | M+A | Steam Web API documentation. |
| M-2913 | Steam | none | yes | no | 3 | M | Internal Steam Web API documentation |
| M-2912 | SuperHeroes | apiKey | yes | no | 1 | M+A | All SuperHeroes and Villains data from all universes under a single API |
| M-0186 | TCGApi | apiKey | ? | no | 1 | M+A | Trading card game prices and historical data across 89+ games. |
| M-2911 | TCGdex | none | yes | yes | 1 | M | Multi languages Pokémon TCG Information |
| M-0811 | Tebex | X-Mashape-Key | ? | no | 2 | M+A | Tebex API for information about game purchases. |
| M-2910 | Tebex | X-Mashape-Key | yes | no | 2 | M+A | Tebex API for information about game purchases |
| M-0807 | TETR.IO | ? | ? | ? | 2 | M | TETR.IO Tetra Channel API. |
| M-2909 | TETR.IO | none | yes | no | 2 | M | TETR.IO Tetra Channel API |
| M-2908 | Tronald Dump | none | yes | no | 1 | M | The dumbest things Donald Trump has ever said |
| M-0719 | Universalis | ? | ? | ? | 2 | M | Final Fantasy XIV market board data. |
| M-2907 | Universalis | none | yes | yes | 2 | M | Final Fantasy XIV market board data |
| M-0694 | Valorant (non-official) | ? | ? | ? | 2 | M | An extensive API containing data of most Valorant in-game items, assets and more. |
| M-2906 | Valorant (non-official) | none | yes | no | 2 | M | An extensive API containing data of most Valorant in-game items, assets and more |
| M-0625 | Warface (non-official) | ? | ? | ? | 2 | M | Official API proxy with better data structure and more features. |
| M-2905 | Warface (non-official) | none | yes | no | 2 | M | Official API proxy with better data structure and more features |
| M-0677 | Wargaming.net | apiKey | ? | no | 2 | M+A | Wargaming.net info and stats. |
| M-2904 | Wargaming.net | apiKey | yes | no | 2 | M+A | Wargaming.net info and stats |
| M-0659 | When is next MCU film | ? | ? | ? | 2 | M | Upcoming MCU film information. |
| M-2903 | When is next MCU film | none | yes | no | 2 | M | Upcoming MCU film information |
| M-0064 | Wordle Hints Today Api | ? | ? | ? | 1 | M | Returns the most recent NYT Wordle answer in a single clean JSON object. Ideal for daily widgets an… |
| M-0338 | Wynncraft | ? | ? | ? | 2 | M | Wynncraft Information. |
| M-1818 | Wynncraft | none | yes | no | 2 | M | Wynncraft Information |
| M-0646 | xkcd | ? | ? | ? | 2 | M | Retrieve xkcd comics as JSON. |
| M-2902 | xkcd | none | yes | no | 2 | M | Retrieve xkcd comics as JSON |
| M-0640 | Yu-Gi-Oh! | ? | ? | ? | 2 | M | Yu-Gi-Oh! TCG Information. |
| M-2901 | Yu-Gi-Oh! | none | yes | no | 2 | M | Yu-Gi-Oh! TCG Information |
| M-0605 | Zelda | ? | ? | ? | 2 | M | The Legend of Zelda franchise data. |
| M-2038 | Zelda | none | yes | no | 2 | M | The Legend of Zelda franchise data |

### 3.x Geocoding — 194 entri (no-auth 45, HTTPS-yes 94, auth-? 44)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1696 | Abstract IP Geolocation | apiKey | ? | yes | 2 | M+A | City, region, and country for any IP. 100 free requests on signup. |
| M-2900 | Abstract IP Geolocation | apiKey | yes | yes | 2 | M+A | Geolocate website visitors from their IPs |
| M-1689 | Actinia Grass GIS | apiKey | ? | unknown | 2 | M+A | Actinia is an open source REST API for geographical data that uses GRASS GIS. |
| M-2899 | Actinia Grass GIS | apiKey | yes | no | 2 | M+A | Actinia is an open source REST API for geographical data that uses GRASS GIS |
| M-1688 | administrative-divisons-db | ? | ? | ? | 2 | M | Get all administrative divisions of a country. |
| M-2898 | administrative-divisons-db | none | yes | yes | 2 | M | Get all administrative divisions of a country |
| M-1687 | adresse.data.gouv.fr | ? | ? | ? | 2 | M | Address database of France, geocoding and reverse. |
| M-2897 | adresse.data.gouv.fr | none | yes | no | 2 | M | Address database of France, geocoding and reverse |
| M-2896 | Airtel IP | none | yes | no | 1 | M | IP Geolocation API. Collecting data from multiple sources |
| M-0630 | Apiip | apiKey | ? | yes | 2 | M+A | Get location information by IP address. |
| M-2895 | Apiip | apiKey | yes | yes | 2 | M+A | Get location information by IP address |
| M-2894 | apilayer ipstack | apiKey | yes | no | 1 | M+A | Locate and identify website visitors by IP address |
| M-2037 | APlace.io | apiKey | yes | yes | 1 | M+A | Address autocomplete and reverse geocoding API |
| M-2893 | Battuta | apiKey | no | no | 1 | M+A | A (country/region/city) in-cascade location API |
| M-2892 | BigDataCloud | apiKey | yes | no | 1 | M+A | Provides fast and accurate IP geolocation APIs along with security checks and confidence area |
| M-0549 | BigDataCloud&#x27;s Free API | ? | ? | ? | 2 | M | Get free client-side reverse geocoding API and Client Info API. No account creation and API key req… |
| M-2032 | BigDataCloud&#x27;s Free API | none | yes | yes | 2 | M | Get free client-side reverse geocoding API and Client Info API. No account creation and API key req… |
| M-0548 | BigDataCloud&#x27;s IP Geolocation API | apiKey | ? | yes | 2 | M+A | Provides fast and accurate IP geolocation APIs along with security checks and confidence area. |
| M-2036 | BigDataCloud&#x27;s IP Geolocation API | apiKey | yes | yes | 2 | M+A | Provides fast and accurate IP geolocation APIs along with security checks and confidence area. |
| M-0547 | BigDataCloud&#x27;s Network Engineering API | apiKey | ? | yes | 2 | M+A | Get detailed ASN and Network lookup of an IP address. |
| M-2033 | BigDataCloud&#x27;s Network Engineering API | apiKey | yes | yes | 2 | M+A | Get detailed ASN and Network lookup of an IP address. |
| M-0546 | BigDataCloud&#x27;s Phone and Email Verification API | apiKey | ? | yes | 2 | M+A | Syntax and Format Validation of Phone Number and Email address. |
| M-2034 | BigDataCloud&#x27;s Phone and Email Verification API | apiKey | yes | yes | 2 | M+A | Syntax and Format Validation of Phone Number and Email address. |
| M-0545 | BigDataCloud&#x27;s Reverse Geocoding API | apiKey | ? | yes | 2 | M+A | Get rich locality information from the geographical coordinates. |
| M-2035 | BigDataCloud&#x27;s Reverse Geocoding API | apiKey | yes | yes | 2 | M+A | Get rich locality information from the geographical coordinates. |
| M-1620 | Bing Maps | apiKey | ? | unknown | 2 | M+A | Create/customize digital maps based on Bing Maps data. |
| M-2891 | Bing Maps | apiKey | yes | no | 2 | M+A | Create/customize digital maps based on Bing Maps data |
| M-1605 | bng2latlong | ? | ? | ? | 2 | M | Convert British OSGB36 easting and northing (British National Grid) to WGS84 latitude and longitude. |
| M-2890 | bng2latlong | none | yes | yes | 2 | M | Convert British OSGB36 easting and northing (British National Grid) to WGS84 latitude and longitude |
| M-1580 | Cartes.io | ? | ? | ? | 2 | M | Create maps and markers for anything. |
| M-2889 | Cartes.io | none | yes | no | 2 | M | Create maps and markers for anything |
| M-1572 | Cep.la | ? | ? | ? | 2 | M | Brazil RESTful API to find information about streets, zip codes, neighborhoods, cities and states. |
| M-2888 | Cep.la | none | no | no | 2 | M | Brazil RESTful API to find information about streets, zip codes, neighborhoods, cities and states |
| M-1551 | CitySDK | ? | ? | ? | 2 | M | Open APIs for select European cities. |
| M-2887 | CitySDK | none | yes | no | 2 | M | Open APIs for select European cities |
| M-1498 | Country | ? | ? | ? | 2 | M | Get your visitor&#x27;s country from their IP. |
| M-2886 | Country | none | yes | yes | 2 | M | Get your visitor&#x27;s country from their IP |
| M-1497 | CountryStateCity | apiKey | ? | yes | 2 | M+A | World countries, states, regions, provinces, cities &amp; towns in JSON, SQL, XML, YAML, &amp; CSV … |
| M-2885 | CountryStateCity | apiKey | yes | yes | 2 | M+A | World countries, states, regions, provinces, cities &amp; towns in JSON, SQL, XML, YAML, &amp; CSV … |
| M-1431 | Ducks Unlimited | ? | ? | ? | 2 | M | API explorer that gives a query URL with a JSON response of locations and cities. |
| M-2884 | Ducks Unlimited | none | yes | no | 2 | M | API explorer that gives a query URL with a JSON response of locations and cities |
| M-1369 | FreeGeoIP | ? | ? | ? | 2 | M | Free geo ip information, no registration required. 15k/hour rate limit. |
| M-2883 | FreeGeoIP | none | yes | yes | 2 | M | Free geo ip information, no registration required. 15k/hour rate limit |
| M-1346 | GeoApi | ? | ? | ? | 2 | M | French geographical data. |
| M-2882 | GeoApi | none | yes | no | 2 | M | French geographical data |
| M-1345 | Geoapify | apiKey | ? | yes | 2 | M+A | Forward and reverse geocoding, address autocomplete. |
| M-2881 | Geoapify | apiKey | yes | yes | 2 | M+A | Forward and reverse geocoding, address autocomplete |
| M-1344 | Geocod.io | apiKey | ? | unknown | 2 | M+A | Address geocoding / reverse geocoding in bulk. |
| M-2880 | Geocod.io | apiKey | yes | no | 2 | M+A | Address geocoding / reverse geocoding in bulk |
| M-1343 | Geocode.xyz | ? | ? | ? | 2 | M | Provides worldwide forward/reverse geocoding, batch geocoding and geoparsing. |
| M-2879 | Geocode.xyz | none | yes | no | 2 | M | Provides worldwide forward/reverse geocoding, batch geocoding and geoparsing |
| M-1342 | Geocodify.com | apiKey | ? | yes | 2 | M+A | Worldwide geocoding, geoparsing and autocomplete for addresses. |
| M-2878 | Geocodify.com | apiKey | yes | yes | 2 | M+A | Worldwide geocoding, geoparsing and autocomplete for addresses |
| M-2877 | Geodata.gov.gr | none | yes | no | 1 | M | Open geospatial data and API service for Greece |
| M-1341 | GeoDataSource | apiKey | ? | unknown | 2 | M+A | Geocoding of city name by using latitude and longitude coordinates. |
| M-2876 | GeoDataSource | apiKey | yes | no | 2 | M+A | Geocoding of city name by using latitude and longitude coordinates |
| M-2875 | GeoDB Cities | apiKey | yes | no | 1 | M+A | Get global city, region, and country data |
| M-0306 | GeoDescription | ? | ? | ? | 2 | M | Reverse geocoding - Converting geographic coordinates to address-like location description. |
| M-1793 | GeoDescription | none | yes | no | 2 | M | Reverse geocoding - Converting geographic coordinates to address-like location description |
| M-1340 | GeographQL | ? | ? | ? | 2 | M | A Country, State, and City GraphQL API. |
| M-2874 | GeographQL | none | yes | yes | 2 | M | A Country, State, and City GraphQL API |
| M-1339 | GeoJS | ? | ? | ? | 2 | M | IP geolocation with ChatOps integration. |
| M-2873 | GeoJS | none | yes | yes | 2 | M | IP geolocation with ChatOps integration |
| M-1338 | Geokeo | ? | ? | ? | 2 | M | Geokeo geocoding service- with 2500 free api requests daily. |
| M-2872 | Geokeo | none | yes | yes | 2 | M | Geokeo geocoding service- with 2500 free api requests daily |
| M-0409 | Geolocated | apiKey | ? | yes | 2 | M+A | Free IP Geolocation API with multi-continent servers, and 60000 free requests/month. |
| M-1915 | Geolocated | apiKey | yes | yes | 2 | M+A | Free IP Geolocation API with multi-continent servers, and 60000 free requests/month |
| M-0128 | Geomelon | ? | ? | ? | 1 | M | A read-only geographic data API covering cities, countries, regions, and languages with multilingua… |
| M-1337 | GeoNames | ? | ? | ? | 2 | M | Place names and other geographical data. |
| M-2871 | GeoNames | none | no | no | 2 | M | Place names and other geographical data |
| M-1336 | geoPlugin | ? | ? | ? | 2 | M | IP geolocation and currency conversion. |
| M-2870 | geoPlugin | none | yes | yes | 2 | M | IP geolocation and currency conversion |
| M-1317 | Google Earth Engine | apiKey | ? | unknown | 2 | M+A | A cloud-based platform for planetary-scale environmental data analysis. |
| M-2869 | Google Earth Engine | apiKey | yes | no | 2 | M+A | A cloud-based platform for planetary-scale environmental data analysis |
| M-1313 | Google Maps | apiKey | ? | unknown | 2 | M+A | Create/customize digital maps based on Google Maps data. |
| M-2868 | Google Maps | apiKey | yes | no | 2 | M+A | Create/customize digital maps based on Google Maps data |
| M-1306 | Graph Countries | ? | ? | ? | 2 | M | Country-related data like currencies, languages, flags, regions+subregions and bordering countries. |
| M-2867 | Graph Countries | none | yes | no | 2 | M | Country-related data like currencies, languages, flags, regions+subregions and bordering countries |
| M-0114 | HackMyIP | ? | ? | ? | 1 | M | IP geolocation and ASN lookup with privacy/VPN scoring, no API key required. |
| M-1285 | HelloSalut | ? | ? | ? | 2 | M | Get hello translation following user language. |
| M-2866 | HelloSalut | none | yes | no | 2 | M | Get hello translation following user language |
| M-1284 | HERE Maps | apiKey | ? | unknown | 2 | M+A | Create/customize digital maps based on HERE Maps data. |
| M-2865 | HERE Maps | apiKey | yes | no | 2 | M+A | Create/customize digital maps based on HERE Maps data |
| M-2864 | Hirak IP to Country | apiKey | yes | no | 1 | M+A | Ip to location with country code, currency code &amp; currency name, fast response, unlimited reque… |
| M-2863 | Hong Kong GeoData Store | none | yes | no | 1 | M | API for accessing geo-data of Hong Kong |
| M-1266 | IBGE | ? | ? | ? | 2 | M | Aggregate services of IBGE (Brazilian Institute of Geography and Statistics). |
| M-2862 | IBGE | none | yes | no | 2 | M | Aggregate services of IBGE (Brazilian Institute of Geography and Statistics) |
| M-1233 | IP 2 Country | ? | ? | ? | 2 | M | Map an IP to a country. |
| M-2861 | IP 2 Country | none | yes | no | 2 | M | Map an IP to a country |
| M-1232 | IP Address Details | ? | ? | ? | 2 | M | Find geolocation with ip address. |
| M-2860 | IP Address Details | none | yes | no | 2 | M | Find geolocation with ip address |
| M-1711 | IP Geolocation API by IPWhois.io | None, API Key | yes | yes | 1 | M+A | IPWhois.io is a REST API for retrieving detailed information about IPv4 and IPv6 addresses. |
| M-2859 | IP Vigilante | none | yes | no | 1 | M | Free IP Geolocation API |
| M-1231 | ip-api | ? | ? | ? | 2 | M | Find location with IP address or domain. |
| M-2858 | ip-api | none | no | no | 2 | M | Find location with IP address or domain |
| M-0176 | ip.app | ? | ? | ? | 1 | M | IP, ASN, geolocation, timezone, security, user-agent in plain text, JSON or HTTP headers. |
| M-1230 | IP2Location | apiKey | ? | unknown | 2 | M+A | IP geolocation web service to get more than 55 parameters. |
| M-2857 | IP2Location | apiKey | yes | no | 2 | M+A | IP geolocation web service to get more than 55 parameters |
| M-0533 | IP2Location.io | apiKey | ? | unknown | 2 | M+A | Bundle of Free IP geolocation and WHOIS API. |
| M-2031 | IP2Location.io | apiKey | yes | no | 2 | M+A | Bundle of Free IP geolocation and WHOIS API |
| M-1229 | IP2Proxy | apiKey | ? | unknown | 2 | M+A | Detect proxy and VPN using IP address. |
| M-2856 | IP2Proxy | apiKey | yes | no | 2 | M+A | Detect proxy and VPN using IP address |
| M-1227 | ipapi.co | ? | ? | ? | 2 | M | Find IP address location information. |
| M-2855 | ipapi.co | none | yes | yes | 2 | M | Find IP address location information |
| M-2854 | ipapi.com | apiKey | yes | no | 1 | M+A | Real-time Geolocation &amp; Reverse IP Lookup REST API |
| M-1225 | IPGEO | ? | ? | ? | 2 | M | Unlimited free IP Address API with useful information. |
| M-2853 | IPGEO | none | yes | no | 2 | M | Unlimited free IP Address API with useful information |
| M-1224 | IPGeolocation | apiKey | ? | yes | 2 | M+A | Accurate IP geolocation, basic ASN, time zones and user-agent parsing. Free plan: 1,000 API credits… |
| M-2852 | ipgeolocation | apiKey | yes | yes | 2 | M+A | IP Geolocation AP with free plan 30k requests per month |
| M-1221 | IPInfoDB | apiKey | ? | unknown | 2 | M+A | Free Geolocation tools and APIs for country, region, city and time zone lookup by IP address. |
| M-2851 | IPInfoDB | apiKey | yes | no | 2 | M+A | Free Geolocation tools and APIs for country, region, city and time zone lookup by IP address |
| M-2130 | ipstack | apiKey | yes | no | 1 | M+A | Locate and identify website visitors by IP address |
| M-1717 | IPWho | apiKey | yes | yes | 1 | M+A | Production grade IP intelligence at non-enterprise prices. |
| M-0252 | IPWho IP Geolocation API | apiKey | ? | yes | 1 | M+A | 2,000 free API calls per day. Production grade IP intelligence at non-enterprise prices. Servers in… |
| M-0237 | IPWhois | apiKey | ? | yes | 1 | M+A | IP geolocation and IP intelligence API providing location, ISP, ASN, and proxy detection data for I… |
| M-1194 | Kakao Maps | apiKey | ? | unknown | 2 | M+A | Kakao Maps provide multiple APIs for Korean maps. |
| M-2850 | Kakao Maps | apiKey | yes | no | 2 | M+A | Kakao Maps provide multiple APIs for Korean maps |
| M-1190 | keycdn IP Location Finder | apiKey | ? | unknown | 2 | M+A | Get the IP geolocation data through the simple REST API. All the responses are JSON encoded. |
| M-2849 | keycdn IP Location Finder | apiKey | yes | no | 2 | M+A | Get the IP geolocation data through the simple REST API. All the responses are JSON encoded |
| M-1167 | LocationIQ | apiKey | ? | yes | 2 | M+A | Provides forward/reverse geocoding and batch geocoding. |
| M-2848 | LocationIQ | apiKey | yes | yes | 2 | M+A | Provides forward/reverse geocoding and batch geocoding |
| M-1165 | Longdo Map | apiKey | ? | yes | 2 | M+A | Interactive map with detailed places and information portal in Thailand. |
| M-2847 | Longdo Map | apiKey | yes | yes | 2 | M+A | Interactive map with detailed places and information portal in Thailand |
| M-0092 | Mapbase | apiKey | ? | yes | 1 | M+A | Location registry API for official locations, zones, hierarchy, and geometry. |
| M-1143 | Mapbox | apiKey | ? | unknown | 2 | M+A | Create/customize beautiful digital maps. |
| M-2846 | Mapbox | apiKey | yes | no | 2 | M+A | Create/customize beautiful digital maps |
| M-1142 | MapQuest | apiKey | ? | no | 2 | M+A | To access tools and resources to map the world. |
| M-2845 | MapQuest | apiKey | yes | no | 2 | M+A | To access tools and resources to map the world |
| M-0341 | Metadapi Zip Code | apiKey | ? | yes | 1 | M+A | Enhanced United States zip code information. Census, IRS, demographics, radius, distances and more. |
| M-1121 | Mexico | ? | ? | ? | 2 | M | Mexico RESTful zip codes API. |
| M-2844 | Mexico | none | yes | no | 2 | M | Mexico RESTful zip codes API |
| M-1073 | Nominatim | ? | ? | ? | 2 | M | Provides worldwide forward / reverse geocoding. |
| M-2843 | Nominatim | none | yes | yes | 2 | M | Provides worldwide forward / reverse geocoding |
| M-1059 | One Map, Singapore | apiKey | ? | unknown | 2 | M+A | Singapore Land Authority REST API services for Singapore addresses. |
| M-2842 | One Map, Singapore | apiKey | yes | no | 2 | M+A | Singapore Land Authority REST API services for Singapore addresses |
| M-1057 | OnWater | ? | ? | ? | 2 | M | Determine if a lat/lon is on water or land. |
| M-2841 | OnWater | none | yes | no | 2 | M | Determine if a lat/lon is on water or land |
| M-1003 | Open Topo Data | ? | ? | ? | 2 | M | Elevation and ocean depth for a latitude and longitude. |
| M-2840 | Open Topo Data | none | yes | no | 2 | M | Elevation and ocean depth for a latitude and longitude |
| M-0997 | OpenCage | apiKey | ? | yes | 2 | M+A | Forward and reverse geocoding using open data. |
| M-2839 | OpenCage | apiKey | yes | yes | 2 | M+A | Forward and reverse geocoding using open data |
| M-0305 | OpenPLZ API | ? | ? | ? | 1 | M | A public street and postal code directory for Austria, Germany, Liechtenstein and Switzerland via a… |
| M-0992 | openrouteservice.org | apiKey | ? | unknown | 2 | M+A | Directions, POIs, isochrones, geocoding (+reverse), elevation, and more. |
| M-2838 | openrouteservice.org | apiKey | yes | no | 2 | M+A | Directions, POIs, isochrones, geocoding (+reverse), elevation, and more |
| M-0989 | OpenStreetMap | OAuth | ? | unknown | 2 | M+A | Navigation, geolocation and geographical data. |
| M-2837 | OpenStreetMap | OAuth | no | no | 2 | M+A | Navigation, geolocation and geographical data |
| M-0969 | Pinball Map | ? | ? | ? | 2 | M | A crowdsourced map of public pinball machines. |
| M-2836 | Pinball Map | none | yes | yes | 2 | M | A crowdsourced map of public pinball machines |
| M-0358 | Pointpin | apiKey | ? | yes | 1 | M+A | Pointpin is a simple yet powerful API designed for high traffic websites to deliver fast and reliab… |
| M-2835 | positionstack | apiKey | yes | no | 1 | M+A | Forward &amp; Reverse Batch Geocoding REST API |
| M-0046 | PostalCodes | ? | ? | ? | 1 | M | Global postal code search, country exports and address validation data. |
| M-0950 | Postali | ? | ? | ? | 2 | M | Mexico Zip Codes API. |
| M-2834 | Postali | none | yes | yes | 2 | M | Mexico Zip Codes API |
| M-2833 | PostcodeData.nl | none | no | no | 1 | M | Provide geolocation data based on postcode for Dutch addresses |
| M-0949 | Postcodes.io | ? | ? | ? | 2 | M | Postcode lookup &amp; Geolocation for the UK. |
| M-2832 | Postcodes.io | none | yes | yes | 2 | M | Postcode lookup &amp; Geolocation for the UK |
| M-0520 | Proweblook IP Checker | apiKey | ? | yes | 2 | M+A | Proweblook lookup &amp; Geolocation. |
| M-2030 | Proweblook IP Checker | apiKey | yes | yes | 2 | M+A | Proweblook lookup &amp; Geolocation |
| M-2831 | Queimadas INPE | none | yes | no | 1 | M | Access to heat focus data (probable wildfire) |
| M-0897 | REST Countries | ? | ? | ? | 2 | M | Get information about countries via a RESTful API. |
| M-2830 | REST Countries | none | yes | yes | 2 | M | Get information about countries via a RESTful API |
| M-2829 | RoadGoat Cities | apiKey | yes | no | 1 | M+A | Cities content &amp; photos API |
| M-0888 | Rwanda Locations | ? | ? | ? | 2 | M | Rwanda Provinces, Districts, Cities, Capital City, Sector, cells, villages and streets. |
| M-2828 | Rwanda Locations | none | yes | no | 2 | M | Rwanda Provinces, Districts, Cities, Capital City, Sector, cells, villages and streets |
| M-0859 | SLF | ? | ? | ? | 2 | M | German city, country, river, database. |
| M-2827 | SLF | none | yes | yes | 2 | M | German city, country, river, database |
| M-2826 | SpotSense | apiKey | yes | no | 1 | M+A | Add location based interactions to your mobile app |
| M-0808 | Telize | apiKey | ? | yes | 2 | M+A | Telize offers location information from any IP address. |
| M-2825 | Telize | apiKey | yes | yes | 2 | M+A | Telize offers location information from any IP address |
| M-0339 | The IP API | apiKey | ? | unknown | 1 | M+A | IP to Location API, with data about country, region, city etc, with free plan allowing 1000 req/day. |
| M-0398 | Timezones Dictionary API | apiKey | ? | yes | 2 | M+A | This API returns a list of all available timezones for your application. |
| M-1914 | Timezones Dictionary API | apiKey | yes | yes | 2 | M+A | This API returns a list of all available timezones for your application |
| M-0777 | TomTom | apiKey | ? | yes | 2 | M+A | Maps, Directions, Places and Traffic APIs. |
| M-2824 | TomTom | apiKey | yes | yes | 2 | M+A | Maps, Directions, Places and Traffic APIs |
| M-0725 | Uebermaps | apiKey | ? | unknown | 2 | M+A | Discover and share maps with friends. |
| M-2823 | Uebermaps | apiKey | yes | no | 2 | M+A | Discover and share maps with friends |
| M-0703 | US ZipCode | apiKey | ? | yes | 2 | M+A | Validate and append data for any US ZipCode. |
| M-2822 | US ZipCode | apiKey | yes | yes | 2 | M+A | Validate and append data for any US ZipCode |
| M-0696 | Utah AGRC | apiKey | ? | unknown | 2 | M+A | Utah Web API for geocoding Utah addresses. |
| M-2821 | Utah AGRC | apiKey | yes | no | 2 | M+A | Utah Web API for geocoding Utah addresses |
| M-0688 | ViaCep | ? | ? | ? | 2 | M | Brazil RESTful zip codes API. |
| M-2820 | ViaCep | none | yes | no | 2 | M | Brazil RESTful zip codes API |
| M-0661 | What3Words | apiKey | ? | unknown | 2 | M+A | Three words as rememberable and unique coordinates worldwide. |
| M-2819 | What3Words | apiKey | yes | no | 2 | M+A | Three words as rememberable and unique coordinates worldwide |
| M-0645 | Yandex.Maps Geocoder | apiKey | ? | unknown | 2 | M+A | Use geocoding to get an object&#x27;s coordinates from its address. |
| M-2818 | Yandex.Maps Geocoder | apiKey | yes | no | 2 | M+A | Use geocoding to get an object&#x27;s coordinates from its address |
| M-0636 | ZipCodeAPI | apiKey | ? | unknown | 2 | M+A | US zip code distance, radius and location API. |
| M-2817 | ZipCodeAPI | apiKey | yes | no | 2 | M+A | US zip code distance, radius and location API |
| M-0573 | Zipcodestack | apiKey | ? | unknown | 2 | M+A | Zip Code API - Free Postal Code Validation. |
| M-2029 | Zipcodestack | apiKey | yes | no | 2 | M+A | Zip Code API - Free Postal Code Validation |
| M-0635 | Zippopotam.us | ? | ? | ? | 2 | M | Get information about place such as country, city, state, etc. |
| M-2816 | Zippopotam.us | none | no | no | 2 | M | Get information about place such as country, city, state, etc |
| M-0634 | Ziptastic | ? | ? | ? | 2 | M | Get the country, state, and city of any US zip-code. |
| M-2815 | Ziptastic | none | yes | no | 2 | M | Get the country, state, and city of any US zip-code |

### 3.x Government — 178 entri (no-auth 69, HTTPS-yes 79, auth-? 66)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0470 | Api Colombia | ? | ? | ? | 2 | M | Community driven API for Colombia Public Data. |
| M-1954 | Api Colombia | none | yes | no | 2 | M | Community driven API for Colombia Public Data |
| M-0208 | Apiverket | apiKey | ? | yes | 1 | M+A | Swedish public data including companies, statistics, weather and transport. |
| M-1634 | Bank Negara Malaysia Open Data | ? | ? | ? | 2 | M | Malaysia Central Bank Open Data. |
| M-2814 | Bank Negara Malaysia Open Data | none | yes | no | 2 | M | Malaysia Central Bank Open Data |
| M-1629 | BCLaws | ? | ? | ? | 2 | M | Access to the laws of British Columbia. |
| M-2813 | BCLaws | none | no | no | 2 | M | Access to the laws of British Columbia |
| M-1596 | Brazil | ? | ? | ? | 2 | M | Community driven API for Brazil Public Data. |
| M-2812 | Brazil | none | yes | yes | 2 | M | Community driven API for Brazil Public Data |
| M-1595 | Brazil Central Bank Open Data | ? | ? | ? | 2 | M | Brazil Central Bank Open Data. |
| M-2811 | Brazil Central Bank Open Data | none | yes | no | 2 | M | Brazil Central Bank Open Data |
| M-0009 | Brazil CNPJ | ? | ? | ? | 1 | M | Query Brazilian companies by CNPJ with full Receita Federal registry data, no key required. |
| M-1594 | Brazil Receita WS | ? | ? | ? | 2 | M | Consult companies by CNPJ for Brazilian companies. |
| M-2810 | Brazil Receita WS | none | yes | no | 2 | M | Consult companies by CNPJ for Brazilian companies |
| M-1593 | Brazilian Chamber of Deputies Open Data | ? | ? | ? | 2 | M | Provides legislative information in Apis XML and JSON, as well as files in various formats. |
| M-2809 | Brazilian Chamber of Deputies Open Data | none | yes | no | 2 | M | Provides legislative information in Apis XML and JSON, as well as files in various formats |
| M-0212 | BuildData | apiKey | ? | unknown | 1 | M+A | Canadian construction and development data from 17 cities. |
| M-1574 | Census.gov | ? | ? | ? | 2 | M | The US Census Bureau provides various APIs and data sets on demographics and businesses. |
| M-2808 | Census.gov | none | yes | no | 2 | M | The US Census Bureau provides various APIs and data sets on demographics and businesses |
| M-1558 | City, Berlin | ? | ? | ? | 2 | M | Berlin(DE) City Open Data. |
| M-2807 | City, Berlin | none | yes | no | 2 | M | Berlin(DE) City Open Data |
| M-1557 | City, Gdańsk | ? | ? | ? | 2 | M | Gdańsk (PL) City Open Data. |
| M-2806 | City, Gdańsk | none | yes | no | 2 | M | Gdańsk (PL) City Open Data |
| M-1556 | City, Gdynia | ? | ? | ? | 2 | M | Gdynia (PL) City Open Data. |
| M-2805 | City, Gdynia | none | no | no | 2 | M | Gdynia (PL) City Open Data |
| M-2804 | City, Helsinki | none | yes | no | 1 | M | Helsinki(FI) City Open Data |
| M-1555 | City, Lviv | ? | ? | ? | 2 | M | Lviv(UA) City Open Data. |
| M-2803 | City, Lviv | none | yes | no | 2 | M | Lviv(UA) City Open Data |
| M-1554 | City, Nantes Open Data | apiKey | ? | unknown | 2 | M+A | Nantes(FR) City Open Data. |
| M-2802 | City, Nantes Open Data | apiKey | yes | no | 2 | M+A | Nantes(FR) City Open Data |
| M-1553 | City, New York Open Data | ? | ? | ? | 2 | M | New York (US) City Open Data. |
| M-2801 | City, New York Open Data | none | yes | no | 2 | M | New York (US) City Open Data |
| M-2800 | City, Prague Open Data | none | no | no | 1 | M | Prague(CZ) City Open Data |
| M-1552 | City, Toronto Open Data | ? | ? | ? | 2 | M | Toronto (CA) City Open Data. |
| M-2799 | City, Toronto Open Data | none | yes | yes | 2 | M | Toronto (CA) City Open Data |
| M-0299 | civicAPI | ? | ? | ? | 1 | M | Provides live and historic election results for races across the world. |
| M-0106 | CNPJ Aberto | ? | ? | ? | 1 | M | Search Brazilian companies by CNPJ. |
| M-1532 | Code.gov | apiKey | ? | unknown | 2 | M+A | The primary platform for Open Source and code sharing for the U.S. Federal Government. |
| M-2798 | Code.gov | apiKey | yes | no | 2 | M+A | The primary platform for Open Source and code sharing for the U.S. Federal Government |
| M-1512 | Colorado Information Marketplace | ? | ? | ? | 2 | M | Colorado State Government Open Data. |
| M-2797 | Colorado Information Marketplace | none | yes | no | 2 | M | Colorado State Government Open Data |
| M-0127 | Conversor IAE CNAE | apiKey | ? | no | 1 | M+A | Spanish IAE/CNAE tax activity codes, 2009→2025 crosswalk and AEAT obligations. |
| M-0021 | CourtMesh | apiKey | ? | no | 1 | M+A | Search 315M+ Indian court cases from the Supreme Court, High Courts and District Courts. REST API w… |
| M-1465 | Data USA | ? | ? | ? | 2 | M | US Public Data. |
| M-2796 | Data USA | none | yes | no | 2 | M | US Public Data |
| M-1464 | Data.gov | apiKey | ? | unknown | 2 | M+A | US Government Data. |
| M-2795 | Data.gov | apiKey | yes | no | 2 | M+A | US Government Data |
| M-1463 | Data.parliament.uk | ? | ? | ? | 2 | M | Contains live datasets including information about petitions, bills, MP votes, attendance and more. |
| M-2794 | Data.parliament.uk | none | no | no | 2 | M | Contains live datasets including information about petitions, bills, MP votes, attendance and more |
| M-0418 | Dedline.io API | ? | ? | ? | 2 | M | Data for US state voter registration deadlines and details, for primaries and general elections. |
| M-1913 | Dedline.io API | none | yes | yes | 2 | M | Data for US state voter registration deadlines and details, for primaries and general elections |
| M-1455 | Deutscher Bundestag DIP | apiKey | ? | unknown | 2 | M+A | This API provides read access to DIP entities (e.g. activities, persons, printed material). |
| M-2793 | Deutscher Bundestag DIP | apiKey | yes | no | 2 | M+A | This API provides read access to DIP entities (e.g. activities, persons, printed material) |
| M-1441 | District of Columbia Open Data | ? | ? | ? | 2 | M | Contains D.C. government public datasets, including crime, GIS, financial data, and so on. |
| M-2792 | District of Columbia Open Data | none | yes | no | 2 | M | Contains D.C. government public datasets, including crime, GIS, financial data, and so on |
| M-1416 | EPA | ? | ? | ? | 2 | M | Web services and data sets from the US Environmental Protection Agency. |
| M-2791 | EPA | none | yes | no | 2 | M | Web services and data sets from the US Environmental Protection Agency |
| M-1399 | FBI Wanted | ? | ? | ? | 2 | M | Access information on the FBI Wanted program. |
| M-2790 | FBI Wanted | none | yes | no | 2 | M | Access information on the FBI Wanted program |
| M-1398 | FEC | apiKey | ? | unknown | 2 | M+A | Information on campaign donations in federal elections. |
| M-2789 | FEC | apiKey | yes | no | 2 | M+A | Information on campaign donations in federal elections |
| M-1396 | Federal Register | ? | ? | ? | 2 | M | The Daily Journal of the United States Government. |
| M-2788 | Federal Register | none | yes | no | 2 | M | The Daily Journal of the United States Government |
| M-2787 | Food Standards Agency | none | no | no | 1 | M | UK food hygiene rating data API |
| M-1355 | Gazette Data, UK | OAuth | ? | unknown | 2 | M+A | UK official public record API. |
| M-2786 | Gazette Data, UK | OAuth | yes | no | 2 | M+A | UK official public record API |
| M-2785 | Gun Policy | apiKey | yes | no | 1 | M+A | International firearm injury prevention and policy |
| M-2784 | INEI | none | no | no | 1 | M | Peruvian Statistical Government Open Data |
| M-1235 | Interpol Red Notices | ? | ? | ? | 2 | M | Access and search Interpol Red Notices. |
| M-2783 | Interpol Red Notices | none | yes | no | 2 | M | Access and search Interpol Red Notices |
| M-1216 | Istanbul (İBB) Open Data | ? | ? | ? | 2 | M | Data sets from the İstanbul Metropolitan Municipality (İBB). |
| M-2782 | Istanbul (İBB) Open Data | none | yes | no | 2 | M | Data sets from the İstanbul Metropolitan Municipality (İBB) |
| M-0626 | National Park Service, US | apiKey | ? | yes | 2 | M+A | Data from the US National Park Service. |
| M-2781 | National Park Service, US | apiKey | yes | yes | 2 | M+A | Data from the US National Park Service |
| M-1049 | Open Government, ACT | ? | ? | ? | 2 | M | Australian Capital Territory Open Data. |
| M-2780 | Open Government, ACT | none | yes | no | 2 | M | Australian Capital Territory Open Data |
| M-1048 | Open Government, Argentina | ? | ? | ? | 2 | M | Argentina Government Open Data. |
| M-2779 | Open Government, Argentina | none | yes | no | 2 | M | Argentina Government Open Data |
| M-1047 | Open Government, Australia | ? | ? | ? | 2 | M | Australian Government Open Data. |
| M-2778 | Open Government, Australia | none | yes | no | 2 | M | Australian Government Open Data |
| M-1046 | Open Government, Austria | ? | ? | ? | 2 | M | Austria Government Open Data. |
| M-2777 | Open Government, Austria | none | yes | no | 2 | M | Austria Government Open Data |
| M-1045 | Open Government, Belgium | ? | ? | ? | 2 | M | Belgium Government Open Data. |
| M-2776 | Open Government, Belgium | none | yes | no | 2 | M | Belgium Government Open Data |
| M-1044 | Open Government, Canada | ? | ? | ? | 2 | M | Canadian Government Open Data. |
| M-2775 | Open Government, Canada | none | no | no | 2 | M | Canadian Government Open Data |
| M-1043 | Open Government, Colombia | ? | ? | ? | 2 | M | Colombia Government Open Data. |
| M-2774 | Open Government, Colombia | none | no | no | 2 | M | Colombia Government Open Data |
| M-0443 | Open Government, Cyprus | ? | ? | ? | 2 | M | Cyprus Government Open Data. |
| M-2773 | Open Government, Cyprus | none | yes | no | 2 | M | Cyprus Government Open Data |
| M-1042 | Open Government, Czech Republic | ? | ? | ? | 2 | M | Czech Republic Government Open Data. |
| M-2772 | Open Government, Czech Republic | none | yes | no | 2 | M | Czech Republic Government Open Data |
| M-1041 | Open Government, Denmark | ? | ? | ? | 2 | M | Denmark Government Open Data. |
| M-2771 | Open Government, Denmark | none | yes | no | 2 | M | Denmark Government Open Data |
| M-1040 | Open Government, Estonia | apiKey | ? | unknown | 2 | M+A | Estonia Government Open Data. |
| M-2770 | Open Government, Estonia | apiKey | yes | no | 2 | M+A | Estonia Government Open Data |
| M-1039 | Open Government, Finland | ? | ? | ? | 2 | M | Finland Government Open Data. |
| M-2769 | Open Government, Finland | none | yes | no | 2 | M | Finland Government Open Data |
| M-1038 | Open Government, France | apiKey | ? | unknown | 2 | M+A | French Government Open Data. |
| M-2768 | Open Government, France | apiKey | yes | no | 2 | M+A | French Government Open Data |
| M-1037 | Open Government, Germany | ? | ? | ? | 2 | M | Germany Government Open Data. |
| M-2767 | Open Government, Germany | none | yes | no | 2 | M | Germany Government Open Data |
| M-1036 | Open Government, Greece | OAuth | ? | unknown | 2 | M+A | Greece Government Open Data. |
| M-2766 | Open Government, Greece | OAuth | yes | no | 2 | M+A | Greece Government Open Data |
| M-1035 | Open Government, India | apiKey | ? | unknown | 2 | M+A | Indian Government Open Data. |
| M-2765 | Open Government, India | apiKey | yes | no | 2 | M+A | Indian Government Open Data |
| M-1034 | Open Government, Ireland | ? | ? | ? | 2 | M | Ireland Government Open Data. |
| M-2764 | Open Government, Ireland | none | yes | no | 2 | M | Ireland Government Open Data |
| M-1033 | Open Government, Italy | ? | ? | ? | 2 | M | Italy Government Open Data. |
| M-2763 | Open Government, Italy | none | yes | no | 2 | M | Italy Government Open Data |
| M-0405 | Open Government, Kazakhstan | ? | ? | ? | 2 | M | Kazakhstan Government Open Data. |
| M-1912 | Open Government, Kazakhstan | none | yes | no | 2 | M | Kazakhstan Government Open Data |
| M-1032 | Open Government, Korea | apiKey | ? | unknown | 2 | M+A | Korea Government Open Data. |
| M-2762 | Open Government, Korea | apiKey | yes | no | 2 | M+A | Korea Government Open Data |
| M-1031 | Open Government, Lithuania | ? | ? | ? | 2 | M | Lithuania Government Open Data. |
| M-2761 | Open Government, Lithuania | none | yes | no | 2 | M | Lithuania Government Open Data |
| M-1030 | Open Government, Luxembourg | apiKey | ? | unknown | 2 | M+A | Luxembourgish Government Open Data. |
| M-2760 | Open Government, Luxembourg | apiKey | yes | no | 2 | M+A | Luxembourgish Government Open Data |
| M-0374 | Open Government, Malaysia | ? | ? | ? | 1 | M | Malaysia Government Open Data. |
| M-1028 | Open Government, Mexico | ? | ? | ? | 3 | M | Mexican Statistical Government Open Data. |
| M-1029 | Open Government, Mexico | ? | ? | ? | 3 | M | Mexico Government Open Data. |
| M-2759 | Open Government, Mexico | none | yes | no | 3 | M | Mexico Government Open Data |
| M-1027 | Open Government, Netherlands | ? | ? | ? | 2 | M | Netherlands Government Open Data. |
| M-2758 | Open Government, Netherlands | none | yes | no | 2 | M | Netherlands Government Open Data |
| M-1026 | Open Government, New South Wales | apiKey | ? | unknown | 2 | M+A | New South Wales Government Open Data. |
| M-2757 | Open Government, New South Wales | apiKey | yes | no | 2 | M+A | New South Wales Government Open Data |
| M-1025 | Open Government, New Zealand | ? | ? | ? | 2 | M | New Zealand Government Open Data. |
| M-2756 | Open Government, New Zealand | none | yes | no | 2 | M | New Zealand Government Open Data |
| M-1024 | Open Government, Norway | ? | ? | ? | 2 | M | Norwegian Government Open Data. |
| M-2755 | Open Government, Norway | none | yes | yes | 2 | M | Norwegian Government Open Data |
| M-2754 | Open Government, Peru | none | yes | no | 1 | M | Peru Government Open Data |
| M-1023 | Open Government, Poland | ? | ? | ? | 2 | M | Poland Government Open Data. |
| M-2753 | Open Government, Poland | none | yes | yes | 2 | M | Poland Government Open Data |
| M-1022 | Open Government, Portugal | apiKey | ? | yes | 2 | M+A | Portugal Government Open Data. |
| M-2752 | Open Government, Portugal | apiKey | yes | yes | 2 | M+A | Portugal Government Open Data |
| M-1021 | Open Government, Queensland Government | ? | ? | ? | 2 | M | Queensland Government Open Data. |
| M-2751 | Open Government, Queensland Government | none | yes | no | 2 | M | Queensland Government Open Data |
| M-1020 | Open Government, Romania | ? | ? | ? | 2 | M | Romania Government Open Data. |
| M-2750 | Open Government, Romania | none | no | no | 2 | M | Romania Government Open Data |
| M-2749 | Open Government, Saudi Arabia | none | yes | no | 1 | M | Saudi Arabia Government Open Data |
| M-1019 | Open Government, Singapore | ? | ? | ? | 2 | M | Singapore Government Open Data. |
| M-2748 | Open Government, Singapore | none | yes | no | 2 | M | Singapore Government Open Data |
| M-1018 | Open Government, Slovakia | ? | ? | ? | 2 | M | Slovakia Government Open Data. |
| M-2747 | Open Government, Slovakia | none | yes | no | 2 | M | Slovakia Government Open Data |
| M-1017 | Open Government, Slovenia | ? | ? | ? | 2 | M | Slovenia Government Open Data. |
| M-2746 | Open Government, Slovenia | none | yes | no | 2 | M | Slovenia Government Open Data |
| M-2745 | Open Government, South Australian Government | none | yes | no | 1 | M | South Australian Government Open Data |
| M-1016 | Open Government, Spain | ? | ? | ? | 2 | M | Spain Government Open Data. |
| M-2744 | Open Government, Spain | none | yes | no | 2 | M | Spain Government Open Data |
| M-1015 | Open Government, Sweden | ? | ? | ? | 2 | M | Sweden Government Open Data. |
| M-2743 | Open Government, Sweden | none | yes | no | 2 | M | Sweden Government Open Data |
| M-1014 | Open Government, Switzerland | ? | ? | ? | 2 | M | Switzerland Government Open Data. |
| M-2742 | Open Government, Switzerland | none | yes | no | 2 | M | Switzerland Government Open Data |
| M-1013 | Open Government, Taiwan | ? | ? | ? | 2 | M | Taiwan Government Open Data. |
| M-2741 | Open Government, Taiwan | none | yes | no | 2 | M | Taiwan Government Open Data |
| M-1012 | Open Government, Thailand | apiKey | ? | unknown | 2 | M+A | Thailand Government Open Data. |
| M-2740 | Open Government, Thailand | apiKey | yes | no | 2 | M+A | Thailand Government Open Data |
| M-1011 | Open Government, UK | ? | ? | ? | 2 | M | UK Government Open Data. |
| M-2739 | Open Government, UK | none | yes | no | 2 | M | UK Government Open Data |
| M-1010 | Open Government, USA | ? | ? | ? | 2 | M | United States Government Open Data. |
| M-2738 | Open Government, USA | none | yes | no | 2 | M | United States Government Open Data |
| M-1009 | Open Government, Victoria State Government | ? | ? | ? | 2 | M | Victoria State Government Open Data. |
| M-2737 | Open Government, Victoria State Government | none | yes | no | 2 | M | Victoria State Government Open Data |
| M-1008 | Open Government, West Australia | ? | ? | ? | 2 | M | West Australia Open Data. |
| M-2736 | Open Government, West Australia | none | yes | no | 2 | M | West Australia Open Data |
| M-0063 | OpenRegistry | OAuth | ? | unknown | 1 | M+A | Real-time queries to 27 national company registries (UK, FR, DE, IT, ES, KR + 21 more). |
| M-0207 | PolitiData | apiKey | ? | unknown | 1 | M+A | Canadian political financing, lobbying registrations and communications. |
| M-0621 | PRC Exam Schedule | ? | ? | ? | 2 | M | Unofficial Philippine Professional Regulation Commission&#x27;s examination schedule. |
| M-2735 | PRC Exam Schedule | none | yes | yes | 2 | M | Unofficial Philippine Professional Regulation Commission&#x27;s examination schedule |
| M-0204 | ProcureData | apiKey | ? | unknown | 1 | M+A | Canadian federal procurement contracts, tenders and awards. |
| M-0901 | Represent by Open North | ? | ? | ? | 2 | M | Find Canadian Government Representatives. |
| M-2734 | Represent by Open North | none | yes | no | 2 | M | Find Canadian Government Representatives |
| M-0722 | UK Companies House | OAuth | ? | unknown | 2 | M+A | UK Companies House Data from the UK government. |
| M-2733 | UK Companies House | OAuth | yes | no | 2 | M+A | UK Companies House Data from the UK government |
| M-2732 | US Presidential Election Data by TogaTech | none | yes | no | 1 | M | Basic candidate data and live electoral vote counts for top two parties in US presidential election |
| M-2731 | USA.gov | apiKey | yes | no | 1 | M+A | Authoritative information on U.S. programs, events, services and more |
| M-0701 | USAspending.gov | ? | ? | ? | 2 | M | US federal spending data. |
| M-2730 | USAspending.gov | none | yes | no | 2 | M | US federal spending data |

### 3.x Health — 61 entri (no-auth 23, HTTPS-yes 29, auth-? 24)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0061 | Atmospore Pollen forecasts | apiKey | ? | unknown | 1 | M+A | The Atmospore API provides real-time and forecast pollen data for locations worldwide. Data is upda… |
| M-1534 | CMS.gov | apiKey | ? | unknown | 2 | M+A | Access to the data from the CMS - medicare.gov. |
| M-2729 | CMS.gov | apiKey | yes | no | 2 | M+A | Access to the data from the CMS - medicare.gov |
| M-2728 | Coronavirus | none | yes | no | 1 | M | HTTP API for Latest Covid-19 Data |
| M-1503 | Coronavirus in the UK | ? | ? | ? | 2 | M | UK Government coronavirus data, including deaths and cases by region. |
| M-2727 | Coronavirus in the UK | none | yes | no | 2 | M | UK Government coronavirus data, including deaths and cases by region |
| M-1495 | Covid Tracking Project | ? | ? | ? | 2 | M | Covid-19 data for the US. |
| M-2726 | Covid Tracking Project | none | yes | no | 2 | M | Covid-19 data for the US |
| M-1494 | Covid-19 | ? | ? | ? | 2 | M | Covid 19 cases, deaths and recovery per country. |
| M-2725 | Covid-19 | none | yes | yes | 2 | M | Covid 19 cases, deaths and recovery per country |
| M-1493 | Covid-19 Datenhub | ? | ? | ? | 2 | M | Maps, datasets, applications and more in the context of COVID-19. |
| M-2724 | Covid-19 Datenhub | none | yes | no | 2 | M | Maps, datasets, applications and more in the context of COVID-19 |
| M-1492 | Covid-19 Government Response | ? | ? | ? | 2 | M | Government measures tracker to fight against the Covid-19 pandemic. |
| M-2723 | Covid-19 Government Response | none | yes | yes | 2 | M | Government measures tracker to fight against the Covid-19 pandemic |
| M-1491 | Covid-19 India | ? | ? | ? | 2 | M | Covid 19 statistics state and district wise about cases, vaccinations, recovery within India. |
| M-2722 | Covid-19 India | none | yes | no | 2 | M | Covid 19 statistics state and district wise about cases, vaccinations, recovery within India |
| M-1490 | Covid-19 JHU CSSE | ? | ? | ? | 2 | M | Open-source API for exploring Covid19 cases based on JHU CSSE. |
| M-2721 | Covid-19 JHU CSSE | none | yes | yes | 2 | M | Open-source API for exploring Covid19 cases based on JHU CSSE |
| M-1489 | Covid-19 Live Data | ? | ? | ? | 2 | M | Global and countrywise data of Covid 19 daily Summary, confirmed cases, recovered and deaths. |
| M-2720 | Covid-19 Live Data | none | yes | yes | 2 | M | Global and countrywise data of Covid 19 daily Summary, confirmed cases, recovered and deaths |
| M-1488 | Covid-19 Philippines | ? | ? | ? | 2 | M | Unofficial Covid-19 Web API for Philippines from data collected by DOH. |
| M-2719 | Covid-19 Philippines | none | yes | yes | 2 | M | Unofficial Covid-19 Web API for Philippines from data collected by DOH |
| M-1487 | COVID-19 Tracker Canada | ? | ? | ? | 2 | M | Details on Covid-19 cases across Canada. |
| M-2718 | COVID-19 Tracker Canada | none | yes | no | 2 | M | Details on Covid-19 cases across Canada |
| M-1486 | COVID-19 Tracker Sri Lanka | ? | ? | ? | 2 | M | Provides situation of the COVID-19 patients reported in Sri Lanka. |
| M-2717 | COVID-19 Tracker Sri Lanka | none | yes | no | 2 | M | Provides situation of the COVID-19 patients reported in Sri Lanka |
| M-2716 | COVID-ID | none | yes | yes | 1 | M | Indonesian government Covid data per province |
| M-1461 | Dataflow Kit COVID-19 | ? | ? | ? | 2 | M | COVID-19 live statistics into sites per hour. |
| M-2715 | Dataflow Kit COVID-19 | none | yes | no | 2 | M | COVID-19 live statistics into sites per hour |
| M-0700 | FoodData Central | apiKey | ? | unknown | 2 | M+A | National Nutrient Database for Standard Reference. |
| M-2714 | FoodData Central | apiKey | yes | no | 2 | M+A | National Nutrient Database for Standard Reference |
| M-1288 | Healthcare.gov | ? | ? | ? | 2 | M | Educational content about the US Health Insurance Marketplace. |
| M-2713 | Healthcare.gov | none | yes | no | 2 | M | Educational content about the US Health Insurance Marketplace |
| M-1273 | Humanitarian Data Exchange | ? | ? | ? | 2 | M | Humanitarian Data Exchange (HDX) is open platform for sharing data across crises and organisations. |
| M-2712 | Humanitarian Data Exchange | none | yes | no | 2 | M | Humanitarian Data Exchange (HDX) is open platform for sharing data across crises and organisations |
| M-1242 | Infermedica | apiKey | ? | yes | 2 | M+A | NLP based symptom checker and patient triage API for health diagnosis from text. |
| M-2711 | Infermedica | apiKey | yes | yes | 2 | M+A | NLP based symptom checker and patient triage API for health diagnosis from text |
| M-1179 | LAPIS | ? | ? | ? | 2 | M | SARS-CoV-2 genomic sequences from public sources. |
| M-2710 | LAPIS | none | yes | yes | 2 | M | SARS-CoV-2 genomic sequences from public sources |
| M-1174 | Lexigram | apiKey | ? | unknown | 2 | M+A | NLP that extracts mentions of clinical concepts from text, gives access to clinical ontology. |
| M-2709 | Lexigram | apiKey | yes | no | 2 | M+A | NLP that extracts mentions of clinical concepts from text, gives access to clinical ontology |
| M-0087 | Longevity World Cup | ? | ? | ? | 1 | M | Public longevity athlete data, biological age calculators and rankings. |
| M-1149 | Makeup | ? | ? | ? | 2 | M | Makeup Information. |
| M-2708 | Makeup | none | no | no | 2 | M | Makeup Information |
| M-1100 | MyVaccination | ? | ? | ? | 2 | M | Vaccination data for Malaysia. |
| M-2707 | MyVaccination | none | yes | no | 2 | M | Vaccination data for Malaysia |
| M-1065 | NPPES | ? | ? | ? | 2 | M | National Plan &amp; Provider Enumeration System, info on healthcare providers registered in US. |
| M-2706 | NPPES | none | yes | no | 2 | M | National Plan &amp; Provider Enumeration System, info on healthcare providers registered in US |
| M-1063 | Nutritionix | apiKey | ? | unknown | 2 | M+A | Worlds largest verified nutrition database. |
| M-2705 | Nutritionix | apiKey | yes | no | 2 | M+A | Worlds largest verified nutrition database |
| M-1052 | Open Data NHS Scotland | ? | ? | ? | 2 | M | Medical reference data and statistics by Public Health Scotland. |
| M-2704 | Open Data NHS Scotland | none | yes | no | 2 | M | Medical reference data and statistics by Public Health Scotland |
| M-1051 | Open Disease | ? | ? | ? | 2 | M | API for Current cases and more stuff about COVID-19 and Influenza. |
| M-2703 | Open Disease | none | yes | yes | 2 | M | API for Current cases and more stuff about COVID-19 and Influenza |
| M-0995 | openFDA | apiKey | ? | unknown | 2 | M+A | Public FDA data about drugs, devices and foods. |
| M-2702 | openFDA | apiKey | yes | no | 2 | M+A | Public FDA data about drugs, devices and foods |
| M-2701 | Orion Health | OAuth | yes | no | 1 | M+A | Medical platform which allows the development of applications for different healthcare scenarios |
| M-0083 | Peptide Library | ? | ? | ? | 1 | M | Peptide research profiles, cited studies and regulatory status, plus a vendor directory and current… |
| M-0045 | Psychologie et Sérénité | ? | ? | ? | 1 | M | French psychology articles metadata and validated psychological tests catalog. |
| M-2700 | Quarantine | none | yes | yes | 1 | M | Coronavirus API with free COVID-19 live updates |
| M-0110 | Verified Supplement Data | ? | ? | ? | 1 | M | Supplement dosing, form comparisons and drug-nutrient interactions with PubMed citations. |

### 3.x Hiburan — 21 entri (no-auth 21, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-019 | 1Cak API | none | ? | ? | 1 | ID | API unofficial dari situs meme kesayangan kita. |
| ID-020 | AnimeAPI | none | ? | ? | 1 | ID | REST API untuk pemetaan relasi ID antara 15 situs database anime lokal dan luar negeri. |
| ID-021 | Anitop API / Anitrendz API (Un-official) | none | ? | ? | 1 | ID | Sebuah API yang menampilkan data-data anime, musik anime, karakter, dll yang sedang trending pada m… |
| ID-022 | Epic Free Games API | none | ? | ? | 1 | ID | Menyediakan daftar game - game gratis yang tersedia di Epic Games |
| ID-023 | FILMAPIK API (Un-official) | none | ? | ? | 1 | ID | Menampilkan data movie beserta link video google drive. |
| ID-024 | JagoKata Unofficial REST API | none | ? | ? | 1 | ID | Unofficial API JagoKata untuk mendapatkan list quotes populer, search quotes, quotes random, dan la… |
| ID-025 | Katanime | none | ? | ? | 1 | ID | Quotes anime bahasa Indonesia dan Inggris. |
| ID-026 | Klasemen Sepak Bola | none | ? | ? | 1 | ID | Realtime klasemen sepak bola e.g EPL, La Liga dll. |
| ID-027 | Kunci Jawaban TTS API | none | ? | ? | 1 | ID | API untuk mendapatkan kunci jawaban TTS (Teka Teki Silang) Indonesia. |
| ID-028 | LK21 & NontonDrama (Unofficial) | none | ? | ? | 1 | ID | Menyajikan movie, animasi, dan series dari berbagai negara dengan dukungan fitur streaming ber-subt… |
| ID-029 | LK21 API (Un-official) | none | ? | ? | 1 | ID | Menampilkan data movie dari situs LK21. |
| ID-030 | Manga/Komik Bahasa Indonesia (Un-official) | none | ? | ? | 1 | ID | Menyediakan Manga atau Komik bahasa Indonesia. |
| ID-031 | MyInstants Unofficial REST API | none | ? | ? | 1 | ID | Unofficial API MyInstants untuk mendapatkan list trending soundboard, search soundboard, dan soundb… |
| ID-032 | Otakudesu API (Un-official) | none | ? | ? | 1 | ID | Menyediakan anime dengan subtitle Bahasa Indonesia. |
| ID-033 | Quotes Generator API | none | ? | ? | 1 | ID | API untuk Dapatkan Random Quotes Harian. |
| ID-034 | Spesifikasi HP | none | ? | ? | 1 | ID | Spesifikasi HP data dari gsm arena. |
| ID-035 | Strygwyr Dota 2 API | none | ? | ? | 1 | ID | Menampilkan data hero status untuk game Dota 2. |
| ID-036 | Student Blue Archive | none | ? | ? | 1 | ID | API (unofficial) berisi informasi data character dari game Blue Archive. |
| ID-037 | Tanggal Lahiran Pasaran Zodiak | none | ? | ? | 1 | ID | Mengecek zodiak berdasarkan tanggal lahir serta dapat memberitahukan detail tanggal lahir, detail u… |
| ID-038 | Unofficial Liga Indonesia | none | ? | ? | 1 | ID | Unofficial API liga Indonesia tentang info pertandingan, statistik, klasemen, tim, dan lain-lain. |
| ID-039 | Yet Another API for Anime and Stuff | none | ? | ? | 1 | ID | Menyediakan kumpulan API yang dapat digunakan untuk mengakses informasi tentang hiburan seperti Ani… |

### 3.x Jobs — 48 entri (no-auth 5, HTTPS-yes 20, auth-? 5)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1684 | Adzuna | apiKey | ? | unknown | 2 | M+A | Job board aggregator. |
| M-2699 | Adzuna | apiKey | yes | no | 2 | M+A | Job board aggregator |
| M-0173 | AI Dev Jobs | ? | ? | ? | 1 | M | AI and ML engineering job board with 6,100+ positions across 321 companies. |
| M-1655 | Arbeitnow | ? | ? | ? | 2 | M | API for Job board aggregator in Europe / Remote. |
| M-2698 | Arbeitnow | none | yes | yes | 2 | M | API for Job board aggregator in Europe / Remote |
| M-1654 | Arbeitsamt | OAuth | ? | unknown | 2 | M+A | API for the &quot;Arbeitsamt&quot;, which is a german Job board aggregator. |
| M-2697 | Arbeitsamt | OAuth | yes | no | 2 | M+A | API for the &quot;Arbeitsamt&quot;, which is a german Job board aggregator |
| M-1581 | Careerjet | apiKey | ? | unknown | 2 | M+A | Job search engine. |
| M-2696 | Careerjet | apiKey | no | no | 2 | M+A | Job search engine |
| M-0285 | CV - Job match score API | apiKey | ? | yes | 1 | M+A | This API use multiple criteria to evaluate how well a candidate fits a job position. |
| M-1453 | DevITjobs UK | ? | ? | ? | 2 | M | Jobs with GraphQL. |
| M-2695 | DevITjobs UK | none | yes | yes | 2 | M | Jobs with GraphQL |
| M-0412 | Fantastic.jobs | apiKey | ? | yes | 2 | M+A | Access over 14 million jobs per month directly from company career sites and leading job boards. We… |
| M-1911 | Fantastic.jobs | apiKey | yes | yes | 2 | M+A | Access over 8 million jobs per month using our APIs. ATS, LinkedIn, Upwork, and more. |
| M-1387 | Findwork | apiKey | ? | unknown | 2 | M+A | Job board. |
| M-2694 | Findwork | apiKey | yes | no | 2 | M+A | Job board |
| M-2693 | GraphQL Jobs | none | yes | yes | 1 | M | Jobs with GraphQL |
| M-0214 | Himalayas | ? | ? | ? | 1 | M | Remote job listings with salary, timezone, and location data. |
| M-0153 | Job Application API | apiKey | ? | unknown | 1 | M+A | API to apply on jobs posted on carrer platform like workday, lever, icims and many more. Handles ca… |
| M-0463 | jobdata API | apiKey | ? | unknown | 2 | M+A | Simple Job Data API. |
| M-1953 | jobdata API | apiKey | yes | no | 2 | M+A | Simple Job Data API |
| M-0508 | Jobicy | ? | ? | ? | 2 | M | Remote Jobs API Feed. |
| M-2028 | Jobicy | none | yes | no | 2 | M | Remote Jobs API Feed |
| M-2692 | Jobs2Careers | apiKey | yes | no | 1 | M+A | Job aggregator |
| M-0142 | Jobspipe | apiKey | ? | unknown | 1 | M+A | Jobspipe a unified jobs data API powering access to over 300 million public job postings worldwide.… |
| M-0158 | Jobven | apiKey | ? | yes | 1 | M+A | Job postings collected directly from employer career pages, not job boards. Structured JSON over RE… |
| M-0049 | Jobvetta | apiKey | ? | yes | 1 | M+A | Live, vetted job listings from official employer sources across India. |
| M-1205 | Jooble | apiKey | ? | unknown | 2 | M+A | Job search engine. |
| M-2691 | Jooble | apiKey | yes | no | 2 | M+A | Job search engine |
| M-1197 | Juju | apiKey | ? | unknown | 2 | M+A | Job search engine. |
| M-2690 | Juju | apiKey | no | no | 2 | M+A | Job search engine |
| M-2027 | OkJob | apiKey | yes | no | 1 | M+A | 4 day week job board |
| M-2689 | Open Skills | none | no | no | 1 | M | Job titles, skills and related jobs data |
| M-0904 | Reed | apiKey | ? | unknown | 2 | M+A | Job board aggregator. |
| M-2688 | Reed | apiKey | yes | no | 2 | M+A | Job board aggregator |
| M-0506 | Techmap&#x27;s Job Postings | apiKey | ? | unknown | 2 | M+A | API for International Job postings. |
| M-2026 | Techmap&#x27;s Job Postings | apiKey | yes | no | 2 | M+A | API for International Job postings |
| M-0801 | The Muse | apiKey | ? | unknown | 2 | M+A | Job board and company profiles. |
| M-2687 | The Muse | apiKey | yes | no | 2 | M+A | Job board and company profiles |
| M-0402 | TheirStack&#x27;s Job Postings | apiKey | ? | unknown | 2 | M+A | Access simultaneously to jobs from Linkedin, Glassdoor, Indeed and 16+ other job sites. |
| M-1910 | TheirStack&#x27;s Job Postings | apiKey | yes | no | 2 | M+A | Access simultaneously to jobs from Linkedin, Glassdoor, Indeed and 16+ other job sites |
| M-0433 | Upwork | OAuth | ? | unknown | 2 | M+A | Freelance job board and management system. |
| M-2686 | Upwork | OAuth | yes | no | 2 | M+A | Freelance job board and management system |
| M-0702 | USAJOBS | apiKey | ? | unknown | 2 | M+A | US government job board. |
| M-2685 | USAJOBS | apiKey | yes | no | 2 | M+A | US government job board |
| M-0624 | WhatJobs | apiKey | ? | unknown | 2 | M+A | Job search engine. |
| M-2684 | WhatJobs | apiKey | yes | no | 2 | M+A | Job search engine |
| M-2683 | ZipRecruiter | apiKey | yes | no | 1 | M+A | Job search app and website |

### 3.x Kesehatan — 4 entri (no-auth 4, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-049 | API ketersediaan kamar rumah sakit COVID / Non COVID di Indonesia | none | ? | ? | 1 | ID | Data ketersediaan kamar rumah sakit COVID / Non COVID di Indonesia. |
| ID-050 | Data COVID-19 di Indonesia | none | ? | ? | 1 | ID | API untuk melihat data COIVD-19 di Indonesia. |
| ID-051 | Data ketersediaan tempat tidur rumah sakit di Indonesia | none | ? | ? | 1 | ID | API ketersediaan rumah sakit dan tempat tidur rumah sakit untuk pasien covid-19 ataupun non-covid y… |
| ID-052 | Data rumah sakit rujukan covid-19 di Indonesia | none | ? | ? | 1 | ID | API rumah sakit rujukan covid-19 di Indonesia. |

### 3.x Kripto — 2 entri (no-auth 2, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-004 | Indodax | none | ? | ? | 3 | ID | Dokumentasi Public Api Indodax Exchange. |
| ID-005 | Rekeningku | none | ? | ? | 1 | ID | Anda dapat menggunakan API kami untuk mengakses titik akhir API Rekeningku, yang dapat memperoleh i… |

### 3.x Lokasi — 12 entri (no-auth 12, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-065 | API alamat Desa Kelurahan, kecamatan, kabkota, dan kodepos | none | ? | ? | 1 | ID | API Bebas untuk list alamat di Indonesia (desa kelurahan, kecamatan, kabkota, kodepos) |
| ID-066 | Daftar Stasiun Kereta Api di Indonesia | none | ? | ? | 1 | ID | API Daftar Stasiun Kereta Api. |
| ID-067 | Data GeoJSON Provinsi, Kota atau Kabupaten Seluruh Wilayah Indonesia | none | ? | ? | 1 | ID | API statis berisi data wilayah Indonesia dalam bentuk GeoJSON yang sudah disimplify tanpa merubah b… |
| ID-068 | Gunung Berapi di Indonesia | none | ? | ? | 1 | ID | API daftar gunung berapi di Indonesia. Lihat dokumentasi untuk detail penggunaan. |
| ID-069 | idn-area | none | ? | ? | 1 | ID | API Terbuka data wilayah Indonesia terbaru: Provinsi, Kabupaten/Kota, Kecamatan, Desa/Kelurahan, da… |
| ID-070 | Kode Pos | none | ? | ? | 3 | ID | Daftar Kode Pos di Indonesia. |
| ID-071 | Kode Pos | none | ? | ? | 3 | ID | Daftar Kode Pos di Indonesia. |
| ID-072 | Kode Pos | none | ? | ? | 3 | ID | Pencarian Kode Pos Indonesia Berdasarkan Nama Tempat, Desa atau Kota. |
| ID-073 | Lambang Daerah Seluruh Indonesia | none | ? | ? | 1 | ID | Lambang Provinsi dan Kabupaten Seluruh Indonesia (38 Provinsi dan 514 Kabupaten / Kota). |
| ID-074 | Nama Provinsi, Kota, Kabupaten Seluruh Wilayah Indonesia | none | ? | ? | 1 | ID | API statis berisi data wilayah Indonesia serta perintah untuk mendeploynya ke static hosting. |
| ID-075 | Nusantara API | none | ? | ? | 1 | ID | API data wilayah Indonesia dengan parsing NIK, kode pos, pencarian spasial, emblem daerah, dan duku… |
| ID-076 | Pesantren se Indonesia | none | ? | ? | 1 | ID | API Data Pesantren se Indonesia. |

### 3.x Machine Learning — 29 entri (no-auth 3, HTTPS-yes 29, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-2682 | AI For Thai | apiKey | yes | yes | 3 | M+A | Free Various Thai AI API |
| M-2025 | AI/ML API | apiKey | yes | yes | 1 | M+A | Access 100+ curated AI Models over 1 API |
| M-2681 | Clarifai | OAuth | yes | no | 3 | M+A | Computer Vision |
| M-2680 | Cloudmersive | apiKey | yes | yes | 3 | M+A | Image captioning, face recognition, NSFW classification |
| M-2024 | Cohere | apiKey | yes | yes | 3 | M+A | Harness the power of language understanding. Join the developers and businesses who are using Coher… |
| M-2679 | Deepcode | none | yes | no | 1 | M | AI for code review |
| M-2678 | Dialogflow | apiKey | yes | no | 3 | M+A | Natural Language Processing |
| M-2023 | Eden | apiKey | yes | yes | 3 | M+A | Get all AI models in one place, e.g. OpenAI, Google and lots more! |
| M-2677 | EXUDE-API | none | yes | yes | 1 | M | Used for the primary ways for filtering the stopping, stemming words from the text data |
| M-2022 | Gladia | apiKey | yes | no | 3 | M+A | Artificial intelligence API&#x27;s |
| M-2676 | Hirak FaceAPI | apiKey | yes | no | 1 | M+A | Face detection, face recognition with age estimation/gender estimation, accurate, no quota limits |
| M-2675 | Imagga | apiKey | yes | no | 3 | M+A | Image Recognition Solutions like Tagging, Visual Search, NSFW moderation |
| M-2674 | Inferdo | apiKey | yes | no | 3 | M+A | Computer Vision services like Facial detection, Image labeling, NSFW classification |
| M-2673 | IPS Online | apiKey | yes | no | 1 | M+A | Face and License Plate Anonymization |
| M-2672 | Irisnet | apiKey | yes | yes | 3 | M+A | Realtime content moderation API that blocks or blurs unwanted images in real-time |
| M-1928 | jsonAi.cloud | apiKey | yes | no | 1 | M+A | Save JSON schemas as api endpoints, feed it with your data and get structured JSON responses with AI |
| M-2671 | Keen IO | apiKey | yes | no | 3 | M+A | Data Analytics |
| M-2670 | Machinetutors | apiKey | yes | yes | 3 | M+A | AI Solutions: Video/Image Classification &amp; Tagging, NSFW, Icon/Image/Audio Search, NLP |
| M-2669 | MessengerX.io | apiKey | yes | yes | 3 | M+A | A FREE API for developers to build and monetize personalized ML based chat apps |
| M-2668 | NLP Cloud | apiKey | yes | no | 3 | M+A | NLP API using spaCy and transformers for NER, sentiments, classification, summarization, and more |
| M-2021 | OpenAI | apiKey | yes | yes | 3 | M+A | Use AI models such as ChatGPT or DALL-E to experience the capabilities of AI |
| M-2667 | OpenVisionAPI | none | yes | yes | 1 | M | Open source computer vision API based on open source models |
| M-2666 | Perspective | apiKey | yes | no | 3 | M+A | NLP API to return probability that if text is toxic, obscene, insulting or threatening |
| M-2665 | Roboflow Universe | apiKey | yes | yes | 3 | M+A | Pre-trained computer vision models |
| M-2664 | SkyBiometry | apiKey | yes | no | 3 | M+A | Face Detection, Face Recognition and Face Grouping |
| M-2020 | Summarize Text with AI | apiKey | yes | yes | 3 | M+A | Generates summaries of text and web pages using AI |
| M-2663 | Time Door | apiKey | yes | yes | 1 | M+A | A time series analysis API |
| M-2662 | Unplugg | apiKey | yes | no | 3 | M+A | Forecasting API for timeseries data |
| M-2661 | WolframAlpha | apiKey | yes | no | 3 | M+A | Provides specific answers to questions using data and algorithms |

### 3.x Music — 66 entri (no-auth 10, HTTPS-yes 33, auth-? 8)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1699 | 7digital | OAuth | ? | unknown | 2 | M+A | Api of Music store 7digital. |
| M-2660 | 7digital | OAuth | yes | no | 2 | M+A | Api of Music store 7digital |
| M-1679 | AI Mastering | apiKey | ? | yes | 2 | M+A | Automated Music Mastering. |
| M-2659 | AI Mastering | apiKey | yes | yes | 2 | M+A | Automated Music Mastering |
| M-0115 | AudD | apiKey | ? | unknown | 1 | M+A | Music recognition from audio files, URLs, and live streams. |
| M-1648 | Audiomack | OAuth | ? | unknown | 2 | M+A | Api of the streaming music hub Audiomack. |
| M-2658 | Audiomack | OAuth | yes | no | 2 | M+A | Api of the streaming music hub Audiomack |
| M-0138 | audiometa.io | apiKey | ? | no | 1 | M+A | Aggregated live web signals and multiple APIs into one catalog. artists, tracks, playcounts, social… |
| M-1636 | Bandcamp | OAuth | ? | unknown | 2 | M+A | API of Music store Bandcamp. |
| M-2657 | Bandcamp | OAuth | yes | no | 2 | M+A | API of Music store Bandcamp |
| M-1635 | Bandsintown | ? | ? | ? | 2 | M | Music Events. |
| M-2656 | Bandsintown | none | yes | no | 2 | M | Music Events |
| M-1458 | Deezer | OAuth | ? | unknown | 2 | M+A | Music. |
| M-2655 | Deezer | OAuth | yes | no | 2 | M+A | Music |
| M-0453 | Discogs | OAuth | ? | unknown | 3 | M+A | Music. |
| M-1446 | Discogs | OAuth | ? | unknown | 3 | M+A | Music. |
| M-2654 | Discogs | OAuth | yes | no | 3 | M+A | Music |
| M-1367 | Freesound | apiKey | ? | unknown | 2 | M+A | Music Samples. |
| M-2653 | Freesound | apiKey | yes | no | 2 | M+A | Music Samples |
| M-1360 | Gaana | ? | ? | ? | 2 | M | API to retrieve song information from Gaana. |
| M-2652 | Gaana | none | yes | no | 2 | M | API to retrieve song information from Gaana |
| M-0452 | Genius | OAuth | ? | unknown | 2 | M+A | Crowdsourced lyrics and music knowledge. |
| M-2651 | Genius | OAuth | yes | no | 2 | M+A | Crowdsourced lyrics and music knowledge |
| M-1348 | Genrenator | ? | ? | ? | 2 | M | Music genre generator. |
| M-2650 | Genrenator | none | yes | no | 2 | M | Music genre generator |
| M-2649 | iTunes Search | none | yes | no | 1 | M | Software products |
| M-1212 | Jamendo | OAuth | ? | unknown | 2 | M+A | Music. |
| M-2648 | Jamendo | OAuth | yes | no | 2 | M+A | Music |
| M-1209 | JioSaavn | ? | ? | ? | 2 | M | API to retrieve song information, album meta data and many more from JioSaavn. |
| M-2647 | JioSaavn | none | yes | no | 2 | M | API to retrieve song information, album meta data and many more from JioSaavn |
| M-1187 | KKBOX | OAuth | ? | unknown | 2 | M+A | Get music libraries, playlists, charts, and perform out of KKBOX&#x27;s platform. |
| M-2646 | KKBOX | OAuth | yes | no | 2 | M+A | Get music libraries, playlists, charts, and perform out of KKBOX&#x27;s platform |
| M-2645 | KSoft.Si Lyrics | apiKey | yes | no | 1 | M+A | API to get lyrics for songs |
| M-1178 | LastFm | apiKey | ? | unknown | 2 | M+A | Music. |
| M-2644 | LastFm | apiKey | yes | no | 2 | M+A | Music |
| M-0342 | LRCLIB | ? | ? | ? | 1 | M | Crowdsourced lyrics. |
| M-2643 | Lyrics.ovh | none | yes | no | 1 | M | Simple API to retrieve the lyrics of a song |
| M-1116 | Mixcloud | OAuth | ? | yes | 2 | M+A | Music. |
| M-2642 | Mixcloud | OAuth | yes | yes | 2 | M+A | Music |
| M-0321 | Mubert AI Music API | apiKey | ? | unknown | 1 | M+A | Integrate AI music into your app, game or service. |
| M-1103 | MusicBrainz | ? | ? | ? | 2 | M | Music. |
| M-2641 | MusicBrainz | none | yes | no | 2 | M | Music |
| M-0247 | MusicGPT | apiKey | ? | yes | 1 | M+A | AI Music Generator with text-to-speech, voice changer, remix &amp; 20+ music features. |
| M-0221 | Musixmatch | apiKey | ? | yes | 2 | M+A | Access lyrics, subtitles and music data. |
| M-2640 | Musixmatch | apiKey | yes | no | 2 | M+A | Music |
| M-2639 | Napster | apiKey | yes | yes | 1 | M+A | Music |
| M-0986 | Openwhyd | ? | ? | ? | 2 | M | Download curated playlists of streaming tracks (YouTube, SoundCloud, etc...). |
| M-2638 | Openwhyd | none | yes | no | 2 | M | Download curated playlists of streaming tracks (YouTube, SoundCloud, etc...) |
| M-0975 | Phishin | apiKey | ? | no | 2 | M+A | A web-based archive of legal live audio recordings of the improvisational rock band Phish. |
| M-2637 | Phishin | apiKey | yes | no | 2 | M+A | A web-based archive of legal live audio recordings of the improvisational rock band Phish |
| M-0922 | Radio Browser | ? | ? | ? | 2 | M | List of internet radio stations. |
| M-2636 | Radio Browser | none | yes | yes | 2 | M | List of internet radio stations |
| M-0851 | Songkick | apiKey | ? | unknown | 2 | M+A | Music Events. |
| M-2635 | Songkick | apiKey | yes | no | 2 | M+A | Music Events |
| M-0850 | Songlink / Odesli | apiKey | ? | yes | 2 | M+A | Get all the services on which a song is available. |
| M-2634 | Songlink / Odesli | apiKey | yes | yes | 2 | M+A | Get all the services on which a song is available |
| M-2633 | Songsterr | none | yes | no | 1 | M | Provides guitar, bass and drums tabs and chords |
| M-0849 | SoundCloud | OAuth | ? | unknown | 2 | M+A | With SoundCloud API you can build applications that will give more power to control your content. |
| M-2632 | SoundCloud | OAuth | yes | no | 2 | M+A | With SoundCloud API you can build applications that will give more power to control your content |
| M-0842 | Spotify | OAuth | ? | unknown | 4 | M+A | View Spotify music catalog and manage users&#x27; libraries and playlists. |
| M-2631 | Spotify | OAuth | yes | no | 4 | M+A | View Spotify music catalog, manage users&#x27; libraries, get recommendations and more |
| M-0813 | TasteDive | apiKey | ? | unknown | 2 | M+A | Similar artist API (also works for movies and TV shows). |
| M-2630 | TasteDive | apiKey | yes | no | 2 | M+A | Similar artist API (also works for movies and TV shows) |
| M-0796 | TheAudioDB | apiKey | ? | unknown | 2 | M+A | Music. |
| M-2629 | TheAudioDB | apiKey | yes | no | 2 | M+A | Music |
| M-2628 | Vagalume | apiKey | yes | no | 1 | M+A | Crowdsourced lyrics and music knowledge |

### 3.x Musik — 1 entri (no-auth 1, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-080 | Lirik lagu | none | ? | ? | 1 | ID | Rest Api lirik lagu. |

### 3.x News — 55 entri (no-auth 5, HTTPS-yes 25, auth-? 5)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-2627 | apilayer mediastack | apiKey | yes | no | 1 | M+A | Free, Simple REST API for Live News &amp; Blog Articles |
| M-0242 | APITube News API | apiKey | ? | yes | 1 | M+A | Real-time and historical news from 300,000+ sources in 177 countries and 59 languages, enriched wit… |
| M-1649 | Associated Press | apiKey | ? | unknown | 2 | M+A | Search for news and metadata from Associated Press. |
| M-2626 | Associated Press | apiKey | yes | no | 2 | M+A | Search for news and metadata from Associated Press |
| M-1564 | Chronicling America | ? | ? | ? | 2 | M | Provides access to millions of pages of historic US newspapers from the Library of Congress. |
| M-2625 | Chronicling America | none | no | no | 2 | M | Provides access to millions of pages of historic US newspapers from the Library of Congress |
| M-1474 | Currents | apiKey | ? | yes | 2 | M+A | Latest news published in various news sources, blogs and forums. |
| M-2624 | Currents | apiKey | yes | yes | 2 | M+A | Latest news published in various news sources, blogs and forums |
| M-1395 | Feedbin | OAuth | ? | unknown | 2 | M+A | RSS reader. |
| M-2623 | Feedbin | OAuth | yes | no | 2 | M+A | RSS reader |
| M-0410 | Finlight | apiKey | ? | unknown | 2 | M+A | Realtime financial news with sentiment and article content. |
| M-1909 | Finlight | apiKey | yes | no | 2 | M+A | Realtime financial news with sentiment and article content |
| M-0181 | Free News API | apiKey | ? | no | 1 | M+A | Search and retrieve news articles with full-text search, filters and cursor pagination. |
| M-1325 | GNews | apiKey | ? | yes | 2 | M+A | Search for news from various sources. |
| M-2622 | GNews | apiKey | yes | yes | 2 | M+A | Search for news from various sources |
| M-2621 | Graphs for Coronavirus | none | yes | yes | 1 | M | Each Country separately and Worldwide Graphs for Coronavirus. Daily updates |
| M-0593 | HackerNews Node | apiKey | ? | no | 2 | M+A | Api to get related articles about Node.js in Hacker News. |
| M-2019 | HackerNews Node | apiKey | yes | no | 2 | M+A | Api to get related articles about Node.js in Hacker News |
| M-0262 | HasData: Structured Web Data APIs | apiKey | ? | no | 1 | M+A | Real-time Google News, SERP, and Web Scraping APIs. Extract structured public data from any news ou… |
| M-1240 | Inshorts News | ? | ? | ? | 2 | M | Provides news from inshorts. |
| M-2620 | Inshorts News | none | yes | no | 2 | M | Provides news from inshorts |
| M-1140 | MarketAux | apiKey | ? | yes | 2 | M+A | Live stock market news with tagged tickers + sentiment and stats JSON API. |
| M-2619 | MarketAux | apiKey | yes | yes | 2 | M+A | Live stock market news with tagged tickers + sentiment and stats JSON API |
| M-1084 | New York Times | apiKey | ? | unknown | 2 | M+A | The New York Times Developer Network. |
| M-2618 | New York Times | apiKey | yes | no | 2 | M+A | The New York Times Developer Network |
| M-1083 | News | apiKey | ? | unknown | 2 | M+A | Headlines currently published on a range of news sources and blogs. |
| M-2617 | News | apiKey | yes | no | 2 | M+A | Headlines currently published on a range of news sources and blogs |
| M-0093 | NewsAgent Data | apiKey | ? | yes | 1 | M+A | Russian &amp; English news with urgency scoring, political-lean &amp; event clustering. |
| M-0552 | NewsAPI.ai | apiKey | ? | yes | 2 | M+A | News API access to real-time and archive news content. |
| M-2018 | NewsAPI.ai | apiKey | yes | yes | 2 | M+A | News API access to real-time and archive news content |
| M-1082 | NewsData | apiKey | ? | unknown | 2 | M+A | News data API for live-breaking news and headlines from reputed news sources. |
| M-2616 | NewsData | apiKey | yes | no | 2 | M+A | News data API for live-breaking news and headlines from reputed news sources |
| M-0396 | NewsDataHub | apiKey | ? | yes | 1 | M+A | NewsDataHub provides a production-ready REST API delivering near-real-time global news data at scal… |
| M-1901 | NewsDataHub API | apiKey | yes | yes | 1 | M+A | News Data Hub&#x27;s REST APs access hundreds of thousands of news articles and blogs in various la… |
| M-0286 | NewsMesh | apiKey | ? | yes | 1 | M+A | Access the news articles from trusted sources with real-time updates &amp; powerful search capabili… |
| M-1081 | NewsX | apiKey | ? | unknown | 2 | M+A | Get or Search Latest Breaking News with ML Powered Summaries 🤖. |
| M-2615 | NewsX | apiKey | yes | no | 2 | M+A | Get or Search Latest Breaking News with ML Powered Summaries 🤖 |
| M-2614 | NPR One | OAuth | yes | no | 1 | M+A | Personalized news listening experience from NPR |
| M-0116 | Sonto | ? | ? | ? | 1 | M | Tech and AI news as JSON or RSS, with translated feeds in EN, DE, ES, FR, JA. |
| M-0848 | Spaceflight News | ? | ? | ? | 2 | M | Spaceflight related news 🚀. |
| M-2613 | Spaceflight News | none | yes | yes | 2 | M | Spaceflight related news 🚀 |
| M-0531 | Substack API Wrapper | ? | ? | ? | 2 | M | Substack&#x27;s newsletter platform now has an API wrapper, for easy access to latest posts. |
| M-2017 | Substack API Wrapper | none | yes | no | 2 | M | Substack&#x27;s newsletter platform now has an API wrapper, for easy access to latest posts |
| M-0803 | The Guardian | apiKey | ? | unknown | 2 | M+A | Access all the content the Guardian creates, categorised by tags and section. |
| M-2612 | The Guardian | apiKey | yes | no | 2 | M+A | Access all the content the Guardian creates, categorised by tags and section |
| M-0799 | The Old Reader | apiKey | ? | unknown | 2 | M+A | RSS reader. |
| M-2611 | The Old Reader | apiKey | yes | no | 2 | M+A | RSS reader |
| M-0793 | TheNews | apiKey | ? | yes | 2 | M+A | Aggregated headlines, top story and live news JSON API. |
| M-2610 | TheNews | apiKey | yes | yes | 2 | M+A | Aggregated headlines, top story and live news JSON API |
| M-0735 | Trove | apiKey | ? | unknown | 2 | M+A | Search through the National Library of Australia collection of 1000s of digitised newspapers. |
| M-2609 | Trove | apiKey | yes | no | 2 | M+A | Search through the National Library of Australia collection of 1000s of digitised newspapers |
| M-0154 | Webz.io News API | apiKey | ? | no | 1 | M+A | Webz.io News APIs provide global news data for search, monitoring, analytics, and AI applications, … |
| M-1709 | Webz.io News Search API | API Key, Bearer Token | yes | no | 1 | M+A | Webz.io News Search API makes it easy to find relevant news across millions of articles using natur… |
| M-0606 | World News | apiKey | ? | yes | 2 | M+A | Search through millions of semantically tagged worldwide news. |
| M-2016 | World News | apiKey | yes | yes | 2 | M+A | Search through millions of semantically tagged worldwide news |

### 3.x Open Data — 80 entri (no-auth 21, HTTPS-yes 37, auth-? 21)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-2608 | 18F | none | no | no | 1 | M | Unofficial US Federal Government API Development |
| M-2607 | API Setu | none | yes | yes | 1 | M | An Indian Government platform that provides a lot of APIS for KYC, business, education &amp; employ… |
| M-1653 | Archive.org | ? | ? | ? | 2 | M | The Internet Archive. |
| M-2606 | Archive.org | none | yes | no | 2 | M | The Internet Archive |
| M-0487 | ArgentinaDatos | ? | ? | ? | 2 | M | Unofficial Argentinian data API. |
| M-2015 | ArgentinaDatos | none | yes | yes | 2 | M | Unofficial Argentinian data API |
| M-1611 | Black History Facts | apiKey | ? | yes | 2 | M+A | Contribute or search one of the largest black history fact databases on the web. |
| M-2605 | Black History Facts | apiKey | yes | yes | 2 | M+A | Contribute or search one of the largest black history fact databases on the web |
| M-1600 | BotsArchive | ? | ? | ? | 2 | M | JSON formatted details about Telegram Bots available in database. |
| M-2604 | BotsArchive | none | yes | no | 2 | M | JSON formatted details about Telegram Bots available in database |
| M-1584 | Callook.info | ? | ? | ? | 2 | M | United States ham radio callsigns. |
| M-2603 | Callook.info | none | yes | no | 2 | M | United States ham radio callsigns |
| M-1579 | CARTO | apiKey | ? | unknown | 2 | M+A | Location Information Prediction. |
| M-2602 | CARTO | apiKey | yes | no | 2 | M+A | Location Information Prediction |
| M-1514 | CollegeScoreCard.ed.gov | ? | ? | ? | 2 | M | Data on higher education institutions in the United States. |
| M-2601 | CollegeScoreCard.ed.gov | none | yes | no | 2 | M | Data on higher education institutions in the United States |
| M-0112 | CrawlGraph | apiKey | ? | no | 1 | M+A | Backlink and domain-link data from Common Crawl&#x27;s open web graph. |
| M-0592 | DataStream | apiKey | ? | yes | 2 | M+A | An open access platform for sharing Canadian water quality data. |
| M-2014 | DataStream | apiKey | yes | yes | 2 | M+A | An open access platform for sharing Canadian water quality data |
| M-0103 | Dimdom | ? | ? | ? | 1 | M | Polish real estate listings, agency profiles and TERYT geographic data. |
| M-1417 | Enigma Public | apiKey | ? | yes | 2 | M+A | Broadest collection of public data. |
| M-2600 | Enigma Public | apiKey | yes | yes | 2 | M+A | Broadest collection of public data |
| M-1365 | French Address Search | ? | ? | ? | 2 | M | Address search via the French Government. |
| M-2599 | French Address Search | none | yes | no | 2 | M | Address search via the French Government |
| M-0474 | Generate Link Preview (including checking for malicious links) | apiKey | ? | yes | 2 | M+A | Fetches metadata from any URL passed to it, including Open Graph tags. |
| M-2013 | Generate Link Preview (including checking for malicious links) | apiKey | yes | yes | 2 | M+A | Fetches metadata from any URL passed to it, including Open Graph tags. |
| M-1349 | GENESIS | OAuth | ? | unknown | 2 | M+A | Federal Statistical Office Germany. |
| M-2598 | GENESIS | OAuth | yes | no | 2 | M+A | Federal Statistical Office Germany |
| M-0101 | InfraNode | ? | ? | ? | 1 | M | Unified German city open data: weather, air quality, EV chargers, transit, demographics. |
| M-1204 | Joshua Project | apiKey | ? | unknown | 2 | M+A | People groups of the world with the fewest followers of Christ. |
| M-2597 | Joshua Project | apiKey | yes | no | 2 | M+A | People groups of the world with the fewest followers of Christ |
| M-1196 | Kaggle | apiKey | ? | unknown | 2 | M+A | Create and interact with Datasets, Notebooks, and connect with Kaggle. |
| M-2596 | Kaggle | apiKey | yes | no | 2 | M+A | Create and interact with Datasets, Notebooks, and connect with Kaggle |
| M-1169 | LinkPreview | apiKey | ? | yes | 2 | M+A | Get JSON formatted summary with title, description and preview image for any requested URL. |
| M-2595 | LinkPreview | apiKey | yes | yes | 2 | M+A | Get JSON formatted summary with title, description and preview image for any requested URL |
| M-1162 | Lowy Asia Power Index | ? | ? | ? | 2 | M | Get measure resources and influence to rank the relative power of states in Asia. |
| M-2594 | Lowy Asia Power Index | none | yes | no | 2 | M | Get measure resources and influence to rank the relative power of states in Asia |
| M-1120 | Microlink.io | ? | ? | ? | 2 | M | Extract structured data from any website. |
| M-2593 | Microlink.io | none | yes | yes | 2 | M | Extract structured data from any website |
| M-2592 | Nasdaq Data Link | apiKey | yes | no | 2 | M+A | Stock market data |
| M-1075 | Nobel Prize | ? | ? | ? | 2 | M | Open data about nobel prizes and events. |
| M-2591 | Nobel Prize | none | yes | yes | 2 | M | Open data about nobel prizes and events |
| M-1053 | Open Data Minneapolis | ? | ? | ? | 2 | M | Spatial (GIS) and non-spatial city data for Minneapolis. |
| M-2590 | Open Data Minneapolis | none | yes | no | 2 | M | Spatial (GIS) and non-spatial city data for Minneapolis |
| M-1000 | openAFRICA | ? | ? | ? | 2 | M | Large datasets repository of African open data. |
| M-2589 | openAFRICA | none | yes | no | 2 | M | Large datasets repository of African open data |
| M-0996 | OpenCorporates | apiKey | ? | unknown | 2 | M+A | Data on corporate entities and directors in many countries. |
| M-2588 | OpenCorporates | apiKey | yes | no | 2 | M+A | Data on corporate entities and directors in many countries |
| M-0991 | OpenSanctions | ? | ? | ? | 2 | M | Data on international sanctions, crime and politically exposed persons. |
| M-2587 | OpenSanctions | none | yes | yes | 2 | M | Data on international sanctions, crime and politically exposed persons |
| M-2586 | PeakMetrics | apiKey | yes | no | 1 | M+A | News articles and public datasets |
| M-0907 | Recreation Information Database | apiKey | ? | unknown | 2 | M+A | Recreational areas, federal lands, historic sites, museums, and other attractions/resources(US). |
| M-2585 | Recreation Information Database | apiKey | yes | no | 2 | M+A | Recreational areas, federal lands, historic sites, museums, and other attractions/resources(US) |
| M-0883 | Scoop.it | apiKey | ? | unknown | 2 | M+A | Content Curation Service. |
| M-2584 | Scoop.it | apiKey | no | no | 2 | M+A | Content Curation Service |
| M-0855 | Socrata | OAuth | ? | yes | 2 | M+A | Access to Open Data from Governments, Non-profits and NGOs around the world. |
| M-2583 | Socrata | OAuth | yes | yes | 2 | M+A | Access to Open Data from Governments, Non-profits and NGOs around the world |
| M-0556 | Sofiaplan | ? | ? | ? | 2 | M | Access to urban research data for the Bulgarian capital Sofia. |
| M-2012 | Sofiaplan | none | yes | yes | 2 | M | Access to urban research data for the Bulgarian capital Sofia |
| M-2582 | Teleport | none | yes | no | 1 | M | Quality of Life Data |
| M-0281 | Udemy Coupons, Courses &amp; Instructors Data | apiKey | ? | yes | 1 | M+A | Retrieve Udemy courses, coupons, instructors, and metadata. |
| M-0720 | Umeå Open Data | ? | ? | ? | 2 | M | Open data of the city Umeå in northern Sweden. |
| M-2581 | Umeå Open Data | none | yes | yes | 2 | M | Open data of the city Umeå in northern Sweden |
| M-0522 | UniDb | apiKey | ? | yes | 2 | M+A | Data that helps people gain useful insight into universities in the United Kingdom. |
| M-2011 | UniDb | apiKey | yes | yes | 2 | M+A | Data that helps people gain useful insight into universities in the United Kingdom |
| M-0718 | Universities List | ? | ? | ? | 2 | M | University names, countries and domains. |
| M-2580 | Universities List | none | yes | no | 2 | M | University names, countries and domains |
| M-0717 | University of Oslo | ? | ? | ? | 2 | M | Courses, lecture videos, detailed information for courses etc. for the University of Oslo (Norway). |
| M-2579 | University of Oslo | none | yes | no | 2 | M | Courses, lecture videos, detailed information for courses etc. for the University of Oslo (Norway) |
| M-0712 | UPC database | apiKey | ? | unknown | 2 | M+A | More than 1.5 million barcode numbers from all around the world. |
| M-2578 | UPC database | apiKey | yes | no | 2 | M+A | More than 1.5 million barcode numbers from all around the world |
| M-0710 | Urban Observatory | ? | ? | ? | 2 | M | The largest set of publicly available real time urban data in the UK. |
| M-2577 | Urban Observatory | none | no | no | 2 | M | The largest set of publicly available real time urban data in the UK |
| M-0132 | Warnely | ? | ? | ? | 1 | M | Composite travel-safety scores for 180 countries (FCDO + US State + GPI + WGI + live wire). |
| M-0657 | Wikidata | OAuth | ? | unknown | 2 | M+A | Collaboratively edited knowledge base operated by the Wikimedia Foundation. |
| M-2576 | Wikidata | OAuth | yes | no | 2 | M+A | Collaboratively edited knowledge base operated by the Wikimedia Foundation |
| M-0656 | Wikipedia | ? | ? | ? | 2 | M | Mediawiki Encyclopedia. |
| M-2575 | Wikipedia | none | yes | no | 2 | M | Mediawiki Encyclopedia |
| M-0432 | Yelp | OAuth | ? | unknown | 2 | M+A | Find Local Business. |
| M-2574 | Yelp | OAuth | yes | no | 2 | M+A | Find Local Business |

### 3.x Open Source Projects — 20 entri (no-auth 9, HTTPS-yes 9, auth-? 8)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1499 | Countly | ? | ? | ? | 2 | M | Countly web analytics. |
| M-2573 | Countly | none | no | no | 2 | M | Countly web analytics |
| M-1483 | Creative Commons Catalog | OAuth | ? | yes | 2 | M+A | Search among openly licensed and public domain works. |
| M-2572 | Creative Commons Catalog | OAuth | yes | yes | 2 | M+A | Search among openly licensed and public domain works |
| M-1460 | Datamuse | ? | ? | ? | 2 | M | Word-finding query engine. |
| M-2571 | Datamuse | none | yes | no | 2 | M | Word-finding query engine |
| M-1432 | Drupal.org | ? | ? | ? | 2 | M | Drupal.org. |
| M-2570 | Drupal.org | none | yes | no | 2 | M | Drupal.org |
| M-1407 | Evil Insult Generator | ? | ? | ? | 2 | M | Evil Insults. |
| M-2569 | Evil Insult Generator | none | yes | yes | 2 | M | Evil Insults |
| M-1329 | GitHub Contribution Chart Generator | ? | ? | ? | 2 | M | Create an image of your GitHub contributions. |
| M-2568 | GitHub Contribution Chart Generator | none | yes | yes | 2 | M | Create an image of your GitHub contributions |
| M-2010 | GitHub Profile README Generator | none | yes | yes | 1 | M | Generate an image for your GitHub Profile README |
| M-1328 | GitHub ReadMe Stats | ? | ? | ? | 2 | M | Add dynamically generated statistics to your GitHub profile ReadMe. |
| M-2567 | GitHub ReadMe Stats | none | yes | yes | 2 | M | Add dynamically generated statistics to your GitHub profile ReadMe |
| M-1125 | Metabase | ? | ? | ? | 2 | M | An open source Business Intelligence server to share data and analytics inside your company. |
| M-2566 | Metabase | none | yes | yes | 2 | M | An open source Business Intelligence server to share data and analytics inside your company |
| M-0157 | OpenSERP Cloud | apiKey | ? | no | 1 | M+A | Managed SERP API for Google, Bing, Yandex and more. Get live browser-rendered search results throug… |
| M-0868 | Shields | ? | ? | ? | 2 | M | Concise, consistent, and legible badges in SVG and raster format. |
| M-2565 | Shields | none | yes | no | 2 | M | Concise, consistent, and legible badges in SVG and raster format |

### 3.x Patent — 8 entri (no-auth 2, HTTPS-yes 4, auth-? 2)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1415 | EPO | OAuth | ? | unknown | 2 | M+A | European patent search system api. |
| M-2564 | EPO | OAuth | yes | no | 2 | M+A | European patent search system api |
| M-0980 | PatentsView | ? | ? | ? | 2 | M | API is intended to explore and visualize trends/patterns across the US innovation landscape. |
| M-2563 | PatentsView | none | yes | no | 2 | M | API is intended to explore and visualize trends/patterns across the US innovation landscape |
| M-0784 | TIPO | apiKey | ? | unknown | 2 | M+A | Taiwan patent search system api. |
| M-2562 | TIPO | apiKey | yes | no | 2 | M+A | Taiwan patent search system api |
| M-0697 | USPTO | ? | ? | ? | 2 | M | USA patent api services. |
| M-2561 | USPTO | none | yes | no | 2 | M | USA patent api services |

### 3.x Pemerintahan — 4 entri (no-auth 4, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-045 | Bahasa Daerah | none | ? | ? | 1 | ID | Data bahasa daerah di Indonesia. |
| ID-046 | Batik Indonesia | none | ? | ? | 1 | ID | BatiKita merupakan sebuah aplikasi yang dapat memberikan informasi mengenai motif batik, dengan mem… |
| ID-047 | Data BMKG | none | ? | ? | 1 | ID | Data terkini cuaca dan kejadian bencana di Indonesia. |
| ID-048 | Pahlawan Nasional Indonesia | none | ? | ? | 1 | ID | API daftar pahlawan Indonesia. Lihat dokumentasi untuk detail penggunaan. |

### 3.x Pendidikan — 13 entri (no-auth 13, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-006 | API Data Sekolah Indonesia | none | ? | ? | 1 | ID | Data Data Sekolah di Indonesia Lengkap. |
| ID-007 | API Data Sekolah Seluruh Indonesia | none | ? | ? | 1 | ID | Data lengkap sekolah di seluruh Indonesia yang mencakup jenjang pendidikan formal dan nonformal. |
| ID-008 | API KBBI Daring | none | ? | ? | 1 | ID | API untuk mendapatkan informasi Kata & Peribahasa berdasarkan Kamus Besar Bahasa Indonesia, data be… |
| ID-009 | API KBBI Luring | none | ? | ? | 1 | ID | Basis data lokal KBBI, Terdapat 115.978 data Kata, tersedia untuk MySQL, SQLite dan PostgreSQL. Jug… |
| ID-010 | Data Sekolah API | none | ? | ? | 1 | ID | Data Sekolah Negeri di Indonesia. |
| ID-011 | Hibersunda Undak Usuk Basa Sunda | none | ? | ? | 1 | ID | API Pencarian Kosa Kata dalam Undak Usuk Basa Sunda. |
| ID-012 | KBBI API | none | ? | ? | 1 | ID | Rest Api KBBI. |
| ID-013 | KBBI Complete REST API | none | ? | ? | 1 | ID | Alternatif API KBBI - hasil mirror aplikasi Android (tanpa web scraping). Informasi dan dokumentasi… |
| ID-014 | Kotonogi API | none | ? | ? | 1 | ID | API JSON statis yang menyediakan huruf Jepang seperti Hiragana, Katakana. Termasuk variasi dakuten,… |
| ID-015 | Maganghub API | none | ? | ? | 1 | ID | API untuk mengambil informasi program magang Kementerian Ketenagakerjaan Republik Indonesia. |
| ID-016 | New KBBI API | none | ? | ? | 1 | ID | KBBI API yang dilengkapi dengan lema, kelas kata dan arti secara lengkap. |
| ID-017 | Python 3 API wrapper PDDIKTI | none | ? | ? | 1 | ID | Python API wrapper, yang mengambil data dari web PDDIKTI, terdiri dari data Universitas, Program St… |
| ID-018 | Wikipedia API | none | ? | ? | 1 | ID | API untuk mendapatkan informasi yang digunakan dari Wikipedia. |

### 3.x Personality — 43 entri (no-auth 19, HTTPS-yes 21, auth-? 13)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1685 | Advice Slip | ? | ? | ? | 2 | M | Generate random advice slips. |
| M-2560 | Advice Slip | none | yes | no | 2 | M | Generate random advice slips |
| M-0385 | akshaykumar-rest | ? | ? | ? | 1 | M | Akshay Kumar for every HTTP status code. |
| M-2559 | Biriyani As A Service | none | yes | no | 1 | M | Biriyani images placeholder |
| M-1454 | Dev.to | apiKey | ? | unknown | 2 | M+A | Access Forem articles, users and other resources via API. |
| M-2558 | Dev.to | apiKey | yes | no | 2 | M+A | Access Forem articles, users and other resources via API |
| M-2557 | Dictum | none | yes | no | 1 | M | API to get access to the collection of the most inspiring expressions of mankind |
| M-1400 | FavQs.com | apiKey | ? | unknown | 2 | M+A | FavQs allows you to collect, discover and share your favorite quotes. |
| M-2556 | FavQs.com | apiKey | yes | no | 2 | M+A | FavQs allows you to collect, discover and share your favorite quotes |
| M-2555 | FOAAS | none | no | no | 1 | M | Fuck Off As A Service |
| M-2554 | Forismatic | none | no | no | 1 | M | Inspirational Quotes |
| M-0205 | Human Design Hub | apiKey | ? | no | 1 | M+A | Human Design bodygraph, transit, compatibility, and penta calculations. |
| M-1264 | icanhazdadjoke | ? | ? | ? | 2 | M | The largest selection of dad jokes on the internet. |
| M-2553 | icanhazdadjoke | none | yes | no | 2 | M | The largest selection of dad jokes on the internet |
| M-0383 | Indian Quotes | ? | ? | ? | 1 | M | Curated quotes from India&#x27;s most successful entrepreneurs. |
| M-2552 | Inspiration | none | yes | yes | 1 | M | Motivational and Inspirational quotes |
| M-0353 | Joke Father | ? | ? | ? | 1 | M | Ultimate collection of dad jokes. |
| M-1193 | kanye.rest | ? | ? | ? | 2 | M | REST API for random Kanye West quotes. |
| M-2551 | kanye.rest | none | yes | yes | 2 | M | REST API for random Kanye West quotes |
| M-0429 | kimiquotes | ? | ? | ? | 2 | M | Team radio and interview quotes by Finnish F1 legend Kimi Räikkönen. |
| M-2550 | kimiquotes | none | yes | yes | 2 | M | Team radio and interview quotes by Finnish F1 legend Kimi Räikkönen |
| M-1136 | Medium | OAuth | ? | unknown | 2 | M+A | Community of readers and writers offering unique perspectives on ideas. |
| M-2549 | Medium | OAuth | yes | no | 2 | M+A | Community of readers and writers offering unique perspectives on ideas |
| M-2548 | Programming Quotes | none | yes | no | 1 | M | Programming Quotes API for open source projects |
| M-2547 | Quotable Quotes | none | yes | no | 1 | M | Quotable is a free, open source quotations API |
| M-2546 | Quote Garden | none | yes | no | 1 | M | REST API for more than 5000 famous quotes |
| M-2545 | quoteclear | none | yes | yes | 1 | M | Ever-growing list of James Clear quotes from the 3-2-1 Newsletter |
| M-0351 | Quoterism | ? | ? | ? | 1 | M | The Web&#x27;s Largest Collection of Human Inspiration. |
| M-0927 | Quotes on Design | ? | ? | ? | 2 | M | Inspirational Quotes. |
| M-2544 | Quotes on Design | none | yes | no | 2 | M | Inspirational Quotes |
| M-0268 | Sentino Personality API | apiKey | ? | no | 1 | M+A | AI-powered personality profiling and psychology analysis using NLP and Big 5, NEO, HEXACO, DISC inv… |
| M-0830 | Stoicism Quote | ? | ? | ? | 2 | M | Quotes about Stoicism. |
| M-2543 | Stoicism Quote | none | yes | no | 2 | M | Quotes about Stoicism |
| M-0791 | They Said So Quotes | ? | ? | ? | 2 | M | Quotes Trusted by many fortune brands around the world. |
| M-2542 | They Said So Quotes | none | yes | no | 2 | M | Quotes Trusted by many fortune brands around the world |
| M-0774 | Traitify | ? | ? | ? | 2 | M | Assess, collect and analyze Personality. |
| M-2541 | Traitify | none | yes | no | 2 | M | Assess, collect and analyze Personality |
| M-0726 | Udemy(instructor) | apiKey | ? | unknown | 2 | M+A | API for instructors on Udemy. |
| M-2540 | Udemy(instructor) | apiKey | yes | no | 2 | M+A | API for instructors on Udemy |
| M-2539 | Vadivelu HTTP Codes | none | yes | no | 1 | M | On demand HTTP Codes with images |
| M-0253 | Vedika | apiKey | ? | yes | 1 | M+A | AI-powered Vedic astrology API with birth charts, compatibility, doshas, AI chatbot in 22 languages. |
| M-0639 | Zen Quotes | ? | ? | ? | 2 | M | Large collection of Zen quotes for inspiration. |
| M-2538 | Zen Quotes | none | yes | yes | 2 | M | Large collection of Zen quotes for inspiration |

### 3.x Phone — 17 entri (no-auth 1, HTTPS-yes 8, auth-? 1)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1695 | Abstract Phone Validation | apiKey | ? | yes | 2 | M+A | Validate phone numbers, carrier, and line type. 100 free requests on signup. |
| M-2537 | Abstract Phone Validation | apiKey | yes | yes | 2 | M+A | Validate phone numbers globally |
| M-2536 | apilayer numverify | apiKey | yes | no | 1 | M+A | Phone number validation |
| M-0156 | CheckThatPhone | apiKey | ? | unknown | 1 | M+A | Real-time phone validation API for US &amp; Canada: carrier and line type from live carrier data, p… |
| M-1536 | Cloudmersive Validate | apiKey | ? | yes | 4 | M+A | Validate international phone numbers. |
| M-2535 | Cloudmersive Validate | apiKey | yes | yes | 4 | M+A | Validate international phone numbers |
| M-0192 | MobileAPI | apiKey | ? | yes | 1 | M+A | Smartphone, tablet, and wearable device specifications. |
| M-0578 | NumlookupAPI | apiKey | ? | yes | 2 | M+A | Worldwide Phone Number Lookup &amp; Verification API. |
| M-2009 | NumlookupAPI | apiKey | yes | yes | 2 | M+A | Worldwide Phone Number Lookup &amp; Verification API |
| M-0973 | Phone Specification | ? | ? | ? | 2 | M | Rest Api for Phone specifications. |
| M-2534 | Phone Specification | none | yes | yes | 2 | M | Rest Api for Phone specifications |
| M-0519 | Proweblook Phone Number Checker | apiKey | ? | yes | 2 | M+A | Phone number validation. |
| M-2008 | Proweblook Phone Number Checker | apiKey | yes | yes | 2 | M+A | Phone number validation |
| M-0518 | Proweblook Whatsapp Contact Checker | apiKey | ? | yes | 2 | M+A | Whatsapp number validation. |
| M-2007 | Proweblook Whatsapp Contact Checker | apiKey | yes | yes | 2 | M+A | Whatsapp number validation |
| M-0689 | Veriphone | apiKey | ? | yes | 2 | M+A | Phone number validation &amp; carrier lookup. |
| M-2533 | Veriphone | apiKey | yes | yes | 2 | M+A | Phone number validation &amp; carrier lookup |

### 3.x Photography — 64 entri (no-auth 6, HTTPS-yes 29, auth-? 4)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-2532 | apilayer screenshotlayer | none | yes | no | 1 | M | URL 2 Image |
| M-1659 | APITemplate.io | apiKey | ? | yes | 2 | M+A | Dynamically generate images and PDFs from templates with a simple API. |
| M-2531 | APITemplate.io | apiKey | yes | yes | 2 | M+A | Dynamically generate images and PDFs from templates with a simple API |
| M-2530 | Bruzu | apiKey | yes | yes | 1 | M+A | Image generation with query string |
| M-0273 | Change Image Background API | apiKey | ? | yes | 1 | M+A | This API helps you change the background of any image. |
| M-0454 | CheetahO | apiKey | ? | unknown | 2 | M+A | Photo optimization and resize. |
| M-2529 | CheetahO | apiKey | yes | no | 2 | M+A | Photo optimization and resize |
| M-0246 | Convert Images to PDF API | apiKey | ? | yes | 1 | M+A | Convert any image to a PDF without losing quality with one API call. |
| M-1469 | Dagpi | apiKey | ? | unknown | 2 | M+A | Image manipulation and processing. |
| M-2528 | Dagpi | apiKey | yes | no | 2 | M+A | Image manipulation and processing |
| M-0543 | Duply | apiKey | ? | yes | 2 | M+A | Generate, Edit, Scale and Manage Images and Videos Smarter &amp; Faster. |
| M-2527 | Duply | apiKey | yes | yes | 2 | M+A | Generate, Edit, Scale and Manage Images and Videos Smarter &amp; Faster |
| M-1427 | DynaPictures | apiKey | ? | yes | 2 | M+A | Generate Hundreds of Personalized Images in Minutes. |
| M-2526 | DynaPictures | apiKey | yes | yes | 2 | M+A | Generate Hundreds of Personalized Images in Minutes |
| M-1383 | Flickr | OAuth | ? | unknown | 2 | M+A | Flickr Services. |
| M-2525 | Flickr | OAuth | yes | no | 2 | M+A | Flickr Services |
| M-0365 | Generate Image Thumbnails API | apiKey | ? | yes | 1 | M+A | Generate and optimise Image Thumbnails from any image with this API and save hours of image editing. |
| M-1334 | Getty Images | OAuth | ? | unknown | 2 | M+A | Build applications using the world&#x27;s most powerful imagery. |
| M-2524 | Getty Images | OAuth | yes | no | 2 | M+A | Build applications using the world&#x27;s most powerful imagery |
| M-2523 | Gfycat | OAuth | yes | no | 1 | M+A | Jiffier GIFs |
| M-1331 | Giphy | apiKey | ? | unknown | 2 | M+A | Get all your gifs. |
| M-2522 | Giphy | apiKey | yes | no | 2 | M+A | Get all your gifs |
| M-1312 | Google Photos | OAuth | ? | unknown | 2 | M+A | Integrate Google Photos with your apps or devices. |
| M-2521 | Google Photos | OAuth | yes | no | 2 | M+A | Integrate Google Photos with your apps or devices |
| M-2129 | Image Upload | apiKey | yes | no | 1 | M+A | Image Optimization |
| M-1248 | Imgur | OAuth | ? | unknown | 2 | M+A | Images. |
| M-2520 | Imgur | OAuth | yes | no | 2 | M+A | Images |
| M-2519 | Imsea | none | yes | no | 1 | M | Free image search |
| M-1163 | Lorem Picsum | ? | ? | ? | 2 | M | Images from Unsplash. |
| M-2518 | Lorem Picsum | none | yes | no | 2 | M | Images from Unsplash |
| M-1062 | ObjectCut | apiKey | ? | yes | 2 | M+A | Image Background removal. |
| M-2517 | ObjectCut | apiKey | yes | yes | 2 | M+A | Image Background removal |
| M-0007 | Pexafy Stock Photos | apiKey | ? | yes | 1 | M+A | Semantic image search across free stock photo sources (Unsplash, Pexels, Pixabay &amp; more), one u… |
| M-0441 | Pexels | apiKey | ? | yes | 2 | M+A | Free Stock Photos and Videos. |
| M-2516 | Pexels | apiKey | yes | yes | 2 | M+A | Free Stock Photos and Videos |
| M-0972 | PhotoRoom | apiKey | ? | unknown | 2 | M+A | Remove background from images. |
| M-2515 | PhotoRoom | apiKey | yes | no | 2 | M+A | Remove background from images |
| M-0967 | Pixabay | apiKey | ? | unknown | 2 | M+A | Photography. |
| M-2514 | Pixabay | apiKey | yes | no | 2 | M+A | Photography |
| M-0117 | PixelVault | apiKey | ? | no | 1 | M+A | Agent-first image hosting with instant CDN URLs. |
| M-0963 | PlaceKeanu | ? | ? | ? | 2 | M | Resizable Keanu Reeves placeholder images with grayscale and young Keanu options. |
| M-2513 | PlaceKeanu | none | yes | no | 2 | M | Resizable Keanu Reeves placeholder images with grayscale and young Keanu options |
| M-0254 | Poof | apiKey | ? | yes | 1 | M+A | Image &amp; video background removal API. |
| M-0910 | Readme typing SVG | ? | ? | ? | 2 | M | Customizable typing and deleting text SVG. |
| M-2512 | Readme typing SVG | none | yes | no | 2 | M | Customizable typing and deleting text SVG |
| M-0329 | Remove Background from Images API | apiKey | ? | yes | 1 | M+A | This API helps you remove background from any image. |
| M-0902 | Remove.bg | apiKey | ? | unknown | 2 | M+A | Image Background removal. |
| M-2511 | Remove.bg | apiKey | yes | no | 2 | M+A | Image Background removal |
| M-0898 | ReSmush.it | ? | ? | ? | 2 | M | Photo optimization. |
| M-2510 | ReSmush.it | none | no | no | 2 | M | Photo optimization |
| M-0239 | ShotOG | apiKey | ? | yes | 1 | M+A | Open-source OG image generation with 8 templates, custom fonts, and batch generation. |
| M-0864 | shutterstock | OAuth | ? | unknown | 2 | M+A | Stock Photos and Videos. |
| M-2509 | shutterstock | OAuth | yes | no | 2 | M+A | Stock Photos and Videos |
| M-0862 | Sirv | apiKey | ? | unknown | 2 | M+A | Image management solutions like optimization, manipulation, hosting. |
| M-2508 | Sirv | apiKey | yes | no | 2 | M+A | Image management solutions like optimization, manipulation, hosting |
| M-0267 | Smart Adaptive Ultra-Fast Image Compressor &amp; Converter | apiKey | ? | yes | 1 | M+A | Compress, convert, and optimize images automatically with adaptive AI tuning. |
| M-0505 | Templated | apiKey | ? | yes | 2 | M+A | Generate images and PDFs with a simple API. Design in a Canva-like editor and render images with co… |
| M-2006 | Templated | apiKey | yes | yes | 2 | M+A | Generate images and PDFs with a simple API. Design in a Canva-like editor and render images with co… |
| M-0714 | Unsplash | OAuth | ? | unknown | 2 | M+A | Photography. |
| M-2507 | Unsplash | OAuth | yes | no | 2 | M+A | Photography |
| M-0680 | Wallhaven | apiKey | ? | unknown | 2 | M+A | Wallpapers. |
| M-2506 | Wallhaven | apiKey | yes | no | 2 | M+A | Wallpapers |
| M-0667 | Webdam | OAuth | ? | unknown | 2 | M+A | Images. |
| M-2505 | Webdam | OAuth | yes | no | 2 | M+A | Images |

### 3.x Podcasts — 11 entri (no-auth 1, HTTPS-yes 4, auth-? 1)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0619 | iTunes | ? | ? | ? | 2 | M | Apple Podcasts Directory. |
| M-2005 | iTunes | none | yes | no | 2 | M | Apple Podcasts Directory |
| M-0120 | Listen Notes Podcast API | apiKey | ? | yes | 1 | M+A | Search podcasts and episodes, fetch metadata, get recommendations, and access audience insights. RE… |
| M-0159 | Particle | apiKey | ? | no | 1 | M+A | Podcast intelligence: podcast &amp; episode search, transcripts, speakers, entity mentions, sponsor… |
| M-0614 | PodcastIndex | apiKey | ? | unknown | 2 | M+A | Get details on podcasts &amp; episodes, Podcast Search. |
| M-2004 | PodcastIndex | apiKey | yes | no | 2 | M+A | Get details on podcasts &amp; episodes, Podcast Search |
| M-0175 | Podchaser \| Podcast Data API | apiKey | ? | unknown | 1 | M+A | The podcast API for discovery and insights. Access 6M+ podcasts with audience demographics, transcr… |
| M-0612 | Spotify | OAuth | ? | unknown | 4 | M+A | Get details on podcasts &amp; episodes. |
| M-2003 | Spotify | OAuth | yes | no | 4 | M+A | Get details on podcasts &amp; episodes |
| M-0610 | Taddy Podcasts | apiKey | ? | yes | 2 | M+A | Get details on podcasts &amp; episodes, Podcast &amp; Episode Search, Webhook notifications. |
| M-2002 | Taddy Podcasts | apiKey | yes | yes | 2 | M+A | Get details on podcasts &amp; episodes, Podcast &amp; Episode Search, Webhook notifications |

### 3.x Programming — 19 entri (no-auth 5, HTTPS-yes 9, auth-? 4)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0122 | CatchDoms Expired Domains API | apiKey | ? | yes | 1 | M+A | Expired domains API for SEOs, domain investors and drop-catchers: live auctions from 22 platforms -… |
| M-1531 | Codeforces | apiKey | ? | unknown | 2 | M+A | Get access to Codeforces data. |
| M-2504 | Codeforces | apiKey | yes | no | 2 | M+A | Get access to Codeforces data |
| M-0139 | Expired Domains API \| Karma.Domains | OAuth | ? | unknown | 1 | M+A | Expired Domains API for SEO Experts and Agencies. |
| M-0450 | Hackerearth | apiKey | ? | unknown | 3 | M+A | For compiling and running code in several languages. |
| M-1297 | Hackerearth | apiKey | ? | unknown | 3 | M+A | For compiling and running code in several languages. |
| M-2503 | Hackerearth | apiKey | yes | no | 3 | M+A | For compiling and running code in several languages |
| M-0287 | JMESPath | ? | ? | ? | 1 | M | Run JMESPath queries on JSON data for filtering, transforming, and extracting results. |
| M-1198 | Judge0 CE | apiKey | ? | unknown | 2 | M+A | Online code execution system. |
| M-2502 | Judge0 CE | apiKey | yes | no | 2 | M+A | Online code execution system |
| M-2501 | KONTESTS | none | yes | no | 1 | M | For upcoming and ongoing competitive coding contests |
| M-2001 | Let&#x27;s Count | none | yes | no | 1 | M | Create, retrieve, update, increment, and decrement counters identified by namespace and key |
| M-2500 | Mintlify | apiKey | yes | yes | 1 | M+A | For programmatically generating documentation for code |
| M-0290 | PHPhub | ? | ? | ? | 1 | M | PHP syntax checker. |
| M-0482 | Pythonium | ? | ? | ? | 2 | M | Validate Python code syntax. |
| M-2000 | Pythonium | none | yes | no | 2 | M | Validate Python code syntax |
| M-0507 | Softwium | ? | ? | ? | 2 | M | Validate SQL queries. |
| M-1999 | Softwium | none | yes | no | 2 | M | Validate SQL queries |
| M-1998 | Volca | none | yes | no | 1 | M | List of programming languages and technologies |

### 3.x Science & Math — 65 entri (no-auth 30, HTTPS-yes 31, auth-? 25)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1652 | arcsecond.io | apiKey | ? | unknown | 2 | M+A | Multiple astronomy data sources. |
| M-2499 | arcsecond.io | apiKey | yes | no | 2 | M+A | Multiple astronomy data sources |
| M-0457 | arXiv | ? | ? | ? | 2 | M | Curated research-sharing platform: physics, mathematics, quantitative finance, and economics. |
| M-2498 | arXiv | none | yes | no | 2 | M | Curated research-sharing platform: physics, mathematics, quantitative finance, and economics |
| M-0363 | Bootprint | ? | ? | ? | 1 | M | Random facts and images of space. |
| M-0174 | CodeCogs | ? | ? | ? | 1 | M | Generate LaTeX equations as PNG, SVG, and GIF images. |
| M-1504 | CORE | apiKey | ? | unknown | 2 | M+A | Access the world&#x27;s Open Access research papers. |
| M-2497 | CORE | apiKey | yes | no | 2 | M+A | Access the world&#x27;s Open Access research papers |
| M-1354 | GBIF | ? | ? | ? | 2 | M | Global Biodiversity Information Facility. |
| M-2496 | GBIF | none | yes | yes | 2 | M | Global Biodiversity Information Facility |
| M-1259 | iDigBio | ? | ? | ? | 2 | M | Access millions of museum specimens from organizations around the world. |
| M-2495 | iDigBio | none | yes | no | 2 | M | Access millions of museum specimens from organizations around the world |
| M-1239 | inspirehep.net | ? | ? | ? | 2 | M | High Energy Physics info. system. |
| M-2494 | inspirehep.net | none | yes | no | 2 | M | High Energy Physics info. system |
| M-1218 | isEven (humor) | ? | ? | ? | 2 | M | Check if a number is even. |
| M-2493 | isEven (humor) | none | yes | no | 2 | M | Check if a number is even |
| M-1217 | ISRO | ? | ? | ? | 2 | M | ISRO Space Crafts Information. |
| M-2492 | ISRO | none | yes | no | 2 | M | ISRO Space Crafts Information |
| M-1997 | ISRO Statistics | none | yes | yes | 1 | M | ISRO Launches and Spacecrafts details |
| M-1215 | ITIS | ? | ? | ? | 2 | M | Integrated Taxonomic Information System. |
| M-2491 | ITIS | none | yes | no | 2 | M | Integrated Taxonomic Information System |
| M-1177 | Launch Library 2 | ? | ? | ? | 2 | M | Spaceflight launches and events database. |
| M-2490 | Launch Library 2 | none | yes | yes | 2 | M | Spaceflight launches and events database |
| M-1139 | Materials Platform for Data Science | apiKey | ? | no | 2 | M+A | Curated experimental data for materials science. |
| M-2489 | Materials Platform for Data Science | apiKey | yes | no | 2 | M+A | Curated experimental data for materials science |
| M-2488 | Minor Planet Center | none | no | no | 1 | M | Asterank.com Information |
| M-0024 | Moonlora | ? | ? | ? | 1 | M | Moon phases, illumination, moon signs, full/new moon dates (1900–2100), moonrise/moonset by coordin… |
| M-1097 | NASA | ? | ? | ? | 2 | M | NASA data, including imagery. |
| M-2487 | NASA | none | yes | no | 2 | M | NASA data, including imagery |
| M-1096 | NASA ADS | OAuth | ? | yes | 2 | M+A | NASA Astrophysics Data System. |
| M-2486 | NASA ADS | OAuth | yes | yes | 2 | M+A | NASA Astrophysics Data System |
| M-1080 | Newton | ? | ? | ? | 2 | M | Symbolic and Arithmetic Math Calculator. |
| M-2485 | Newton | none | yes | no | 2 | M | Symbolic and Arithmetic Math Calculator |
| M-1074 | Noctua | ? | ? | ? | 2 | M | REST API used to access NoctuaSky features. |
| M-2484 | Noctua | none | yes | no | 2 | M | REST API used to access NoctuaSky features |
| M-1064 | Numbers | apiKey | ? | no | 2 | M+A | Number of the day, random number, number facts and anything else you want to do with numbers. |
| M-2483 | Numbers | none | no | no | 2 | M | Facts about numbers |
| M-2482 | Ocean Facts | none | yes | no | 1 | M | Facts pertaining to the physical science of Oceanography |
| M-2481 | Open Notify | none | no | no | 1 | M | ISS astronauts, current location, etc |
| M-1004 | Open Science Framework | OAuth | ? | unknown | 2 | M+A | Repository and archive for study designs, research materials, data, manuscripts, etc. |
| M-2480 | Open Science Framework | none | yes | no | 2 | M | Repository and archive for study designs, research materials, data, manuscripts, etc |
| M-0015 | OrbitalWiki | ? | ? | ? | 1 | M | Catalog of 16,000+ satellites with the source cited for every field: orbital elements, operators, N… |
| M-1996 | Prime Number | none | yes | yes | 1 | M | Check if a number(s) is prime, or query a list of prime numbers |
| M-0936 | Purple Air | ? | ? | ? | 2 | M | Real Time Air Quality Monitoring. |
| M-2479 | Purple Air | none | yes | no | 2 | M | Real Time Air Quality Monitoring |
| M-2478 | Remote Calc | none | yes | yes | 1 | M | Decodes base64 encoding and parses it to return a solution to the calculation in JSON |
| M-0466 | Satellite Passes | ? | ? | ? | 2 | M | Find satellite passes. |
| M-1952 | Satellite Passes | none | yes | yes | 2 | M | Find satellite passes |
| M-0870 | SHARE | ? | ? | ? | 2 | M | A free, open, dataset about research and scholarly activities. |
| M-2477 | SHARE | none | yes | no | 2 | M | A free, open, dataset about research and scholarly activities |
| M-0846 | SpaceX | ? | ? | ? | 2 | M | Company, vehicle, launchpad and launch data. |
| M-2476 | SpaceX | none | yes | no | 2 | M | Company, vehicle, launchpad and launch data |
| M-0823 | Sunrise and Sunset | ? | ? | ? | 2 | M | Sunset and sunrise times for a given latitude and longitude. |
| M-2475 | Sunrise and Sunset | none | yes | no | 2 | M | Sunset and sunrise times for a given latitude and longitude |
| M-0786 | Times Adder | ? | ? | ? | 2 | M | With this API you can add each of the times introduced in the array sent. |
| M-2474 | Times Adder | none | yes | no | 2 | M | With this API you can add each of the times introduced in the array sent |
| M-0434 | TLE | ? | ? | ? | 2 | M | Satellite information. |
| M-2473 | TLE | none | yes | no | 2 | M | Satellite information |
| M-0699 | USGS Earthquake Hazards Program | ? | ? | ? | 2 | M | Earthquakes data real-time. |
| M-2472 | USGS Earthquake Hazards Program | none | yes | no | 2 | M | Earthquakes data real-time |
| M-0698 | USGS Water Services | ? | ? | ? | 2 | M | Water quality and level info for rivers and lakes. |
| M-2471 | USGS Water Services | none | yes | no | 2 | M | Water quality and level info for rivers and lakes |
| M-0648 | World Bank | ? | ? | ? | 2 | M | World Data. |
| M-2470 | World Bank | none | yes | no | 2 | M | World Data |
| M-2469 | xMath | none | yes | yes | 1 | M | Random mathematical expressions |

### 3.x Security — 86 entri (no-auth 16, HTTPS-yes 41, auth-? 16)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1657 | Application Environment Verification | apiKey | ? | yes | 2 | M+A | Android library and API to verify the safety of user devices, detect rooted devices and other risks. |
| M-2468 | Application Environment Verification | apiKey | yes | yes | 2 | M+A | Android library and API to verify the safety of user devices, detect rooted devices and other risks |
| M-0220 | ArkForge Trust Layer | apiKey | ? | yes | 1 | M+A | Cryptographic proof API for HTTP exchanges — Ed25519, RFC 3161, and Sigstore Rekor attestation. |
| M-1621 | BinaryEdge | apiKey | ? | yes | 2 | M+A | Provide access to BinaryEdge 40fy scanning platform. |
| M-2467 | BinaryEdge | apiKey | yes | yes | 2 | M+A | Provide access to BinaryEdge 40fy scanning platform |
| M-1612 | BitWarden | OAuth | ? | unknown | 2 | M+A | Best open-source password manager. |
| M-2466 | BitWarden | OAuth | yes | no | 2 | M+A | Best open-source password manager |
| M-1601 | Botd | apiKey | ? | yes | 2 | M+A | Botd is a browser library for JavaScript bot detection. |
| M-2465 | Botd | apiKey | yes | yes | 2 | M+A | Botd is a browser library for JavaScript bot detection |
| M-1586 | Bugcrowd | apiKey | ? | unknown | 2 | M+A | Bugcrowd API for interacting and tracking the reported issues programmatically. |
| M-2464 | Bugcrowd | apiKey | yes | no | 2 | M+A | Bugcrowd API for interacting and tracking the reported issues programmatically |
| M-1573 | Censys | apiKey | ? | no | 2 | M+A | Search engine for Internet connected host and devices. |
| M-2463 | Censys | apiKey | yes | no | 2 | M+A | Search engine for Internet connected host and devices |
| M-0602 | Classify | ? | ? | ? | 2 | M | Encrypting &amp; decrypting text messages. |
| M-2462 | Classify | none | yes | yes | 2 | M | Encrypting &amp; decrypting text messages |
| M-0199 | ClawSearch | ? | ? | ? | 1 | M | Security-first search engine API for AI agent skills with Trust Score. |
| M-1507 | Complete Criminal Checks | apiKey | ? | yes | 2 | M+A | Provides data of offenders from all U.S. States and Puerto Rico. |
| M-2461 | Complete Criminal Checks | apiKey | yes | yes | 2 | M+A | Provides data of offenders from all U.S. States and Pureto Rico |
| M-2460 | CRXcavator | apiKey | yes | no | 1 | M+A | Chrome extension risk scoring |
| M-0121 | Defend Network | ? | ? | ? | 1 | M | Free no-auth JSON feed of exploited CVEs with CVSS, EPSS and CISA KEV status. |
| M-2459 | Dehash.lt | none | yes | no | 1 | M | Hash decryption MD5, SHA1, SHA3, SHA256, SHA384, SHA512 |
| M-0082 | DomScan | apiKey | ? | yes | 1 | M+A | Domain, DNS, WHOIS/RDAP, TLS, email, brand and web intelligence. |
| M-1419 | EmailRep | ? | ? | ? | 2 | M | Email address threat and risk prediction. |
| M-2458 | EmailRep | none | yes | no | 2 | M | Email address threat and risk prediction |
| M-1414 | Escape | ? | ? | ? | 2 | M | An API for escaping different kind of queries. |
| M-2457 | Escape | none | yes | no | 2 | M | An API for escaping different kind of queries |
| M-0292 | FilterLists | ? | ? | ? | 2 | M | Lists of filters for adblockers and firewalls. |
| M-2456 | FilterLists | none | yes | no | 2 | M | Lists of filters for adblockers and firewalls |
| M-1386 | FingerprintJS Pro | apiKey | ? | yes | 2 | M+A | Fraud detection API offering highly accurate browser fingerprinting. |
| M-2455 | FingerprintJS Pro | apiKey | yes | yes | 2 | M+A | Fraud detection API offering highly accurate browser fingerprinting |
| M-1372 | FraudLabs Pro | apiKey | ? | unknown | 2 | M+A | Screen order information using AI to detect frauds. |
| M-2454 | FraudLabs Pro | apiKey | yes | no | 2 | M+A | Screen order information using AI to detect frauds |
| M-1362 | FullHunt | apiKey | ? | unknown | 2 | M+A | Searchable attack surface database of the entire internet. |
| M-2453 | FullHunt | apiKey | yes | no | 2 | M+A | Searchable attack surface database of the entire internet |
| M-0291 | GitGuardian | apiKey | ? | no | 2 | M+A | Scan files for secrets (API Keys, database credentials). |
| M-2452 | GitGuardian | apiKey | yes | no | 2 | M+A | Scan files for secrets (API Keys, database credentials) |
| M-1303 | GreyNoise | apiKey | ? | unknown | 2 | M+A | Query IPs in the GreyNoise dataset and retrieve a subset of the full IP context data. |
| M-2451 | GreyNoise | apiKey | yes | no | 2 | M+A | Query IPs in the GreyNoise dataset and retrieve a subset of the full IP context data |
| M-1295 | HackerOne | apiKey | ? | unknown | 2 | M+A | The industry’s first hacker API that helps increase productivity towards creative bug bounty huntin… |
| M-2450 | HackerOne | apiKey | yes | no | 2 | M+A | The industry’s first hacker API that helps increase productivity towards creative bug bounty hunting |
| M-2449 | Hashable | none | yes | yes | 1 | M | A REST API to access high level cryptographic functions and methods |
| M-1289 | HaveIBeenPwned | apiKey | ? | unknown | 2 | M+A | Passwords which have previously been exposed in data breaches. |
| M-2448 | HaveIBeenPwned | apiKey | yes | no | 2 | M+A | Passwords which have previously been exposed in data breaches |
| M-1236 | Intelligence X | apiKey | ? | unknown | 2 | M+A | Perform OSINT via Intelligence X. |
| M-2447 | Intelligence X | apiKey | yes | no | 2 | M+A | Perform OSINT via Intelligence X |
| M-1927 | IntelOwl | none | yes | no | 1 | M | Manage your Threat Intelligence at scale |
| M-0172 | IPASIS | apiKey | ? | yes | 1 | M+A | Bot detection and fraud prevention API with IP reputation and email validation. |
| M-0298 | LeakInsight | apiKey | ? | unknown | 1 | M+A | Find leaked or exposed credentials by email, username, phone, domain, hash, or breach origin. |
| M-1166 | LoginRadius | apiKey | ? | yes | 2 | M+A | Managed User Authentication Service. |
| M-2446 | LoginRadius | apiKey | yes | yes | 2 | M+A | Managed User Authentication Service |
| M-1118 | Microsoft Security Response Center (MSRC) | ? | ? | ? | 2 | M | Programmatic interfaces to engage with the Microsoft Security Response Center (MSRC). |
| M-2445 | Microsoft Security Response Center (MSRC) | none | yes | no | 2 | M | Programmatic interfaces to engage with the Microsoft Security Response Center (MSRC) |
| M-1105 | Mozilla http scanner | ? | ? | ? | 2 | M | Mozilla observatory http scanner. |
| M-2444 | Mozilla http scanner | none | yes | no | 2 | M | Mozilla observatory http scanner |
| M-1104 | Mozilla tls scanner | ? | ? | ? | 2 | M | Mozilla observatory tls scanner. |
| M-2443 | Mozilla tls scanner | none | yes | no | 2 | M | Mozilla observatory tls scanner |
| M-1092 | National Vulnerability Database | ? | ? | ? | 2 | M | U.S. National Vulnerability Database. |
| M-2442 | National Vulnerability Database | none | yes | no | 2 | M | U.S. National Vulnerability Database |
| M-0088 | NetAPI | ? | ? | ? | 1 | M | Domain data API: compromised domain/IP checks, TLD stats, Top 1M ranks, new-domain search and domai… |
| M-0051 | Opsis | apiKey | ? | no | 1 | M+A | Check which of 1,000+ sites an email address or username is registered on, with profile details and… |
| M-0581 | OWASP ZAP | ? | ? | ? | 2 | M | Automated security testing API for web apps. |
| M-1995 | OWASP ZAP | none | yes | no | 2 | M | Automated security testing API for web apps |
| M-0982 | Passwordinator | ? | ? | ? | 2 | M | Generate random passwords of varying complexities. |
| M-2441 | Passwordinator | none | yes | yes | 2 | M | Generate random passwords of varying complexities |
| M-0974 | PhishStats | ? | ? | ? | 2 | M | Phishing database. |
| M-2440 | PhishStats | none | yes | no | 2 | M | Phishing database |
| M-0171 | Portscan | ? | ? | ? | 1 | M | Scans the requesting client&#x27;s IP for open TCP ports with fast or deep modes on IPv4/IPv6. |
| M-0944 | Privacy.com | apiKey | ? | unknown | 2 | M+A | Generate merchant-specific and one-time use credit card numbers that link back to your bank. |
| M-2439 | Privacy.com | apiKey | yes | no | 2 | M+A | Generate merchant-specific and one-time use credit card numbers that link back to your bank |
| M-0938 | Pulsedive | apiKey | ? | unknown | 2 | M+A | Scan, search and collect threat intelligence data in real-time. |
| M-2438 | Pulsedive | apiKey | yes | no | 2 | M+A | Scan, search and collect threat intelligence data in real-time |
| M-0436 | SecurityTrails | apiKey | ? | unknown | 2 | M+A | Domain and IP related information such as current and historical WHOIS and DNS records. |
| M-2437 | SecurityTrails | apiKey | yes | no | 2 | M+A | Domain and IP related information such as current and historical WHOIS and DNS records |
| M-0866 | Shodan | apiKey | ? | unknown | 2 | M+A | Search engine for Internet connected devices. |
| M-2436 | Shodan | apiKey | yes | no | 2 | M+A | Search engine for Internet connected devices |
| M-0841 | Spyse | apiKey | ? | unknown | 2 | M+A | Access data on all Internet assets and build powerful attack surface management applications. |
| M-2435 | Spyse | apiKey | yes | no | 2 | M+A | Access data on all Internet assets and build powerful attack surface management applications |
| M-2434 | Threat Jammer | apiKey | yes | no | 1 | M+A | Risk scoring service from curated threat intelligence data |
| M-0721 | UK Police | ? | ? | ? | 2 | M | UK Police data. |
| M-2433 | UK Police | none | yes | no | 2 | M | UK Police data |
| M-0224 | Virus and Malware Scan API by attachmentAV | apiKey | ? | no | 1 | M+A | Scan files for viruses, worms, trojans, ransomware, and other kinds of malware by sending them to t… |
| M-2432 | Virushee | none | yes | yes | 1 | M | Virushee file/data scanning |
| M-0683 | VulDB | apiKey | ? | unknown | 2 | M+A | VulDB API allows to initiate queries for one or more items along with transactional bots. |
| M-2431 | VulDB | apiKey | yes | no | 2 | M+A | VulDB API allows to initiate queries for one or more items along with transactional bots |
| M-0516 | Whoisfreaks | apiKey | ? | no | 2 | M+A | Domain and DNS related information that will equip organizaion with comprehensive threat intelligen… |
| M-1994 | Whoisfreaks | apiKey | yes | no | 2 | M+A | Domain and DNS related information that will equip organizaion with comprehensive threat intelligen… |

### 3.x Serba Guna — 3 entri (no-auth 3, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-077 | Akuari Api | none | ? | ? | 1 | ID | Kumpulan api kebutuhan bot, dan beberapa api:  Visitor api, Cek ip api, Cek Website Hidup atau tida… |
| ID-078 | KyioAPI | none | ? | ? | 1 | ID | API infrastruktur berkinerja tinggi untuk developer modern, dengan lebih dari 209 endpoint untuk ge… |
| ID-079 | Ryzumi API | none | ? | ? | 1 | ID | Menyediakan API gratis untuk pengembangan aplikasi maupun bot, disertai dengan dokumentasi lengkap … |

### 3.x Shopping — 39 entri (no-auth 0, HTTPS-yes 19, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1627 | Best Buy | apiKey | ? | unknown | 2 | M+A | Products, Buying Options, Categories, Recommendations, Stores and Commerce. |
| M-2430 | Best Buy | apiKey | yes | no | 2 | M+A | Products, Buying Options, Categories, Recommendations, Stores and Commerce |
| M-0499 | Canopy | apiKey | ? | unknown | 2 | M+A | A modern API for Amazon Data. |
| M-1993 | Canopy | apiKey | yes | no | 2 | M+A | A modern API for Amazon Data |
| M-1450 | Digi-Key | OAuth | ? | unknown | 2 | M+A | Retrieve price and inventory of electronic components as well as place orders. |
| M-2429 | Digi-Key | OAuth | yes | no | 2 | M+A | Retrieve price and inventory of electronic components as well as place orders |
| M-2428 | Dummy Products | apiKey | yes | yes | 1 | M+A | An api to fetch dummy e-commerce products JSON data with placeholder images |
| M-0371 | E-Commerce APIs | apiKey | ? | yes | 1 | M+A | All around e-commerce APIs. Generate QR codes, product categories and thumbnails, barcodes and many… |
| M-1426 | eBay | OAuth | ? | unknown | 2 | M+A | Sell and Buy on eBay. |
| M-2427 | eBay | OAuth | yes | no | 2 | M+A | Sell and Buy on eBay |
| M-1411 | Etsy | OAuth | ? | unknown | 2 | M+A | Manage shop and interact with listings. |
| M-2426 | Etsy | OAuth | yes | no | 2 | M+A | Manage shop and interact with listings |
| M-1382 | Flipkart Marketplace | OAuth | ? | yes | 2 | M+A | Product listing management, Order Fulfilment in the Flipkart Marketplace. |
| M-2425 | Flipkart Marketplace | OAuth | yes | yes | 2 | M+A | Product listing management, Order Fulfilment in the Flipkart Marketplace |
| M-1176 | Lazada | apiKey | ? | unknown | 2 | M+A | Retrieve product ratings and seller performance metrics. |
| M-2424 | Lazada | apiKey | yes | no | 2 | M+A | Retrieve product ratings and seller performance metrics |
| M-1131 | Mercadolibre | apiKey | ? | unknown | 2 | M+A | Manage sales, ads, products, services and Shops. |
| M-2423 | Mercadolibre | apiKey | yes | no | 2 | M+A | Manage sales, ads, products, services and Shops |
| M-1707 | Nexscope Ecommerce Data and Creative APIs | API Key, Bearer Token | yes | no | 1 | M+A | Nexscope provides ecommerce data, product video, and creative APIs that help sellers and developers… |
| M-2422 | Octopart | apiKey | yes | no | 1 | M+A | Electronic part data for manufacturing, design, and sourcing |
| M-1060 | OLX Poland | apiKey | ? | unknown | 2 | M+A | Integrate with local sites by posting, managing adverts and communicating with OLX users. |
| M-2421 | OLX Poland | apiKey | yes | no | 2 | M+A | Integrate with local sites by posting, managing adverts and communicating with OLX users |
| M-0495 | Platzi Fake Store | apiKey | ? | unknown | 2 | M+A | A fake store API for your e-commerce or shopping website prototype. For testing and learning. |
| M-1992 | Platzi Fake Store | apiKey | yes | no | 2 | M+A | A fake store API for your e-commerce or shopping website prototype. For testing and learning |
| M-0440 | Printful | OAuth | ? | unknown | 2 | M+A | Printful&#x27;s official API to manage and integrate their services. |
| M-1951 | Printful | OAuth | yes | no | 2 | M+A | Printful&#x27;s official API to manage and integrate their services |
| M-0462 | Printify | OAuth | ? | unknown | 2 | M+A | Printify&#x27;s official API to manage and integrate their services. |
| M-1950 | Printify | OAuth | yes | no | 2 | M+A | Printify&#x27;s official API to manage and integrate their services |
| M-0913 | Rappi | OAuth | ? | unknown | 2 | M+A | Manage orders from Rappi&#x27;s app. |
| M-2420 | Rappi | OAuth | yes | no | 2 | M+A | Manage orders from Rappi&#x27;s app |
| M-0350 | ScoutAPI | apiKey | ? | unknown | 1 | M+A | Affordable, Swift, and Reliable Amazon Data in Real-Time. |
| M-0865 | Shopee | apiKey | ? | unknown | 2 | M+A | Shopee&#x27;s official API for integration of various services from Shopee. |
| M-2419 | Shopee | apiKey | yes | no | 2 | M+A | Shopee&#x27;s official API for integration of various services from Shopee |
| M-0349 | Shopify | OAuth | ? | unknown | 1 | M+A | Manage sales channels, customers, products, and discounts for a retail business. |
| M-0041 | ShopSavvy | apiKey | ? | yes | 1 | M+A | Product lookups by barcode/UPC/EAN/ASIN with real-time pricing and price history. |
| M-0780 | Tokopedia | OAuth | ? | unknown | 2 | M+A | Tokopedia&#x27;s Official API for integration of various services from Tokopedia. |
| M-2418 | Tokopedia | OAuth | yes | no | 2 | M+A | Tokopedia&#x27;s Official API for integration of various services from Tokopedia |
| M-0652 | WooCommerce | apiKey | ? | yes | 2 | M+A | WooCommerce REST APIS to create, read, update, and delete data on wordpress website in JSON format. |
| M-2417 | WooCommerce | apiKey | yes | yes | 2 | M+A | WooCommerce REST APIS to create, read, update, and delete data on wordpress website in JSON format |

### 3.x Social — 92 entri (no-auth 9, HTTPS-yes 43, auth-? 6)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1700 | 4chan | ? | ? | ? | 2 | M | Simple image-based bulletin board dedicated to a variety of topics. |
| M-2416 | 4chan | none | yes | yes | 2 | M | Simple image-based bulletin board dedicated to a variety of topics |
| M-1643 | Ayrshare | apiKey | ? | yes | 2 | M+A | Social media APIs to post, get analytics, and manage multiple users social media accounts. |
| M-2415 | Ayrshare | apiKey | yes | yes | 2 | M+A | Social media APIs to post, get analytics, and manage multiple users social media accounts |
| M-2414 | aztro | none | yes | no | 1 | M | Daily horoscope info for yesterday, today, and tomorrow |
| M-1607 | Blogger | OAuth | ? | unknown | 2 | M+A | The Blogger APIs allows client applications to view and update Blogger content. |
| M-2413 | Blogger | OAuth | yes | no | 2 | M+A | The Blogger APIs allows client applications to view and update Blogger content |
| M-0028 | BulkPublish | apiKey | ? | yes | 1 | M+A | Schedule and publish posts to 15 social networks. |
| M-2412 | Cisco Spark | OAuth | yes | no | 1 | M+A | Team Collaboration Software |
| M-2411 | Dangerous Discord Database | apiKey | yes | no | 1 | M+A | Database of malicious Discord accounts |
| M-1445 | Discord | OAuth | ? | unknown | 2 | M+A | Make bots for Discord, integrate Discord onto an external platform. |
| M-2410 | Discord | OAuth | yes | no | 2 | M+A | Make bots for Discord, integrate Discord onto an external platform |
| M-1442 | Disqus | OAuth | ? | unknown | 2 | M+A | Communicate with Disqus data. |
| M-2409 | Disqus | OAuth | yes | no | 2 | M+A | Communicate with Disqus data |
| M-2408 | Doge-Meme | none | yes | yes | 1 | M | Top meme posts from r/dogecoin which include &#x27;Meme&#x27; flair |
| M-1402 | Facebook | OAuth | ? | unknown | 2 | M+A | Facebook Login, Share on FB, Social Plugins, Analytics and more. |
| M-2407 | Facebook | OAuth | yes | no | 2 | M+A | Facebook Login, Share on FB, Social Plugins, Analytics and more |
| M-0099 | Feedframer | apiKey | ? | yes | 1 | M+A | Instagram feed posts as JSON, GraphQL or RSS with automatic token refresh. |
| M-1374 | Foursquare | OAuth | ? | unknown | 2 | M+A | Interact with Foursquare users and places (geolocation-based checkins, photos, tips, events, etc). |
| M-2406 | Foursquare | OAuth | yes | no | 2 | M+A | Interact with Foursquare users and places (geolocation-based checkins, photos, tips, events, etc) |
| M-2405 | Fuck Off as a Service | none | yes | no | 2 | M | Asks someone to fuck off |
| M-1363 | Full Contact | OAuth | ? | unknown | 2 | M+A | Get Social Media profiles and contact Information. |
| M-2404 | Full Contact | OAuth | yes | no | 2 | M+A | Get Social Media profiles and contact Information |
| M-0130 | GetXAPI | apiKey | ? | no | 1 | M+A | Twitter scraping and posting — 44 endpoints from $0.001 per call. |
| M-1990 | graph.org | apiKey | yes | no | 1 | M+A | ] |
| M-1296 | HackerNews | ? | ? | ? | 2 | M | Social news for CS and entrepreneurship. |
| M-2403 | HackerNews | none | yes | no | 2 | M | Social news for CS and entrepreneurship |
| M-1291 | Hashnode | ? | ? | ? | 2 | M | A blogging platform built for developers. |
| M-2402 | Hashnode | none | yes | no | 2 | M | A blogging platform built for developers |
| M-0564 | Hashtag | apiKey | ? | unknown | 2 | M+A | Generate Hashtags using a keyword or an Image. |
| M-1991 | Hashtag | apiKey | yes | no | 2 | M+A | Generate Hashtags using a keyword or an Image |
| M-1238 | Instagram | OAuth | ? | unknown | 2 | M+A | Instagram Login, Share on Instagram, Social Plugins and more. |
| M-2401 | Instagram | OAuth | yes | no | 2 | M+A | Instagram Login, Share on Instagram, Social Plugins and more |
| M-0382 | Instagram Posts Generator | ? | ? | ? | 1 | M | Generate posts with templates from popular instagram pages. |
| M-1195 | Kakao | OAuth | ? | unknown | 2 | M+A | Kakao Login, Share on KakaoTalk, Social Plugins and more. |
| M-2400 | Kakao | OAuth | yes | no | 2 | M+A | Kakao Login, Share on KakaoTalk, Social Plugins and more |
| M-1180 | Lanyard | ? | ? | ? | 2 | M | Retrieve your presence on Discord through an HTTP REST API or WebSocket. |
| M-2399 | Lanyard | none | yes | yes | 2 | M | Retrieve your presence on Discord through an HTTP REST API or WebSocket |
| M-1171 | Line | OAuth | ? | unknown | 2 | M+A | Line Login, Share on Line, Social Plugins and more. |
| M-2398 | Line | OAuth | yes | no | 2 | M+A | Line Login, Share on Line, Social Plugins and more |
| M-1170 | LinkedIn | OAuth | ? | unknown | 2 | M+A | The foundation of all digital integrations with LinkedIn. |
| M-2397 | LinkedIn | OAuth | yes | no | 2 | M+A | The foundation of all digital integrations with LinkedIn |
| M-1135 | Meetup | apiKey | ? | unknown | 1 | M+A | Data about Meetups from Meetup.com. |
| M-2396 | Meetup.com | apiKey | yes | no | 1 | M+A | Data about Meetups from Meetup.com |
| M-1119 | Microsoft Graph | OAuth | ? | unknown | 2 | M+A | Access the data and intelligence in Microsoft 365, Windows 10, and Enterprise Mobility. |
| M-2395 | Microsoft Graph | OAuth | yes | no | 2 | M+A | Access the data and intelligence in Microsoft 365, Windows 10, and Enterprise Mobility |
| M-0086 | Mirrorfly Chat API | apiKey | ? | unknown | 1 | M+A | MirrorFly&#x27;s chat API &amp; SDK add real-time messaging to any app in minutes, with full source… |
| M-1090 | NAVER | OAuth | ? | unknown | 2 | M+A | NAVER Login, Share on NAVER, Social Plugins and more. |
| M-2394 | NAVER | OAuth | yes | no | 2 | M+A | NAVER Login, Share on NAVER, Social Plugins and more |
| M-1054 | Open Collective | ? | ? | ? | 2 | M | Get Open Collective data. |
| M-2393 | Open Collective | none | yes | no | 2 | M | Get Open Collective data |
| M-0968 | Pinterest | OAuth | ? | unknown | 2 | M+A | The world&#x27;s catalog of ideas. |
| M-2392 | Pinterest | OAuth | yes | no | 2 | M+A | The world&#x27;s catalog of ideas |
| M-0943 | Product Hunt | OAuth | ? | unknown | 2 | M+A | The best new products in tech. |
| M-2391 | Product Hunt | OAuth | yes | no | 2 | M+A | The best new products in tech |
| M-0905 | Reddit | OAuth | ? | unknown | 2 | M+A | Homepage of the internet. |
| M-2390 | Reddit | OAuth | yes | no | 2 | M+A | Homepage of the internet |
| M-0438 | Revolt | apiKey | ? | unknown | 2 | M+A | Revolt open source Discord alternative. |
| M-2389 | Revolt | apiKey | yes | no | 2 | M+A | Revolt open source Discord alternative |
| M-2388 | Saidit | OAuth | yes | no | 1 | M+A | Open Source Reddit Clone |
| M-0860 | Slack | OAuth | ? | unknown | 2 | M+A | Team Instant Messaging. |
| M-2387 | Slack | OAuth | yes | no | 2 | M+A | Team Instant Messaging |
| M-0078 | Social Media Management API | apiKey | ? | no | 1 | M+A | Schedule and publish posts, upload media, and fetch analytics across 11 social platforms like Insta… |
| M-0038 | SocialClaw | apiKey | ? | yes | 1 | M+A | Unified API to schedule and publish posts across X, LinkedIn, Instagram, Facebook Pages, TikTok, Yo… |
| M-0435 | SocialData API | apiKey | ? | no | 2 | M+A | Read Twitter data. |
| M-1941 | SocialData API | apiKey | yes | no | 2 | M+A | Read Twitter data |
| M-0815 | TamTam | apiKey | ? | unknown | 2 | M+A | Bot API to interact with TamTam. |
| M-2386 | TamTam | apiKey | yes | no | 2 | M+A | Bot API to interact with TamTam |
| M-0810 | Telegram Bot | apiKey | ? | unknown | 2 | M+A | Simplified HTTP version of the MTProto API for bots. |
| M-2385 | Telegram Bot | apiKey | yes | no | 2 | M+A | Simplified HTTP version of the MTProto API for bots |
| M-0809 | Telegram MTProto | OAuth | ? | unknown | 2 | M+A | Read and write Telegram data. |
| M-2384 | Telegram MTProto | OAuth | yes | no | 2 | M+A | Read and write Telegram data |
| M-2383 | Telegraph | none | no | no | 1 | M | Create attractive blogs easily, to share [Other domain - |
| M-0787 | TikTok | OAuth | ? | unknown | 2 | M+A | Fetches user info and user&#x27;s video posts on TikTok platform. |
| M-2382 | TikTok | OAuth | yes | no | 2 | M+A | Fetches user info and user&#x27;s video posts on TikTok platform |
| M-0148 | TikTok LIVE | apiKey | ? | yes | 1 | M+A | TikTok LIVE creator data: recruitable creators, league boards, rankings and top gifters. |
| M-0740 | Trash Nothing | OAuth | ? | yes | 2 | M+A | A freecycling community with thousands of free items posted every day. |
| M-2381 | Trash Nothing | OAuth | yes | yes | 2 | M+A | A freecycling community with thousands of free items posted every day |
| M-0734 | Tumblr | OAuth | ? | unknown | 2 | M+A | Read and write Tumblr Data. |
| M-2380 | Tumblr | OAuth | yes | no | 2 | M+A | Read and write Tumblr Data |
| M-0730 | Twitch | OAuth | ? | unknown | 2 | M+A | Game Streaming API. |
| M-2379 | Twitch | OAuth | yes | no | 2 | M+A | Game Streaming API |
| M-0729 | Twitter | OAuth | ? | no | 2 | M+A | Read and write Twitter data. |
| M-2378 | Twitter | OAuth | yes | no | 2 | M+A | Read and write Twitter data |
| M-0381 | TwitterApi.IO | apiKey | ? | no | 1 | M+A | Access Twitter&#x27;s Real-time &amp; Historical Data with Unmatched Simplicity. |
| M-0684 | vk | OAuth | ? | unknown | 2 | M+A | Read and write vk data. |
| M-2377 | vk | OAuth | yes | no | 2 | M+A | Read and write vk data |
| M-0607 | Webex | OAuth | ? | yes | 2 | M+A | Team collaboration software. |
| M-1989 | Webex | OAuth | yes | yes | 2 | M+A | Team collaboration software |
| M-0124 | WoopSocial | apiKey | ? | no | 1 | M+A | Schedule and publish posts across social media platforms. |
| M-0068 | Xquik API | apiKey | ? | unknown | 1 | M+A | Search X posts, profiles, followers, trends, and communities through 128 REST operations, MCP, webh… |
| M-0345 | Zoom | OAuth | ? | unknown | 1 | M+A | Video communication, web conferencing, chat, and webinars. |

### 3.x Sosial Media — 5 entri (no-auth 5, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-088 | Facebook Video Downloader | none | ? | ? | 1 | ID | Unofficial API Facebook untuk Scraping Video Facebook. |
| ID-089 | Twitter Trends | none | ? | ? | 1 | ID | Unofficial API Twitter trends data. |
| ID-090 | Unofficial Youtube Api | none | ? | ? | 1 | ID | Unofficial Youtube Api sederhana untuk mencari video, channel, playlist. |
| ID-091 | Whatsapp Cloud API Wrapper | none | ? | ? | 1 | ID | Unofiicial Wrapper untuk Whatsapp Cloud API. |
| ID-092 | Whatsapp Official API | none | ? | ? | 1 | ID | Official API untuk Whatsapp Cloud API. |

### 3.x Sports & Fitness — 90 entri (no-auth 16, HTTPS-yes 39, auth-? 15)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0123 | 5DollarFootballAPI | apiKey | ? | yes | 1 | M+A | Football fixtures, live scores, standings and tick-by-tick bet365 odds (+18 more bookmakers) with c… |
| M-0554 | American Football Highlights API | apiKey | ? | unknown | 2 | M+A | Real time American Football (NFL/NCAA) highlights. |
| M-1988 | American Football Highlights API | apiKey | yes | no | 2 | M+A | Real time American Football (NFL/NCAA) highlights |
| M-1664 | API-FOOTBALL | apiKey | ? | yes | 2 | M+A | Get information about Football Leagues &amp; Cups. |
| M-2376 | API-FOOTBALL | apiKey | yes | yes | 2 | M+A | Get information about Football Leagues &amp; Cups |
| M-2375 | ApiMedic | apiKey | yes | no | 1 | M+A | ApiMedic offers a medical symptom checker API primarily for patients |
| M-1637 | balldontlie | ? | ? | ? | 2 | M | Balldontlie provides access to stats data from the NBA. |
| M-2374 | balldontlie | none | yes | yes | 2 | M | Balldontlie provides access to stats data from the NBA |
| M-0541 | Basketball Highlights API | apiKey | ? | unknown | 2 | M+A | Real time basketball video highlights. |
| M-1987 | Basketball Highlights API | apiKey | yes | no | 2 | M+A | Real time basketball video highlights |
| M-0030 | Bet Better | ? | ? | ? | 1 | M | Free open JSON API for sports model win probabilities and fair odds across 13 leagues. No key requi… |
| M-0013 | Blacktop Motorsport API | apiKey | ? | yes | 1 | M+A | Motorsport results, standings and schedules, with live timing for F1, NASCAR, IndyCar and WRC. |
| M-2373 | Canadian Football League (CFL) | apiKey | yes | no | 1 | M+A | Official JSON API providing real-time league, team and player statistics about the CFL |
| M-1559 | City Bikes | ? | ? | ? | 2 | M | City Bikes around the world. |
| M-2372 | City Bikes | none | yes | no | 2 | M | City Bikes around the world |
| M-1543 | Cloudbet | apiKey | ? | yes | 2 | M+A | Official Cloudbet API provides real-time sports odds and betting API to place bets programmatically. |
| M-2371 | Cloudbet | apiKey | yes | yes | 2 | M+A | Official Cloudbet API provides real-time sports odds and betting API to place bets programmatically |
| M-1515 | CollegeFootballData.com | apiKey | ? | unknown | 2 | M+A | Unofficial detailed American college football statistics, records, and results API. |
| M-2370 | CollegeFootballData.com | apiKey | yes | no | 2 | M+A | Unofficial detailed American college football statistics, records, and results API |
| M-0169 | Cricket API | apiKey | ? | yes | 1 | M+A | Comprehensive Cricket API for live scores, fixtures, results, player stats, match data, and smarter… |
| M-2369 | Ergast F1 | none | yes | no | 1 | M | F1 data from the beginning of the world championships in 1950 |
| M-0377 | F1 API | ? | ? | ? | 1 | M | Open F1 API with realtime data. |
| M-0256 | Fantasy Premier League | ? | ? | ? | 1 | M | Fantasy Premier League data, including fixtures, teams, and player stats. |
| M-1384 | Fitbit | OAuth | ? | unknown | 2 | M+A | Fitbit Information. |
| M-2368 | Fitbit | OAuth | yes | no | 2 | M+A | Fitbit Information |
| M-1379 | Football | X-Mashape-Key | ? | unknown | 2 | M+A | A simple Open Source Football API to get squads’ stats, best scorers and more. |
| M-2367 | Football | X-Mashape-Key | yes | no | 2 | M+A | A simple Open Source Football API to get squads’ stats, best scorers and more |
| M-1378 | Football (Soccer) Videos | ? | ? | ? | 2 | M | Embed codes for goals and highlights from Premier League, Bundesliga, Serie A and many more. |
| M-2366 | Football (Soccer) Videos | none | yes | yes | 2 | M | Embed codes for goals and highlights from Premier League, Bundesliga, Serie A and many more |
| M-0553 | Football Highlights | apiKey | ? | unknown | 2 | M+A | Real time football (soccer) highlights from over +950 leagues. |
| M-1986 | Football Highlights | apiKey | yes | no | 2 | M+A | Real time football (soccer) highlights from over +950 leagues |
| M-1377 | Football Standings | ? | ? | ? | 2 | M | Display football standings e.g epl, la liga, serie a etc. The data is based on espn site. |
| M-2365 | Football Standings | none | yes | yes | 2 | M | Display football standings e.g epl, la liga, serie a etc. The data is based on espn site |
| M-1376 | Football-Data | X-Mashape-Key | ? | unknown | 2 | M+A | Football data with matches info, players, teams, and competitions. |
| M-2364 | Football-Data | X-Mashape-Key | yes | no | 2 | M+A | Football data with matches info, players, teams, and competitions |
| M-0529 | Hockey Highlights | apiKey | ? | unknown | 2 | M+A | Real time hockey highlights. |
| M-1985 | Hockey Highlights | apiKey | yes | no | 2 | M+A | Real time hockey highlights |
| M-0232 | iSports API | apiKey | ? | yes | 1 | M+A | Provide live and historical sports data of global competitions, like live score, fixtures, player &… |
| M-1211 | JCDecaux Bike | apiKey | ? | unknown | 2 | M+A | JCDecaux&#x27;s self-service bicycles. |
| M-2363 | JCDecaux Bike | apiKey | yes | no | 2 | M+A | JCDecaux&#x27;s self-service bicycles |
| M-0084 | Live Tennis API | apiKey | ? | yes | 1 | M+A | Live tennis scores, historical results, market odds and AI win-probability for ATP, WTA, Challenger… |
| M-0095 | Lumify | apiKey | ? | no | 1 | M+A | Real-time sports intelligence: scores, odds, betting splits &amp; AI bet analysis across 8 sports. |
| M-1115 | MLB Records and Stats | ? | ? | ? | 2 | M | Current and historical MLB statistics. |
| M-2362 | MLB Records and Stats | none | no | no | 2 | M | Current and historical MLB statistics |
| M-1088 | NBA Data | apiKey | ? | unknown | 2 | M+A | All NBA Stats DATA, Games, Livescore, Standings, Statistics. |
| M-2361 | NBA Data | apiKey | yes | no | 2 | M+A | All NBA Stats DATA, Games, Livescore, Standings, Statistics |
| M-1984 | NBA GraphQL | none | yes | yes | 1 | M | Advanced NBA Player, Team, and Season Statistics and Data |
| M-1940 | NBA REST API | none | yes | yes | 1 | M | Up-to-date NBA Player, Team, and Season Statistics, Totals, Advanced, and Shot Chart Data |
| M-0309 | NBA Stats | ? | ? | ? | 2 | M | Postman docs for comprehensive NBA player statistics, advanced metrics, and detailed shot chart dat… |
| M-2360 | NBA Stats | none | yes | yes | 2 | M | NBA player statistics and data |
| M-1078 | NHL Records and Stats | ? | ? | ? | 2 | M | NHL historical data and statistics. |
| M-2359 | NHL Records and Stats | none | yes | no | 2 | M | NHL historical data and statistics |
| M-0031 | Odds-API.io | apiKey | ? | yes | 1 | M+A | Pre-match and live betting odds from 450+ bookmakers across 34 sports over REST and WebSocket. |
| M-0445 | Oddsmagnet | ? | ? | ? | 2 | M | Odds history from multiple UK bookmakers. |
| M-2358 | Oddsmagnet | none | yes | yes | 2 | M | Odds history from multiple UK bookmakers |
| M-0993 | OpenLigaDB | ? | ? | ? | 2 | M | Crowd sourced sports league results. |
| M-2357 | OpenLigaDB | none | yes | yes | 2 | M | Crowd sourced sports league results |
| M-0946 | Premier League Standings | apiKey | ? | unknown | 2 | M+A | All Current Premier League Standings and Statistics. |
| M-2356 | Premier League Standings | apiKey | yes | no | 2 | M+A | All Current Premier League Standings and Statistics |
| M-0005 | Racing Alpha | ? | ? | ? | 1 | M | AI win-probability scores, fair prices and draw-bias stats for UK &amp; Irish horse racing. |
| M-0040 | SkipOdds | apiKey | ? | yes | 1 | M+A | De-vigged fair win probabilities across 13 sports, averaged from 69+ bookmakers. |
| M-0166 | Soccer / Football API | apiKey | ? | yes | 1 | M+A | Reliable Soccer API for live scores (websocket), fixtures, results, standings, player stats, match … |
| M-2355 | Sport Data | apiKey | yes | no | 1 | M+A | Get sports data from all over the world |
| M-0524 | Sport Highlights | apiKey | ? | unknown | 2 | M+A | Real time Sport Highlights. |
| M-1983 | Sport Highlights | apiKey | yes | no | 2 | M+A | Real time Sport Highlights |
| M-2354 | Sport List &amp; Data | none | yes | yes | 1 | M | List of and resources related to sports |
| M-2353 | Sport Places | none | yes | no | 1 | M | Crowd-source sports places around the world |
| M-2352 | Sport Vision | apiKey | yes | yes | 1 | M+A | Identify sport, brands and gear in an image. Also does image sports captioning |
| M-0844 | Sportmonks Cricket | apiKey | ? | unknown | 2 | M+A | Live cricket score, player statistics and fantasy API. |
| M-2351 | Sportmonks Cricket | apiKey | yes | no | 2 | M+A | Live cricket score, player statistics and fantasy API |
| M-0843 | Sportmonks Football | apiKey | ? | unknown | 2 | M+A | Football score/schedule, news api, tv channels, stats, history, display standing e.g. epl, la liga. |
| M-2350 | Sportmonks Football | apiKey | yes | no | 2 | M+A | Football score/schedule, news api, tv channels, stats, history, display standing e.g. epl, la liga |
| M-0167 | Sports API (Tennis / Cricket / Soccer) | apiKey | ? | yes | 1 | M+A | The best sports API for tennis, cricket and soccer live scores, fixtures, results, stats, match dat… |
| M-0060 | SportScore | ? | ? | ? | 1 | M | Live scores, fixtures, standings, and top scorers for football, basketball, cricket, and tennis. |
| M-0036 | SportsDataIO | apiKey | ? | unknown | 1 | M+A | Get sports data from all over the world. |
| M-0839 | Squiggle | ? | ? | ? | 2 | M | Fixtures, results and predictions for Australian Football League matches. |
| M-2349 | Squiggle | none | yes | yes | 2 | M | Fixtures, results and predictions for Australian Football League matches |
| M-0826 | Strava | OAuth | ? | unknown | 2 | M+A | Connect with athletes, activities and more. |
| M-2348 | Strava | OAuth | yes | no | 2 | M+A | Connect with athletes, activities and more |
| M-2347 | SuredBits | none | no | no | 1 | M | Query sports data, including teams, players, games, scores and statistics |
| M-0168 | Table Tennis API | apiKey | ? | yes | 1 | M+A | The best table tennis API, including stats, predictions, rankings (also ELO), odds, live scores, po… |
| M-0193 | Tennis API | apiKey | ? | yes | 1 | M+A | Premium tennis API with free plan also available. Tennis stats, predictions, odds, live scores, poi… |
| M-0792 | TheSportsDB | apiKey | ? | yes | 2 | M+A | Crowd-Sourced Sports Data and Artwork. |
| M-2346 | TheSportsDB | apiKey | yes | yes | 2 | M+A | Crowd-Sourced Sports Data and Artwork |
| M-0738 | Tredict | OAuth | ? | unknown | 2 | M+A | Get and set activities, health data and more. |
| M-2345 | Tredict | OAuth | yes | no | 2 | M+A | Get and set activities, health data and more |
| M-0664 | Wger | apiKey | ? | unknown | 2 | M+A | Workout manager data as exercises, muscles or equipment. |
| M-2344 | Wger | apiKey | yes | no | 2 | M+A | Workout manager data as exercises, muscles or equipment |
| M-1706 | Ymove Exercise API | API Key | yes | yes | 1 | M+A | Exercise database API with a professionally filmed HD video for every exercise. 1,413+ exercises wi… |
| M-0209 | Your Move - Exercise API | apiKey | ? | yes | 1 | M+A | Exercise API with 2,200+ real HD exercise videos filmed with trainers. Muscle, equipment and diffic… |

### 3.x Test Data — 49 entri (no-auth 22, HTTPS-yes 25, auth-? 14)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1639 | Bacon Ipsum | ? | ? | ? | 2 | M | A Meatier Lorem Ipsum Generator. |
| M-2343 | Bacon Ipsum | none | yes | no | 2 | M | A Meatier Lorem Ipsum Generator |
| M-1451 | Dicebear Avatars | ? | ? | ? | 2 | M | Generate random pixel-art avatars. |
| M-2342 | Dicebear Avatars | none | yes | no | 2 | M | Generate random pixel-art avatars |
| M-0468 | DummyJSON | ? | ? | ? | 2 | M | Generate dummy data in JSON format. |
| M-1949 | DummyJSON | Yes | yes | no | 2 | M+A | Generate dummy data in JSON format |
| M-2341 | English Random Words | none | yes | no | 1 | M | Generate English Random Words with Pronunciation |
| M-2340 | FakeJSON | apiKey | yes | yes | 1 | M+A | Service to generate test and fake data |
| M-0496 | Faker | ? | ? | ? | 1 | M | Generate massive amounts of fake (but realistic) data for testing and development. |
| M-2339 | FakerAPI | none | yes | yes | 1 | M | APIs collection to get fake data |
| M-1401 | FakeStoreAPI | ? | ? | ? | 2 | M | Fake store rest API for your e-commerce or shopping website prototype. |
| M-2338 | FakeStoreAPI | none | yes | no | 2 | M | Fake store rest API for your e-commerce or shopping website prototype |
| M-1350 | GeneradorDNI | apiKey | ? | unknown | 2 | M+A | Data generator API. Profiles, vehicles, banks and cards, etc. |
| M-2337 | GeneradorDNI | apiKey | yes | no | 2 | M+A | Data generator API. Profiles, vehicles, banks and cards, etc |
| M-1214 | ItsThisForThat | ? | ? | ? | 2 | M | Generate Random startup ideas. |
| M-2336 | ItsThisForThat | none | yes | no | 2 | M | Generate Random startup ideas |
| M-0407 | JSONing | ? | ? | ? | 2 | M | Fake REST API for prototyping. |
| M-1908 | JSONing | none | yes | yes | 2 | M | Fake REST API for prototyping |
| M-1199 | JSONPlaceholder | ? | ? | ? | 2 | M | Fake data for testing and prototyping. |
| M-2335 | JSONPlaceholder | none | no | no | 2 | M | Fake data for testing and prototyping |
| M-2334 | Loripsum | none | no | no | 1 | M | The &quot;lorem ipsum&quot; generator that doesn&#x27;t suck |
| M-1151 | Mailsac | apiKey | ? | unknown | 2 | M+A | Disposable Email. |
| M-2333 | Mailsac | apiKey | yes | no | 2 | M+A | Disposable Email |
| M-2332 | Metaphorsum | none | no | no | 1 | M | Generate demo paragraphs giving number of words and sentences |
| M-0424 | Mockae | ? | ? | ? | 2 | M | Fake REST API powered by Lua. |
| M-1926 | Mockae | none | yes | yes | 2 | M | Fake REST API powered by Lua |
| M-1113 | Mockaroo | apiKey | ? | unknown | 2 | M+A | Generate fake data to JSON, CSV, TXT, SQL and XML. |
| M-2331 | Mockaroo | apiKey | yes | no | 2 | M+A | Generate fake data to JSON, CSV, TXT, SQL and XML |
| M-2330 | QuickMocker | none | yes | yes | 1 | M | API mocking tool to generate contextual, fake or random data |
| M-2329 | Random Data | none | yes | no | 1 | M | Random data generator |
| M-0594 | Random Identity | apiKey | ? | yes | 2 | M+A | Random Identity Generator with custom response format. |
| M-1982 | Random Identity | apiKey | yes | yes | 2 | M+A | Random Identity Generator with custom response format |
| M-0178 | Random Profiles | apiKey | ? | yes | 1 | M+A | Fake user profiles and companies with 100+ fields each. |
| M-0915 | Randommer | apiKey | ? | yes | 2 | M+A | Random data generator. |
| M-2328 | Randommer | apiKey | yes | yes | 2 | M+A | Random data generator |
| M-0914 | RandomUser | ? | ? | ? | 2 | M | Generates and list user data. |
| M-2327 | RandomUser | none | yes | no | 2 | M | Generates and list user data |
| M-0892 | RoboHash | ? | ? | ? | 2 | M | Generate random robot/alien avatars. |
| M-2326 | RoboHash | none | yes | no | 2 | M | Generate random robot/alien avatars |
| M-2325 | Spanish random names | none | yes | no | 1 | M | Generate spanish names (with gender) randomly |
| M-2324 | Spanish random words | none | yes | no | 1 | M | Generate spanish words randomly |
| M-2323 | This Person Does not Exist | none | yes | no | 1 | M | Generates real-life faces of people who do not exist |
| M-2322 | Toolcarton | none | yes | no | 1 | M | Generate random testimonial data |
| M-0695 | UUID Generator | ? | ? | ? | 2 | M | Generate UUIDs. |
| M-2321 | UUID Generator | none | yes | no | 2 | M | Generate UUIDs |
| M-0663 | What The Commit | ? | ? | ? | 2 | M | Random commit message generator. |
| M-2320 | What The Commit | none | no | yes | 2 | M | Random commit message generator |
| M-0643 | Yes No | ? | ? | ? | 2 | M | Generate yes or no randomly. |
| M-2319 | Yes No | none | yes | no | 2 | M | Generate yes or no randomly |

### 3.x Text Analysis — 40 entri (no-auth 2, HTTPS-yes 21, auth-? 2)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0269 | AI Text Moderation, Toxicity &amp; Sentiment Analyzer | apiKey | ? | yes | 1 | M+A | Detect sentiment, toxicity, and emotional aspects in text with AI moderation. |
| M-0414 | AI Translate text API | apiKey | ? | yes | 2 | M+A | The Text Translation API translates text into any of the 80 supported languages, providing accurate… |
| M-1907 | AI Translate text API | apiKey | yes | yes | 2 | M+A | The Text Translation API translates text into any of the 80 supported languages, providing accurate… |
| M-0294 | Analyse Keywords API | apiKey | ? | yes | 1 | M+A | This API lets you extract high-frequency keywords, key phrases and latent semantic keywords from an… |
| M-2317 | apilayer languagelayer | OAuth | yes | no | 1 | M+A | Language Detection JSON API supporting 173 languages |
| M-2316 | Aylien Text Analysis | apiKey | yes | no | 1 | M+A | A collection of information retrieval and natural language APIs |
| M-0053 | Brainiall Text-to-Speech | apiKey | ? | yes | 1 | M+A | Pay-as-you-go multilingual text-to-speech with Portuguese voices and WAV, MP3, and Opus output. |
| M-1981 | Chatpdf | apiKey | yes | yes | 1 | M+A | Chat with pdf using GPT4 and ChatGPT |
| M-1538 | Cloudmersive Natural Language Processing | apiKey | ? | yes | 2 | M+A | Natural language processing and text analysis. |
| M-2315 | Cloudmersive Natural Language Processing | apiKey | yes | yes | 2 | M+A | Natural language processing and text analysis |
| M-0623 | Code Detection API | OAuth | ? | unknown | 2 | M+A | Detect, label, format and enrich the code in your app or in your data pipeline. |
| M-2318 | Code Detection API | OAuth | yes | no | 2 | M+A | Detect, label, format and enrich the code in your app or in your data pipeline |
| M-0319 | Convert Text to Speech API | apiKey | ? | yes | 1 | M+A | This API converts any text to speech automatically. |
| M-1456 | Detect Language | apiKey | ? | unknown | 2 | M+A | Detects text language. |
| M-2314 | Detect Language | apiKey | yes | no | 2 | M+A | Detects text language |
| M-0337 | Detect Language API | apiKey | ? | yes | 1 | M+A | This API detects the language from any text (+ 50 languages supported). |
| M-1420 | ELI | apiKey | ? | unknown | 2 | M+A | Natural Language Processing Tools for Thai Language. |
| M-2313 | ELI | apiKey | yes | no | 2 | M+A | Natural Language Processing Tools for Thai Language |
| M-0399 | Fuzzy Text Search API | apiKey | ? | yes | 2 | M+A | The Fuzzy Text Search API finds close matches for user queries, handling typos and partial inputs t… |
| M-1906 | Fuzzy Text Search API | apiKey | yes | yes | 2 | M+A | The Fuzzy Text Search API finds close matches for user queries, handling typos and partial inputs t… |
| M-1320 | Google Cloud Natural | apiKey | ? | unknown | 2 | M+A | Natural language understanding technology, including sentiment, entity and syntax analysis. |
| M-2312 | Google Cloud Natural | apiKey | yes | no | 2 | M+A | Natural language understanding technology, including sentiment, entity and syntax analysis |
| M-2311 | Hirak OCR | apiKey | yes | no | 1 | M+A | Image to text -text recognition- from image more than 100 language, accurate, unlimited requests |
| M-2310 | Hirak Translation | apiKey | yes | no | 1 | M+A | Translate between 21 of most used languages, accurate, unlimited requests |
| M-0618 | LanguageTool | ? | ? | ? | 2 | M | Style and Grammar Checker for 25+ Languages. |
| M-1980 | LanguageTool | none | yes | no | 2 | M | Style and Grammar Checker for 25+ Languages |
| M-0628 | Lecto Translation | apiKey | ? | yes | 2 | M+A | Translation API with free tier and reasonable prices. |
| M-2309 | Lecto Translation | apiKey | yes | yes | 2 | M+A | Translation API with free tier and reasonable prices |
| M-1173 | LibreTranslate | ? | ? | ? | 2 | M | Translation tool with 17 available languages. |
| M-2308 | LibreTranslate | none | yes | no | 2 | M | Translation tool with 17 available languages |
| M-1925 | Proofread and Grammar Check API | apiKey | yes | yes | 1 | M+A | The Proofreading and Grammar Check API ensures the provided text is grammatically correct and polis… |
| M-0403 | Safe text | apiKey | ? | yes | 2 | M+A | Clean short and long texts. It is probably world most complete text-cleaner API! Providing very fas… |
| M-1905 | Safe text | apiKey | yes | yes | 2 | M+A | Clean short and long texts. It is probably world most complete text-cleaner API! Providing very fas… |
| M-0874 | Semantria | OAuth | ? | unknown | 2 | M+A | Text Analytics with sentiment analysis, categorization &amp; named entity extraction. |
| M-2307 | Semantria | OAuth | yes | no | 2 | M+A | Text Analytics with sentiment analysis, categorization &amp; named entity extraction |
| M-2306 | Sentiment Analysis | apiKey | yes | yes | 1 | M+A | Multilingual sentiment analysis of texts from different sources |
| M-0783 | Tisane | OAuth | ? | yes | 2 | M+A | Text Analytics with focus on detection of abusive content and law enforcement applications. |
| M-2305 | Tisane | OAuth | yes | yes | 2 | M+A | Text Analytics with focus on detection of abusive content and law enforcement applications |
| M-0673 | Watson Natural Language Understanding | OAuth | ? | unknown | 2 | M+A | Natural language processing for advanced text analysis. |
| M-2304 | Watson Natural Language Understanding | OAuth | yes | no | 2 | M+A | Natural language processing for advanced text analysis |

### 3.x Tracking — 17 entri (no-auth 3, HTTPS-yes 8, auth-? 1)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1682 | Aftership | apiKey | ? | yes | 2 | M+A | API to update, manage and track shipment efficiently. |
| M-2303 | Aftership | apiKey | yes | yes | 2 | M+A | API to update, manage and track shipment efficiently |
| M-1501 | Correios | apiKey | ? | unknown | 2 | M+A | Integration to provide information and prepare shipments using Correio&#x27;s services. |
| M-2302 | Correios | apiKey | yes | no | 2 | M+A | Integration to provide information and prepare shipments using Correio&#x27;s services |
| M-1979 | IndianPincodes | apiKey | yes | no | 1 | M+A | API for getting Pincode details in India |
| M-0966 | Pixela | X-Mashape-Key | ? | yes | 2 | M+A | API for recording and tracking habits or effort, routines. |
| M-2301 | Pixela | X-Mashape-Key | yes | yes | 2 | M+A | API for recording and tracking habits or effort, routines |
| M-2300 | PostalPinCode | none | yes | no | 1 | M | API for getting Pincode details in India |
| M-2299 | Postmon | none | no | no | 1 | M | An API to query Brazilian ZIP codes and orders easily, quickly and free |
| M-0513 | PostNord | apiKey | ? | unknown | 2 | M+A | Provides information about parcels in transport for Sweden and Denmark. |
| M-2298 | PostNord | apiKey | no | no | 2 | M+A | Provides information about parcels in transport for Sweden and Denmark |
| M-0711 | UPS | apiKey | ? | unknown | 2 | M+A | Shipment and Address information. |
| M-2297 | UPS | apiKey | yes | no | 2 | M+A | Shipment and Address information |
| M-0665 | WeCanTrack | apiKey | ? | yes | 2 | M+A | Automatically place subids in affiliate links to attribute affiliate conversions to click data. |
| M-2296 | WeCanTrack | apiKey | yes | yes | 2 | M+A | Automatically place subids in affiliate links to attribute affiliate conversions to click data |
| M-0660 | WhatPulse | ? | ? | ? | 2 | M | Small application that measures your keyboard/mouse usage. |
| M-2295 | WhatPulse | none | yes | no | 2 | M | Small application that measures your keyboard/mouse usage |

### 3.x Transportation — 142 entri (no-auth 33, HTTPS-yes 59, auth-? 31)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1686 | ADS-B Exchange | apiKey | ? | unknown | 2 | M+A | Access real-time and historical data of any and all airborne aircraft. |
| M-2294 | ADS-B Exchange | apiKey | yes | no | 2 | M+A | Access real-time and historical data of any and all airborne aircraft |
| M-0523 | adsbdb | ? | ? | ? | 2 | M | Open access to aircraft, airline, and flight route data. |
| M-1978 | adsbdb | none | yes | yes | 2 | M | Open access to aircraft, airline, and flight route data |
| M-1678 | airportsapi | ? | ? | ? | 2 | M | Get name and website-URL for airports by ICAO code. |
| M-2293 | airportsapi | none | yes | no | 2 | M | Get name and website-URL for airports by ICAO code |
| M-1676 | AIS Hub | apiKey | ? | unknown | 2 | M+A | Real-time data of any marine and inland vessel equipped with AIS tracking system. |
| M-2292 | AIS Hub | apiKey | no | no | 2 | M+A | Real-time data of any marine and inland vessel equipped with AIS tracking system |
| M-1671 | Amadeus for Developers | OAuth | ? | unknown | 2 | M+A | Travel Search - Limited usage. |
| M-2291 | Amadeus for Developers | OAuth | yes | no | 2 | M+A | Travel Search - Limited usage |
| M-2290 | apilayer aviationstack | OAuth | yes | no | 1 | M+A | Real-time Flight Status &amp; Global Aviation Data API |
| M-1645 | AviationAPI | ? | ? | ? | 2 | M | FAA Aeronautical Charts and Publications, Airport Information, and Airport Weather. |
| M-2289 | AviationAPI | none | yes | no | 2 | M | FAA Aeronautical Charts and Publications, Airport Information, and Airport Weather |
| M-1642 | AZ511 | apiKey | ? | unknown | 2 | M+A | Access traffic data from the ADOT API. |
| M-2288 | AZ511 | apiKey | yes | no | 2 | M+A | Access traffic data from the ADOT API |
| M-2287 | Bay Area Rapid Transit | apiKey | no | no | 1 | M+A | Stations and predicted arrivals for BART |
| M-1630 | BC Ferries | ? | ? | ? | 2 | M | Sailing times and capacities for BC Ferries. |
| M-2286 | BC Ferries | none | yes | yes | 2 | M | Sailing times and capacities for BC Ferries |
| M-1624 | BIC-Boxtech | OAuth | ? | unknown | 2 | M+A | Container technical detail for the global container fleet. |
| M-2285 | BIC-Boxtech | OAuth | yes | no | 2 | M+A | Container technical detail for the global container fleet |
| M-2284 | BlaBlaCar | apiKey | yes | no | 1 | M+A | Search car sharing trips |
| M-1602 | Boston MBTA Transit | apiKey | ? | unknown | 2 | M+A | Stations and predicted arrivals for MBTA. |
| M-2283 | Boston MBTA Transit | apiKey | yes | no | 2 | M+A | Stations and predicted arrivals for MBTA |
| M-1508 | Community Transit | ? | ? | ? | 2 | M | Transitland API. |
| M-2282 | Community Transit | none | yes | no | 2 | M | Transitland API |
| M-2281 | Compare Flight Prices | apiKey | yes | no | 1 | M+A | API for comparing flight prices across platforms |
| M-1478 | CTS | apiKey | ? | yes | 2 | M+A | CTS Realtime API. |
| M-2280 | CTS | apiKey | yes | yes | 2 | M+A | CTS Realtime API |
| M-0558 | facha | ? | ? | ? | 2 | M | Aircraft Tracking, AIS Ship Tracking, Temporary Email Detection, IP GeoLocation, Package Tracking. |
| M-1977 | facha | none | yes | no | 2 | M | Aircraft Tracking, AIS Ship Tracking, Temporary Email Detection, IP GeoLocation, Package Tracking |
| M-0528 | Flight Fare Search | apiKey | ? | yes | 2 | M+A | Search for realtime flight fares across destinations. |
| M-1976 | Flight Fare Search | apiKey | yes | yes | 2 | M+A | Search for realtime flight fares across destinations |
| M-0485 | Fuel Prices at Spanish Gas Stations | ? | ? | ? | 2 | M | Provides information about fuel prices at gas stations in Spain. |
| M-1975 | Fuel Prices at Spanish Gas Stations | none | yes | no | 2 | M | Provides information about fuel prices at gas stations in Spain |
| M-1307 | Grab | OAuth | ? | unknown | 2 | M+A | Track deliveries, ride fares, payments and loyalty points. |
| M-2279 | Grab | OAuth | yes | no | 2 | M+A | Track deliveries, ride fares, payments and loyalty points |
| M-1305 | GraphHopper | apiKey | ? | unknown | 2 | M+A | A-to-B routing with turn-by-turn instructions. |
| M-2278 | GraphHopper | apiKey | yes | no | 2 | M+A | A-to-B routing with turn-by-turn instructions |
| M-1263 | Icelandic APIs | ? | ? | ? | 2 | M | Open APIs that deliver services in or regarding Iceland. |
| M-2277 | Icelandic APIs | none | yes | no | 2 | M | Open APIs that deliver services in or regarding Iceland |
| M-2276 | Impala Hotel Bookings | apiKey | yes | no | 1 | M+A | Hotel content, rates and room bookings |
| M-1213 | Izi | apiKey | ? | unknown | 2 | M+A | Audio guide for travellers. |
| M-2275 | Izi | apiKey | yes | no | 2 | M+A | Audio guide for travellers |
| M-0501 | Konkan Railway Live Train Position | ? | ? | ? | 2 | M | Realtime data for trains on India&#x27;s Konkan Railway. |
| M-1974 | Konkan Railway Live Train Position | none | yes | yes | 2 | M | Realtime data for trains on India&#x27;s Konkan Railway |
| M-1181 | Land Transport Authority DataMall, Singapore | apiKey | ? | unknown | 2 | M+A | Singapore transport information. |
| M-2274 | Land Transport Authority DataMall, Singapore | apiKey | no | no | 2 | M+A | Singapore transport information |
| M-1123 | Metro Lisboa | ? | ? | ? | 2 | M | Delays in subway lines. |
| M-2273 | Metro Lisboa | none | no | no | 2 | M | Delays in subway lines |
| M-0271 | MTA | ? | ? | ? | 1 | M | MTA Subway Realtime Feeds. |
| M-1089 | Navitia | apiKey | ? | unknown | 2 | M+A | The open API for building cool stuff with transport data. |
| M-2272 | Navitia | apiKey | yes | no | 2 | M+A | The open API for building cool stuff with transport data |
| M-1055 | Open Charge Map | apiKey | ? | yes | 2 | M+A | Global public registry of electric vehicle charging locations. |
| M-2271 | Open Charge Map | apiKey | yes | yes | 2 | M+A | Global public registry of electric vehicle charging locations |
| M-2270 | OpenSky Network | none | yes | no | 1 | M | Free real-time ADS-B aviation data |
| M-0072 | PlateAPI | apiKey | ? | no | 1 | M+A | Australian vehicle registration plate lookup API. Send a plate and state, get year, make, model, bo… |
| M-2269 | Railway Transport for France | apiKey | yes | no | 1 | M+A | SNCF public API |
| M-0903 | REFUGE Restrooms | ? | ? | ? | 2 | M | Provides safe restroom access for transgender, intersex and gender nonconforming individuals. |
| M-2268 | REFUGE Restrooms | none | yes | no | 2 | M | Provides safe restroom access for transgender, intersex and gender nonconforming individuals |
| M-0179 | Road511 | apiKey | ? | yes | 1 | M+A | Unified traffic data from 65 US/CA jurisdictions: events, cameras, signs, bridges, truck routes. |
| M-0887 | Sabre for Developers | apiKey | ? | unknown | 2 | M+A | Travel Search - Limited usage. |
| M-2267 | Sabre for Developers | apiKey | yes | no | 2 | M+A | Travel Search - Limited usage |
| M-0884 | Schiphol Airport | apiKey | ? | unknown | 2 | M+A | Schiphol. |
| M-2266 | Schiphol Airport | apiKey | yes | no | 2 | M+A | Schiphol |
| M-0062 | StayingAPI | apiKey | ? | yes | 1 | M+A | One REST API + native MCP server for live search, availability, price, cross-OTA price comparison a… |
| M-0479 | Swedavia Airports | apiKey | ? | no | 2 | M+A | Airport and flight information of Swedish Airports operated by Swedavia. |
| M-1973 | Swedavia Airports | apiKey | yes | no | 2 | M+A | Airport and flight information of Swedish Airports operated by Swedavia |
| M-0814 | Tankerkoenig | apiKey | ? | yes | 2 | M+A | German realtime gas/diesel prices. |
| M-2265 | Tankerkoenig | apiKey | yes | yes | 2 | M+A | German realtime gas/diesel prices |
| M-0308 | Trackr TMS | apiKey | ? | no | 1 | M+A | Trackr API makes it easy to create, assign, and track shipments, with driver support, movement hist… |
| M-0772 | TransitLand | ? | ? | ? | 2 | M | Transit Aggregation. |
| M-2264 | TransitLand | none | yes | no | 2 | M | Transit Aggregation |
| M-0771 | Transport for Atlanta, US | ? | ? | ? | 2 | M | Marta. |
| M-2263 | Transport for Atlanta, US | none | no | no | 2 | M | Marta |
| M-0770 | Transport for Auckland, New Zealand | ? | ? | ? | 2 | M | Auckland Transport. |
| M-2262 | Transport for Auckland, New Zealand | none | yes | no | 2 | M | Auckland Transport |
| M-0769 | Transport for Belgium | ? | ? | ? | 2 | M | The iRail API is a third-party API for Belgian public transport by train. |
| M-2261 | Transport for Belgium | none | yes | yes | 2 | M | The iRail API is a third-party API for Belgian public transport by train |
| M-0768 | Transport for Berlin, Germany | ? | ? | ? | 2 | M | Third-party VBB API. |
| M-2260 | Transport for Berlin, Germany | none | yes | no | 2 | M | Third-party VBB API |
| M-0767 | Transport for Bordeaux, France | apiKey | ? | unknown | 2 | M+A | Bordeaux Métropole public transport and more (France). |
| M-2259 | Transport for Bordeaux, France | apiKey | yes | no | 2 | M+A | Bordeaux Métropole public transport and more (France) |
| M-0766 | Transport for Budapest, Hungary | ? | ? | ? | 2 | M | Budapest public transport API. |
| M-2258 | Transport for Budapest, Hungary | none | yes | no | 2 | M | Budapest public transport API |
| M-0765 | Transport for Chicago, US | apiKey | ? | unknown | 2 | M+A | Chicago Transit Authority (CTA). |
| M-2257 | Transport for Chicago, US | apiKey | no | no | 2 | M+A | Chicago Transit Authority (CTA) |
| M-0764 | Transport for Czech Republic | ? | ? | ? | 2 | M | Czech transport API. |
| M-2256 | Transport for Czech Republic | none | yes | no | 2 | M | Czech transport API |
| M-2255 | Transport for Denver, US | none | no | no | 1 | M | RTD |
| M-0763 | Transport for Finland | apiKey | ? | unknown | 2 | M+A | Finnish transport API. |
| M-2254 | Transport for Finland | apiKey | yes | no | 2 | M+A | Finnish transport API |
| M-2253 | Transport for Germany | apiKey | no | no | 1 | M+A | Deutsche Bahn (DB) API |
| M-0762 | Transport for Grenoble, France | ? | ? | ? | 2 | M | Grenoble public transport. |
| M-2252 | Transport for Grenoble, France | none | no | no | 2 | M | Grenoble public transport |
| M-0761 | Transport for Hessen, Germany | ? | ? | ? | 2 | M | RMV API (Public Transport in Hessen). |
| M-2251 | Transport for Hessen, Germany | none | yes | no | 2 | M | RMV API (Public Transport in Hessen) |
| M-0760 | Transport for Honolulu, US | apiKey | ? | unknown | 2 | M+A | Honolulu Transportation Information. |
| M-2250 | Transport for Honolulu, US | apiKey | no | no | 2 | M+A | Honolulu Transportation Information |
| M-0759 | Transport for Lisbon, Portugal | apiKey | ? | unknown | 2 | M+A | Data about buses routes, parking and traffic. |
| M-2249 | Transport for Lisbon, Portugal | apiKey | yes | no | 2 | M+A | Data about buses routes, parking and traffic |
| M-0758 | Transport for London, England | apiKey | ? | unknown | 2 | M+A | TfL API. |
| M-2248 | Transport for London, England | apiKey | yes | no | 2 | M+A | TfL API |
| M-0757 | Transport for Los Angeles, US | ? | ? | ? | 2 | M | Data about positions of Metro vehicles in real time and travel their routes. |
| M-2247 | Transport for Los Angeles, US | none | yes | no | 2 | M | Data about positions of Metro vehicles in real time and travel their routes |
| M-2246 | Transport for Manchester, England | apiKey | yes | no | 1 | M+A | TfGM transport network data |
| M-0756 | Transport for Norway | ? | ? | ? | 2 | M | Transport APIs and dataset for Norway. |
| M-2245 | Transport for Norway | none | yes | no | 2 | M | Transport APIs and dataset for Norway |
| M-0755 | Transport for Ottawa, Canada | apiKey | ? | unknown | 2 | M+A | OC Transpo API. |
| M-2244 | Transport for Ottawa, Canada | apiKey | yes | no | 2 | M+A | OC Transpo API |
| M-0754 | Transport for Paris, France | ? | ? | ? | 2 | M | RATP Open Data API. |
| M-2243 | Transport for Paris, France | none | no | no | 2 | M | RATP Open Data API |
| M-2242 | Transport for Philadelphia, US | none | no | no | 1 | M | SEPTA APIs |
| M-0753 | Transport for Sao Paulo, Brazil | OAuth | ? | unknown | 2 | M+A | SPTrans. |
| M-2241 | Transport for Sao Paulo, Brazil | OAuth | no | no | 2 | M+A | SPTrans |
| M-0752 | Transport for Spain | ? | ? | ? | 2 | M | Public trains of Spain. |
| M-2240 | Transport for Spain | none | yes | no | 2 | M | Public trains of Spain |
| M-0751 | Transport for Sweden | OAuth | ? | unknown | 2 | M+A | Public Transport consumer. |
| M-2239 | Transport for Sweden | OAuth | yes | no | 2 | M+A | Public Transport consumer |
| M-0749 | Transport for Switzerland | ? | ? | ? | 3 | M | Swiss public transport API. |
| M-0750 | Transport for Switzerland | apiKey | ? | unknown | 3 | M+A | Official Swiss Public Transport Open Data. |
| M-2238 | Transport for Switzerland | none | yes | no | 3 | M | Swiss public transport API |
| M-0747 | Transport for The Netherlands | ? | ? | ? | 3 | M | OVAPI, country-wide public transport. |
| M-0748 | Transport for The Netherlands | apiKey | ? | unknown | 3 | M+A | NS, only trains. |
| M-2237 | Transport for The Netherlands | none | yes | no | 3 | M | OVAPI, country-wide public transport |
| M-0746 | Transport for Toronto, Canada | ? | ? | ? | 2 | M | TTC. |
| M-2236 | Transport for Toronto, Canada | none | yes | no | 2 | M | TTC |
| M-0745 | Transport for UK | apiKey | ? | unknown | 2 | M+A | Transport API and dataset for UK. |
| M-2235 | Transport for UK | apiKey | yes | no | 2 | M+A | Transport API and dataset for UK |
| M-0744 | Transport for United States | ? | ? | ? | 2 | M | NextBus API. |
| M-2234 | Transport for United States | none | no | no | 2 | M | NextBus API |
| M-0743 | Transport for Vancouver, Canada | OAuth | ? | unknown | 2 | M+A | TransLink. |
| M-2233 | Transport for Vancouver, Canada | OAuth | yes | no | 2 | M+A | TransLink |
| M-0742 | Transport for Washington, US | OAuth | ? | unknown | 2 | M+A | Washington Metro transport API. |
| M-2232 | Transport for Washington, US | OAuth | yes | no | 2 | M+A | Washington Metro transport API |
| M-0741 | transport.rest | ? | ? | ? | 2 | M | Community maintained, developer-friendly public transport API. |
| M-2231 | transport.rest | none | yes | yes | 2 | M | Community maintained, developer-friendly public transport API |
| M-0736 | Tripadvisor | apiKey | ? | unknown | 2 | M+A | Rating content for a hotel, restaurant, attraction or destination. |
| M-2230 | Tripadvisor | apiKey | yes | no | 2 | M+A | Rating content for a hotel, restaurant, attraction or destination |
| M-0727 | Uber | OAuth | ? | yes | 2 | M+A | Uber ride requests and price estimation. |
| M-2229 | Uber | OAuth | yes | yes | 2 | M+A | Uber ride requests and price estimation |
| M-0690 | Velib metropolis, Paris, France | ? | ? | ? | 2 | M | Velib Open Data API. |
| M-2228 | Velib metropolis, Paris, France | none | yes | no | 2 | M | Velib Open Data API |

### 3.x URL Shorteners — 36 entri (no-auth 13, HTTPS-yes 23, auth-? 5)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1702 | 1pt | ? | ? | ? | 2 | M | A simple URL shortener. |
| M-2227 | 1pt | none | yes | yes | 2 | M | A simple URL shortener |
| M-1616 | Bitly | OAuth | ? | unknown | 2 | M+A | URL shortener and link management. |
| M-2226 | Bitly | OAuth | yes | no | 2 | M+A | URL shortener and link management |
| M-0317 | Bly.to | apiKey | ? | yes | 1 | M+A | URL shortening service with analytics and tracking capabilities. |
| M-1547 | CleanURI | ? | ? | ? | 2 | M | URL shortener service. |
| M-2225 | CleanURI | none | yes | yes | 2 | M | URL shortener service |
| M-2224 | ClickMeter | apiKey | yes | no | 1 | M+A | Monitor, compare and optimize your marketing links |
| M-2223 | Clico | apiKey | yes | no | 1 | M+A | URL shortener service |
| M-1473 | Cutt.ly | apiKey | ? | unknown | 2 | M+A | URL shortener service. |
| M-2222 | Cutt.ly | apiKey | yes | no | 2 | M+A | URL shortener service |
| M-2221 | Drivet URL Shortener | none | yes | no | 1 | M | Shorten a long URL easily and fast |
| M-0622 | Free Url Shortener | ? | ? | ? | 2 | M | Free URL Shortener offers a powerful API to interact with other sites. |
| M-2220 | Free Url Shortener | none | yes | no | 2 | M | Free URL Shortener offers a powerful API to interact with other sites |
| M-2219 | Git.io | none | yes | no | 1 | M | Git.io URL shortener |
| M-2218 | GoTiny | none | yes | yes | 1 | M | A lightweight URL shortener, focused on ease-of-use for the developer and end-user |
| M-2217 | Kutt | apiKey | yes | yes | 1 | M+A | Free Modern URL Shortener |
| M-0202 | Linkly | apiKey | ? | yes | 1 | M+A | URL shortener API with branded domains, click tracking, smart redirects, and webhooks. |
| M-0511 | Manyapis | apiKey | ? | yes | 3 | M+A | Free URL shortener API with up to 10 requests per day. |
| M-1972 | Manyapis.com | Yes | yes | yes | 1 | M+A | Free URL shortener API with up to 50 requests per day |
| M-2216 | Mgnet.me | none | yes | no | 1 | M | Torrent URL shorten API |
| M-2215 | owo | none | yes | no | 1 | M | A simple link obfuscator/shortener |
| M-0908 | Rebrandly | apiKey | ? | unknown | 2 | M+A | Custom URL shortener for sharing branded links. |
| M-2214 | Rebrandly | apiKey | yes | no | 2 | M+A | Custom URL shortener for sharing branded links |
| M-2213 | Short Link | none | yes | no | 1 | M | Short URLs support so many domains |
| M-2212 | Shrtcode | none | yes | yes | 1 | M | URl Shortener with multiple Domains |
| M-2211 | Shrtlnk | apiKey | yes | yes | 1 | M+A | Simple and efficient short link creation |
| M-0494 | Spoo.me | ? | ? | ? | 2 | M | Free URL shortener with custom alias, max-clicks, password protection and advanced analytics suppor… |
| M-1971 | Spoo.me | none | yes | yes | 2 | M | Free URL shortener with custom alias, max-clicks, password protection and advanced analytics support |
| M-0389 | T.LY | apiKey | ? | yes | 1 | M+A | URL shortener and link management service. |
| M-0785 | TinyURL | apiKey | ? | no | 2 | M+A | Shorten long URLs. |
| M-2210 | TinyURL | apiKey | yes | no | 2 | M+A | Shorten long URLs |
| M-1970 | url.dev | none | yes | no | 1 | M | Create short, temporary, self-destructing links that expire anywhere from a minute to a week. |
| M-2209 | UrlBae | apiKey | yes | yes | 1 | M+A | Simple and efficient short link creation |
| M-0587 | Urlmskr | ? | ? | ? | 2 | M | Easy and fast masked, shortened link creation. |
| M-1969 | Urlmskr | none | yes | no | 2 | M | Easy and fast masked, shortened link creation |

### 3.x Umum — 1 entri (no-auth 1, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-044 | Dayoff API | none | ? | ? | 1 | ID | Api untuk mendapatkan data hari libur nasional dan cuti bersama di Indonesia. |

### 3.x Utilitas — 7 entri (no-auth 7, HTTPS-yes 0, auth-? 0)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| ID-093 | Daftar nama Bank di Indonesia | none | ? | ? | 1 | ID | Daftar Bank yang ada di Indonesia (Gratis) |
| ID-094 | Distrowatch API (unofficial) | none | ? | ? | 1 | ID | API untuk mendapatkan informasi seputar Linux. |
| ID-095 | Google Playstore | none | ? | ? | 1 | ID | Google playstore API. |
| ID-096 | Google Trends | none | ? | ? | 1 | ID | Realtime Google Trends API. |
| ID-097 | Indiwtf API | none | ? | ? | 1 | ID | Sebuah API sederhana untuk mengecek apakah sebuah website diblokir di Indonesia atau tidak. |
| ID-098 | Screenshot API | none | ? | ? | 1 | ID | Sebuah API screenshot gratis untuk mengonversi web ke gambar atau PDF. Mendukung tampilan desktop d… |
| ID-099 | Translasi | none | ? | ? | 1 | ID | API translasi dengan google translate/baidu translate engine. |

### 3.x Vehicle — 18 entri (no-auth 2, HTTPS-yes 6, auth-? 2)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-0107 | Auto.dev | apiKey | ? | unknown | 1 | M+A | Automotive data APIs for VIN decoding, vehicle listings, payments, recalls, and specs. |
| M-1592 | Brazilian Vehicles and Prices | ? | ? | ? | 2 | M | Vehicles information from Fundação Instituto de Pesquisas Econômicas - Fipe. |
| M-2208 | Brazilian Vehicles and Prices | none | yes | no | 2 | M | Vehicles information from Fundação Instituto de Pesquisas Econômicas - Fipe |
| M-0027 | Car List API | apiKey | ? | yes | 1 | M+A | Vehicle data API for year, make, model, trim, engine specs, powersports, make logos and VIN decodin… |
| M-0296 | CarAPI | apiKey | ? | no | 1 | M+A | The developer friendly vehicle API. Make, model, trims and more via a RESTFul API. |
| M-0380 | CarsXE | apiKey | ? | no | 1 | M+A | CarsXE API provides comprehensive data on vehicles, including VIN decoding &amp; specifications, li… |
| M-0210 | CarVector | apiKey | ? | yes | 1 | M+A | Vehicle specs, images, federal recalls, and DTC codes for 12,000+ vehicles (1925–2029). |
| M-1286 | Helipaddy sites | apiKey | ? | unknown | 2 | M+A | Helicopter and passenger drone landing site directory, Helipaddy data and much more. |
| M-2207 | Helipaddy sites | apiKey | yes | no | 2 | M+A | Helicopter and passenger drone landing site directory, Helipaddy data and much more |
| M-1191 | Kelley Blue Book | apiKey | ? | no | 2 | M+A | Vehicle info, pricing, configuration, plus much more. |
| M-2206 | Kelley Blue Book | apiKey | yes | no | 2 | M+A | Vehicle info, pricing, configuration, plus much more |
| M-1129 | Mercedes-Benz | apiKey | ? | no | 2 | M+A | Telematics data, remotely access vehicle functions, car configurator, locate service dealers. |
| M-2205 | Mercedes-Benz | apiKey | yes | no | 2 | M+A | Telematics data, remotely access vehicle functions, car configurator, locate service dealers |
| M-1077 | NHTSA | ? | ? | ? | 2 | M | NHTSA Product Information Catalog and Vehicle Listing. |
| M-2204 | NHTSA | none | yes | no | 2 | M | NHTSA Product Information Catalog and Vehicle Listing |
| M-0857 | Smartcar | OAuth | ? | yes | 2 | M+A | Lock and unlock vehicles and get data like odometer reading and location. Works on most new cars. |
| M-2203 | Smartcar | OAuth | yes | yes | 2 | M+A | Lock and unlock vehicles and get data like odometer reading and location. Works on most new cars |
| M-0003 | TrafficEye.AI | apiKey | ? | unknown | 1 | M+A | ANPR/ALPR and vehicle recognition API for license plate OCR, country, make, model, generation, colo… |

### 3.x Video — 107 entri (no-auth 31, HTTPS-yes 47, auth-? 29)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1670 | An API of Ice And Fire | ? | ? | ? | 2 | M | Game Of Thrones API. |
| M-2202 | An API of Ice And Fire | none | yes | no | 2 | M | Game Of Thrones API |
| M-0500 | Bob&#x27;s Burgers API | ? | ? | ? | 2 | M | The Bob&#x27;s Burgers API contains data for hundreds of characters, episodes, running gags, and im… |
| M-2201 | Bob&#x27;s Burgers API | none | yes | yes | 2 | M | The Bob&#x27;s Burgers API contains data for hundreds of characters, episodes, running gags, and im… |
| M-2200 | Breaking Bad | none | yes | no | 1 | M | Breaking Bad API |
| M-1591 | Breaking Bad Quotes | ? | ? | ? | 2 | M | Some Breaking Bad quotes. |
| M-2199 | Breaking Bad Quotes | none | yes | no | 2 | M | Some Breaking Bad quotes |
| M-0562 | Buffy the Vampire Slayer and Angel | ? | ? | ? | 2 | M | Get episode, cast and crew data from Buffy the Vampire Slayer and Angel. |
| M-1968 | Buffy the Vampire Slayer and Angel | none | yes | yes | 2 | M | Get episode, cast and crew data from Buffy the Vampire Slayer and Angel |
| M-1577 | Catalogopolis | ? | ? | ? | 2 | M | Doctor Who API. |
| M-2198 | Catalogopolis | none | yes | no | 2 | M | Doctor Who API |
| M-2197 | Catch The Show | none | yes | no | 1 | M | REST API for next-episode.net |
| M-0372 | Compress Video API | apiKey | ? | yes | 1 | M+A | Compress video files through an asynchronous workflow, a practical API for large-scale or long-dura… |
| M-1470 | Czech Television | ? | ? | ? | 2 | M | TV programme of Czech TV. |
| M-2196 | Czech Television | none | no | no | 2 | M | TV programme of Czech TV |
| M-1468 | Dailymotion | OAuth | ? | unknown | 2 | M+A | Dailymotion Developer API. |
| M-2195 | Dailymotion | OAuth | yes | no | 2 | M+A | Dailymotion Developer API |
| M-2194 | Dune | none | yes | yes | 1 | M | A simple API which provides you with book, character, movie and quotes JSON data |
| M-0384 | Eurovision Song Contest | ? | ? | ? | 1 | M | Unofficial Eurovision Song Contest API. |
| M-0272 | Extract Audio from Video API | apiKey | ? | yes | 1 | M+A | This API helps you extract audio from any video at scale. |
| M-1389 | Final Space | ? | ? | ? | 2 | M | Final Space API. |
| M-2193 | Final Space | none | yes | yes | 2 | M | Final Space API |
| M-1359 | Game of Thrones Quotes | ? | ? | ? | 2 | M | Some Game of Thrones quotes. |
| M-2192 | Game of Thrones Quotes | none | yes | no | 2 | M | Some Game of Thrones quotes |
| M-0584 | Gcore Streaming | apiKey | ? | yes | 2 | M+A | Scale to 100+ million viewers and beyond. Stream everything from online games to online events reli… |
| M-1967 | Gcore Streaming | apiKey | yes | yes | 2 | M+A | Scale to 100+ million viewers and beyond. Stream everything from online games to online events reli… |
| M-0413 | Generate Thumbnail from video API | apiKey | ? | yes | 2 | M+A | This API generates image thumbnails from any input video file, in the desired size (pixels). The AP… |
| M-1904 | Generate Thumbnail from video API | apiKey | yes | yes | 2 | M+A | This API generates image thumbnails from any input video file, in the desired size (pixels). The AP… |
| M-0330 | GIF from Video API | apiKey | ? | yes | 1 | M+A | This API helps you generate GIF from any video. |
| M-1293 | Harry Potter Characters | ? | ? | ? | 2 | M | Harry Potter Characters Data with with imagery. |
| M-1966 | Harry Potter Characters | none | yes | no | 2 | M | Harry Potter Characters Data with with imagery |
| M-2191 | Harry Potter Charactes | none | yes | no | 1 | M | Harry Potter Characters Data with with imagery |
| M-0279 | Hunt | apiKey | ? | yes | 1 | M+A | Video To API. Get video or audio and metadata for all video platforms with one provider. |
| M-0008 | Hyperserve | apiKey | ? | yes | 1 | M+A | Video backend API to upload any format, transcode to MP4, and deliver via CDN. |
| M-0055 | iLoveVideoEditor | apiKey | ? | no | 1 | M+A | Render videos from JSON: motion templates, effects, transitions, batch rendering. |
| M-0449 | IMDb | apiKey | ? | unknown | 2 | M+A | API for receiving movie, serial and cast information. |
| M-2190 | IMDb | apiKey | yes | no | 2 | M+A | API for receiving movie, serial and cast information |
| M-1251 | IMDbOT | ? | ? | ? | 2 | M | Unofficial IMDb Movie / Series Information. |
| M-2189 | IMDbOT | none | yes | yes | 2 | M | Unofficial IMDb Movie / Series Information |
| M-1201 | JSON2Video | apiKey | ? | no | 2 | M+A | Create and edit videos programmatically: watermarks,resizing,slideshows,voice-over,text animations. |
| M-2188 | JSON2Video | apiKey | yes | no | 2 | M+A | Create and edit videos programmatically: watermarks,resizing,slideshows,voice-over,text animations |
| M-1160 | Lucifer Quotes | ? | ? | ? | 2 | M | Returns Lucifer quotes. |
| M-2187 | Lucifer Quotes | none | yes | no | 2 | M | Returns Lucifer quotes |
| M-1137 | MCU Countdown | ? | ? | ? | 2 | M | A Countdown to the next MCU Film. |
| M-2186 | MCU Countdown | none | yes | yes | 2 | M | A Countdown to the next MCU Film |
| M-2185 | Motivational Quotes | none | yes | no | 1 | M | Random Motivational Quotes |
| M-1106 | Movie Quote | ? | ? | ? | 2 | M | Random Movie and Series Quotes. |
| M-2184 | Movie Quote | none | yes | yes | 2 | M | Random Movie and Series Quotes |
| M-0570 | Mux | apiKey | ? | unknown | 2 | M+A | Mux Video is an API that enables developers to build unique live and on-demand video experiences. |
| M-1965 | Mux | apiKey | yes | no | 2 | M+A | Mux Video is an API that enables developers to build unique live and on-demand video experiences |
| M-1006 | Open Movie Database | apiKey | ? | unknown | 2 | M+A | Movie information. |
| M-2183 | Open Movie Database | apiKey | yes | no | 2 | M+A | Movie information |
| M-2182 | Owen Wilson Wow | none | yes | yes | 1 | M | API for actor Owen Wilson&#x27;s &quot;wow&quot; exclamations in movies |
| M-0304 | Rendi | apiKey | ? | no | 1 | M+A | FFmpeg API. |
| M-0100 | Rendobar | apiKey | ? | no | 1 | M+A | Serverless FFmpeg in the cloud for video and audio transcoding, trimming and conversion. |
| M-0891 | Ron Swanson Quotes | ? | ? | ? | 2 | M | Television. |
| M-2181 | Ron Swanson Quotes | none | yes | no | 2 | M | Television |
| M-0270 | Rules of Acquisition | ? | ? | ? | 1 | M | Ferengi Rules of Acquisition from Star Trek with episode references. |
| M-0216 | Shoof Aflam | ? | ? | ? | 1 | M | Arabic streaming guide — search 14,000+ movies/series, platform availability across 18 services. |
| M-0600 | Shotstack | apiKey | ? | unknown | 2 | M+A | Cloud-based video editing API. |
| M-1964 | Shotstack | apiKey | yes | no | 2 | M+A | Cloud-based video editing API |
| M-0863 | Simkl | apiKey | ? | unknown | 2 | M+A | Movie, TV and Anime data. |
| M-2180 | Simkl | apiKey | yes | no | 2 | M+A | Movie, TV and Anime data |
| M-0560 | South Park Quotes | ? | ? | ? | 2 | M | Get some quotes from South Park, mmkay! |
| M-1963 | South Park Quotes | none | yes | no | 2 | M | Get some quotes from South Park, mmkay! |
| M-0836 | STAPI | ? | ? | ? | 2 | M | Information on all things Star Trek. |
| M-2179 | STAPI | none | yes | yes | 2 | M | Information on all things Star Trek |
| M-0355 | Star Wars Databank | ? | ? | ? | 1 | M | Info and data from the Star Wars databank in the form of an API. |
| M-0827 | Stranger Things Quotes | ? | ? | ? | 2 | M | Returns Stranger Things quotes. |
| M-2178 | Stranger Things Quotes | none | yes | no | 2 | M | Returns Stranger Things quotes |
| M-2177 | Stream | none | yes | no | 1 | M | Czech internet television, films, series and online videos for free |
| M-0825 | Stromberg Quotes | ? | ? | ? | 2 | M | Returns Stromberg quotes and more. |
| M-2176 | Stromberg Quotes | none | yes | no | 2 | M | Returns Stromberg quotes and more |
| M-0566 | Supernatural Quotes | ? | ? | ? | 3 | M | 100+ Supernatural quotes. |
| M-0567 | Supernatural Quotes | ? | ? | ? | 3 | M | 100+ Supernatural quotes. |
| M-1962 | Supernatural Quotes | none | yes | no | 3 | M | 100+ Supernatural quotes |
| M-0820 | SWAPI | ? | ? | ? | 3 | M | All the Star Wars data you&#x27;ve ever wanted. |
| M-0821 | SWAPI | ? | ? | ? | 3 | M | All things Star Wars. |
| M-2175 | SWAPI | none | yes | yes | 3 | M | All things Star Wars |
| M-0819 | SWAPI GraphQL | ? | ? | ? | 2 | M | Star Wars GraphQL API. |
| M-2174 | SWAPI GraphQL | none | yes | no | 2 | M | Star Wars GraphQL API |
| M-0802 | The Lord of the Rings | apiKey | ? | unknown | 2 | M+A | The Lord of the Rings API. |
| M-2173 | The Lord of the Rings | apiKey | yes | no | 2 | M+A | The Lord of the Rings API |
| M-0797 | The Vampire Diaries | apiKey | ? | yes | 2 | M+A | TV Show Data. |
| M-2172 | The Vampire Diaries | apiKey | yes | yes | 2 | M+A | TV Show Data |
| M-0789 | ThronesApi | ? | ? | ? | 2 | M | Game Of Thrones Characters Data with imagery. |
| M-2171 | ThronesApi | none | yes | no | 2 | M | Game Of Thrones Characters Data with imagery |
| M-0782 | TMDb | apiKey | ? | unknown | 2 | M+A | Community-based movie data. |
| M-2170 | TMDb | apiKey | yes | no | 2 | M+A | Community-based movie data |
| M-2169 | TrailerAddict | apiKey | no | no | 1 | M+A | Easily embed trailers from TrailerAddict |
| M-0773 | Trakt | apiKey | ? | yes | 2 | M+A | Movie and TV Data. |
| M-2168 | Trakt | apiKey | yes | yes | 2 | M+A | Movie and TV Data |
| M-0071 | TranscriptAPI | apiKey | ? | unknown | 1 | M+A | YouTube video transcripts as JSON with timestamps, search and playlist endpoints. |
| M-0733 | TVDB | apiKey | ? | unknown | 2 | M+A | Television data. |
| M-2167 | TVDB | apiKey | yes | no | 2 | M+A | Television data |
| M-0732 | TVMaze | ? | ? | ? | 2 | M | TV Show Data. |
| M-2166 | TVMaze | none | no | no | 2 | M | TV Show Data |
| M-0716 | uNoGS | apiKey | ? | yes | 2 | M+A | Unofficial Netflix Online Global Search, Search all netflix regions in one place. |
| M-2165 | uNoGS | apiKey | yes | yes | 2 | M+A | Unofficial Netflix Online Global Search, Search all netflix regions in one place |
| M-0324 | Video Thumbnail API | apiKey | ? | yes | 1 | M+A | Create Video Thumbnails from any video or URL. |
| M-0687 | Vimeo | OAuth | ? | unknown | 2 | M+A | Vimeo Developer API. |
| M-2164 | Vimeo | OAuth | yes | no | 2 | M+A | Vimeo Developer API |
| M-0674 | Watchmode | apiKey | ? | unknown | 2 | M+A | API for finding out the streaming availability of movies &amp; shows. |
| M-2163 | Watchmode | apiKey | yes | no | 2 | M+A | API for finding out the streaming availability of movies &amp; shows |
| M-2162 | Web Series Quotes Generator | none | yes | yes | 1 | M | API generates various Web Series Quote Images |
| M-0641 | YouTube | OAuth | ? | unknown | 2 | M+A | Add YouTube functionality to your sites and apps. |
| M-2161 | YouTube | OAuth | yes | no | 2 | M+A | Add YouTube functionality to your sites and apps |

### 3.x Weather — 69 entri (no-auth 9, HTTPS-yes 30, auth-? 10)

| UID | Nama | Auth | HTTPS | CORS | Dup | Sumber | Deskripsi |
|---|---|---|---|---|---|---|---|
| M-1698 | 7Timer! | ? | ? | ? | 2 | M | Weather, especially for Astroweather. |
| M-2160 | 7Timer! | none | no | no | 2 | M | Weather, especially for Astroweather |
| M-1690 | AccuWeather | apiKey | ? | unknown | 2 | M+A | Weather and forecast data. |
| M-2159 | AccuWeather | apiKey | no | no | 2 | M+A | Weather and forecast data |
| M-1683 | Aemet | apiKey | ? | unknown | 2 | M+A | Weather and forecast data from Spain. |
| M-2158 | Aemet | apiKey | yes | no | 2 | M+A | Weather and forecast data from Spain |
| M-2157 | apilayer weatherstack | apiKey | yes | no | 1 | M+A | Real-Time &amp; Historical World Weather Data API |
| M-1658 | APIXU | apiKey | ? | unknown | 2 | M+A | Weather. |
| M-2156 | APIXU | apiKey | yes | no | 2 | M+A | Weather |
| M-1656 | AQICN | apiKey | ? | unknown | 2 | M+A | Air Quality Index Data for over 1000 cities. |
| M-2155 | AQICN | apiKey | yes | no | 2 | M+A | Air Quality Index Data for over 1000 cities |
| M-1644 | AviationWeather | ? | ? | ? | 2 | M | NOAA aviation weather forecasts and observations. |
| M-2154 | AviationWeather | none | yes | no | 2 | M | NOAA aviation weather forecasts and observations |
| M-1511 | ColorfulClouds | apiKey | ? | yes | 2 | M+A | Weather. |
| M-2153 | ColorfulClouds | apiKey | yes | yes | 2 | M+A | Weather |
| M-0236 | Data Commons | apiKey | ? | unknown | 1 | M+A | Open source initiative from Google. Global disaster events and statistics data. |
| M-1409 | Euskalmet | apiKey | ? | unknown | 2 | M+A | Meteorological data of the Basque Country. |
| M-2152 | Euskalmet | apiKey | yes | no | 2 | M+A | Meteorological data of the Basque Country |
| M-1375 | Foreca | OAuth | ? | unknown | 2 | M+A | Weather. |
| M-2151 | Foreca | OAuth | yes | no | 2 | M+A | Weather |
| M-0235 | GISTDA | apiKey | ? | unknown | 1 | M+A | Thailand natural disaster information. |
| M-0391 | GribStream | apiKey | ? | unknown | 1 | M+A | Global weather forecast API for any use. Leverage the NBM and GFS models. Great for bulk pulls. |
| M-0152 | Grill Index | ? | ? | ? | 1 | M | Scores grilling conditions 0–100 for any location: best cook window, week ahead, charcoal/gas/smoke… |
| M-1282 | HG Weather | apiKey | ? | yes | 2 | M+A | Provides weather forecast data for cities in Brazil. |
| M-2150 | HG Weather | apiKey | yes | yes | 2 | M+A | Provides weather forecast data for cities in Brazil |
| M-1280 | Hong Kong Obervatory | ? | ? | ? | 2 | M | Provide weather information, earthquake information, and climate data. |
| M-2149 | Hong Kong Obervatory | none | yes | no | 2 | M | Provide weather information, earthquake information, and climate data |
| M-0555 | Korea Meteorological Administration | apiKey | ? | unknown | 2 | M+A | Weather and climate data from KMA. |
| M-1961 | Korea Meteorological Administration | apiKey | yes | no | 2 | M+A | Weather and climate data from KMA |
| M-0617 | Met Office DataPoint | apiKey | ? | unknown | 2 | M+A | Weather data for the UK. |
| M-1959 | Met Office DataPoint | apiKey | yes | no | 2 | M+A | Weather data for the UK |
| M-2148 | MetaWeather | none | yes | no | 1 | M | Weather |
| M-0340 | Meteoblue | apiKey | ? | yes | 1 | M+A | Global weather data with 100+ weather variables, 14 days ahead and 4 days of history data. |
| M-1124 | Meteorologisk Institutt | User-Agent | ? | unknown | 2 | M+A | Weather and climate data. |
| M-2147 | Meteorologisk Institutt | User-Agent | yes | no | 2 | M+A | Weather and climate data |
| M-0591 | Meteosource | apiKey | ? | yes | 2 | M+A | Global weather forecasts based on machine learning and historical data. |
| M-1960 | Meteosource | apiKey | yes | no | 2 | M+A | Global weather forecasts based on machine learning and historical data |
| M-2146 | Micro Weather | apiKey | yes | no | 1 | M+A | Real time weather forecasts and historic data |
| M-0233 | NOAA NGDC | ? | ? | ? | 1 | M | Natural hazards data including earthquakes, tsunamis, and volcanic eruptions. |
| M-2145 | ODWeather | none | no | no | 1 | M | Weather and weather webcams |
| M-1061 | Oikolab | apiKey | ? | yes | 2 | M+A | 70+ years of global, hourly historical and forecast weather data from NOAA and ECMWF. |
| M-2144 | Oikolab | apiKey | yes | yes | 2 | M+A | 70+ years of global, hourly historical and forecast weather data from NOAA and ECMWF |
| M-1001 | Open-Meteo | ? | ? | ? | 2 | M | Global weather forecast API for non-commercial use. |
| M-2143 | Open-Meteo | none | yes | yes | 2 | M | Global weather forecast API for non-commercial use |
| M-0990 | openSenseMap | ? | ? | ? | 2 | M | Data from Personal Weather Stations called senseBoxes. |
| M-2142 | openSenseMap | none | yes | yes | 2 | M | Data from Personal Weather Stations called senseBoxes |
| M-0988 | OpenUV | apiKey | ? | unknown | 2 | M+A | Real-time UV Index Forecast. |
| M-2141 | OpenUV | apiKey | yes | no | 2 | M+A | Real-time UV Index Forecast |
| M-0987 | OpenWeatherMap | apiKey | ? | unknown | 2 | M+A | Weather. |
| M-2140 | OpenWeatherMap | apiKey | yes | no | 2 | M+A | Weather |
| M-0923 | QWeather | apiKey | ? | yes | 2 | M+A | Location-based weather data. |
| M-2139 | QWeather | apiKey | yes | yes | 2 | M+A | Location-based weather data |
| M-0920 | RainViewer | ? | ? | ? | 2 | M | Radar data collected from different websites across the Internet. |
| M-2138 | RainViewer | none | yes | no | 2 | M | Radar data collected from different websites across the Internet |
| M-0828 | Storm Glass | apiKey | ? | yes | 2 | M+A | Global marine weather from multiple sources. |
| M-2137 | Storm Glass | apiKey | yes | yes | 2 | M+A | Global marine weather from multiple sources |
| M-0778 | Tomorrow | apiKey | ? | unknown | 2 | M+A | Weather API Powered by Proprietary Technology. |
| M-2136 | Tomorrow | apiKey | yes | no | 2 | M+A | Weather API Powered by Proprietary Technology |
| M-0704 | US Weather | ? | ? | ? | 2 | M | US National Weather Service. |
| M-2135 | US Weather | none | yes | yes | 2 | M | US National Weather Service |
| M-0685 | Visual Crossing | apiKey | ? | yes | 2 | M+A | Global historical and weather forecast data. |
| M-2134 | Visual Crossing | apiKey | yes | yes | 2 | M+A | Global historical and weather forecast data |
| M-0672 | weather-api | ? | ? | ? | 1 | M | A RESTful free API to check the weather. |
| M-0671 | WeatherAPI | apiKey | ? | yes | 2 | M+A | Weather API with other stuff like Astronomy and Geolocation API. |
| M-2133 | WeatherAPI | apiKey | yes | yes | 2 | M+A | Weather API with other stuff like Astronomy and Geolocation API |
| M-0670 | Weatherbit | apiKey | ? | unknown | 2 | M+A | Weather. |
| M-2132 | Weatherbit | apiKey | yes | no | 2 | M+A | Weather |
| M-0644 | Yandex.Weather | apiKey | ? | no | 2 | M+A | Assesses weather condition in specific locations. |
| M-2131 | Yandex.Weather | apiKey | yes | no | 2 | M+A | Assesses weather condition in specific locations |

## 4. Grup tautan sama (29 grup — satu API di 2 kategori)

Seluruhnya dari `publicapi.dev`. 22 dari 29 adalah pasangan AI / Machine Learning — pola
cross-listing sistematis situs katalog, bukan 29 API berbeda. Perhatikan: nilai `https`/`auth`
untuk API yang sama dapat BERBEDA antar baris kembar (contoh: OpenAI — baris AI: https=no,
baris Machine Learning: https=yes). Itu inkonsistensi data katalog, bukan dua API berbeda.

| Tautan katalog | Baris |
|---|---|
| https://publicapi.dev/adopt-a-pet-api | M-3521 AdoptAPet [Animals] auth=apiKey https=yes; M-3542 AdoptAPet [Book] auth=apiKey https=yes |
| https://publicapi.dev/ai-for-thai-api | M-1790 AI For Thai [AI] auth=apiKey https=no; M-2682 AI For Thai [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/ai-ml-api | M-1788 AI/ML [AI] auth=apiKey https=no; M-2025 AI/ML API [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/clarifai-api | M-1786 Clarifai [AI] auth=OAuth https=no; M-2681 Clarifai [Machine Learning] auth=OAuth https=yes |
| https://publicapi.dev/cloudmersive-api | M-1785 Cloudmersive [AI] auth=apiKey https=no; M-2680 Cloudmersive [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/cloudmersive-validate-api | M-2535 Cloudmersive Validate [Phone] auth=apiKey https=yes; M-3109 Cloudmersive Validate [Email] auth=apiKey https=yes |
| https://publicapi.dev/cohere-api | M-1783 Cohere [AI] auth=apiKey https=no; M-2024 Cohere [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/databricks-api | M-1887 Databricks [Cloud Storage & File Sharing] auth=apiKey https=no; M-3245 Databricks [Development] auth=apiKey https=yes |
| https://publicapi.dev/dialogflow-api | M-1781 Dialogflow [AI] auth=apiKey https=no; M-2678 Dialogflow [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/eden-api | M-1780 Eden [AI] auth=apiKey https=no; M-2023 Eden [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/fuck-off-as-a-service-api | M-2057 Fuck Off As A Service [Entertainment] auth=none https=yes; M-2405 Fuck Off as a Service [Social] auth=none https=yes |
| https://publicapi.dev/geekflare-api | M-1713 Geekflare API [Development] auth=API Key https=yes; M-1727 Geekflare [AI] auth=API Key https=no |
| https://publicapi.dev/gladia-api | M-1777 Gladia [AI] auth=apiKey https=no; M-2022 Gladia [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/imagga-api | M-1774 Imagga [AI] auth=apiKey https=no; M-2675 Imagga [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/inferdo-api | M-1773 Inferdo [AI] auth=apiKey https=no; M-2674 Inferdo [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/irisnet-api | M-1772 Irisnet [AI] auth=apiKey https=no; M-2672 Irisnet [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/joke-api | M-2056 JokeAPI [Entertainment] auth=none https=yes; M-2945 JokeAPI [Games & Comics] auth=none https=yes |
| https://publicapi.dev/keen-io-api | M-1771 Keen IO [AI] auth=apiKey https=no; M-2671 Keen IO [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/machinetutors-api | M-1770 Machinetutors [AI] auth=apiKey https=no; M-2670 Machinetutors [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/messenger-x-io-api | M-1769 MessengerX.io [AI] auth=apiKey https=no; M-2669 MessengerX.io [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/nlp-cloud-api | M-1768 NLP Cloud [AI] auth=apiKey https=no; M-2668 NLP Cloud [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/open-ai-api | M-1767 OpenAI [AI] auth=apiKey https=no; M-2021 OpenAI [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/perspective-api | M-1766 Perspective [AI] auth=apiKey https=no; M-2666 Perspective [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/roboflow-universe-api | M-1765 Roboflow Universe [AI] auth=apiKey https=no; M-2665 Roboflow Universe [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/sky-biometry-api | M-1764 SkyBiometry [AI] auth=apiKey https=no; M-2664 SkyBiometry [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/spotify-api | M-2003 Spotify [Podcasts] auth=OAuth https=yes; M-2631 Spotify [Music] auth=OAuth https=yes |
| https://publicapi.dev/summarize-text-with-ai-api | M-1762 Summarize Text with AI [AI] auth=apiKey https=no; M-2020 Summarize Text with AI [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/unplugg-api | M-1759 Unplugg [AI] auth=apiKey https=no; M-2662 Unplugg [Machine Learning] auth=apiKey https=yes |
| https://publicapi.dev/wolfram-alpha-api | M-1758 WolframAlpha [AI] auth=apiKey https=no; M-2661 WolframAlpha [Machine Learning] auth=apiKey https=yes |

## 5. Katalog Indonesia — ringkasan bucket sapuan 2026-11-26

Klasifikasi dari `docs/PUBLIC_API_STATUS.md` (sapuan GET read-only, 2026-11-26 — kondisi dapat
berubah; Fase 2 wajib menyapu ulang). Detail per entri ada di §3 (kategori Indonesia) dan
`01-API-QUALITY-ANALYSIS.md` §5.

| Bucket | Jumlah | Arti |
|---|---|---|
| IN_USE | 12 | Hidup dan sudah jadi tool (NUS-01..12 + CORE-16) |
| CANDIDATE | 7 | Hidup dan layak jadi tool baru (shortlist P0 Fase 2) |
| ALIVE_UNUSED | 11 | Hidup tetapi tidak dipakai (duplikat / di luar tema / kedaluwarsa) |
| UNPROVEN | 48 | Dokumentasi hidup, endpoint tidak terbukti (README tanpa host / self-host) |
| DEAD | 19 | Host mati (402/403/404/500/DNS) pada 2026-11-26 |
| NON_HOSTED | 5 | Bukan API ter-hosting (library / wrapper / butuh token Meta) |
| **Total** | **102** | |

## 6. Catatan kualitas data katalog (ringkas; detail di 01-API-QUALITY-ANALYSIS.md)

1. **1.703 → 670**: penggabungan MAIN+AUTH menyelesaikan 1.033 entri `publicapis.dev` yang
   tadinya null; 670 tetap tidak diketahui auth-nya.
2. **HTTPS tetap gelap untuk semua `publicapis.dev`**: file AUTH tidak membawa field https
   untuk 1.036 entrinya (semua null) — jadi 1.706 baris gabungan (670 + 1.036) tidak punya
   status HTTPS dari katalog mana pun.
3. **Entitas HTML di nama kategori/deskripsi**: `&amp;`, `&#x27;` (mis. `Games &amp; Comics`,
   `BigDataCloud&#x27;s Free API`) — sudah dinormalisasi di inventory ini.
4. **Kategori `Book` (1 entri) vs `Books` (51)**: `Book` hanya berisi AdoptAPet (juga ada di
   Animals) — salah klasifikasi katalog. Kategori `All` (1 entri, SniffCat) hanya ada di
   file AUTH — kategori sampah dari scrape.
5. **Tidak ada field lisensi, rate limit, free-tier, atau endpoint** di katalog mana pun.
   Semua itu = UNVERIFIED sampai Fase 2.
6. **CORS tidak relevan untuk Android native** (tidak ada origin browser); hanya relevan bila
   API dipanggil dari WebView. Nilai cors tetap dicatat apa adanya.

## 7. Indeks berkas kerja

- `_work/01-merged-inventory.json` — seluruh 3.647 baris dengan semua field gabungan
  (termasuk deskripsi lengkap, grup duplikat, bucket Indonesia).
- `_work/build_inventory.py` — skrip yang menghasilkan inventory ini (dapat dijalankan ulang).
- Dokumen analisis: `01-API-CATEGORY-MATRIX.md`, `01-API-DUPLICATE-ANALYSIS.md`,
  `01-API-QUALITY-ANALYSIS.md`, `01-API-EXCLUSION-LIST.md`.
