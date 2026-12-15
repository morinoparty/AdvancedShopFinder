import { staticClient } from "fumadocs-core/search/client/orama-static";

import { i18n, type Locale } from "./i18n";
import { searchIndexUrl } from "./shared";

// 検索語としては意味を持たず、ほぼすべての文に一致してしまう日本語の助詞
const particles = new Set(["の", "を", "に", "は", "が", "で", "と", "も", "へ", "や"]);

// インデックスは URL ごとにキャッシュされるため、条件の違うクライアントを並べても読み込みは 1 回で済む
// 言語ごとに、上から順に試し、最初に見つかった結果を使う
const clients = Object.fromEntries(
    i18n.languages.map((locale) => [
        locale,
        [
            // すべての語を含むもの
            staticClient({ from: searchIndexUrl, locale, search: { threshold: 0 } }),
            // いずれかの語を含むもの (「ページを追加したい」のような文での検索)
            staticClient({ from: searchIndexUrl, locale }),
            // 1 文字違いまで許すもの (basepath → BASE_PATH)。短い日本語の語では無関係な語にも一致するため、最後に試す
            staticClient({ from: searchIndexUrl, locale, search: { threshold: 0, tolerance: 1 } }),
        ],
    ]),
) as Record<Locale, ReturnType<typeof staticClient>[]>;

/**
 * 日本語の検索語から助詞を取り除き、空白区切りにする (開発サーバーの起動 → 開発サーバー 起動)
 *
 * 日本語以外、助詞だけの検索語、Intl.Segmenter のないブラウザでは、入力をそのまま返す
 */
export function toKeywords(query: string, locale: Locale): string {
    if (locale !== "ja" || typeof Intl.Segmenter !== "function") return query;

    const segments = new Intl.Segmenter("ja", { granularity: "word" }).segment(query);
    const keywords = Array.from(segments, ({ segment }) => (particles.has(segment) ? " " : segment))
        .join("")
        .trim();
    return keywords || query;
}

/** 表示中の言語のページを、厳しい条件から順に検索し、最初に見つかった結果を返す */
export async function searchDocs(query: string, locale: Locale) {
    const keywords = toKeywords(query, locale);
    for (const client of clients[locale]) {
        const results = await client.search(keywords);
        if (results.length > 0) return results;
    }
    return [];
}
