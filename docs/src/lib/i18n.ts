import { defineI18n } from "fumadocs-core/i18n";

// 日本語 (既定) と英語の 2 言語。content/docs の *.en.mdx / meta.en.json が英語版
// 既定の言語はサイトのルート (/usage/commands/)、英語は /en/ の下 (/en/usage/commands/) に置く
export const i18n = defineI18n({
    defaultLanguage: "ja",
    languages: ["ja", "en"],
    hideLocale: "default-locale",
});

export type Locale = (typeof i18n.languages)[number];

/** BASE_PATH を除いたパス (/en/usage/commands/ など) から言語を求める */
export function localeFromPath(pathname: string): Locale {
    const first = pathname.split("/").find((v) => v.length > 0);
    return i18n.languages.find((lang) => lang !== i18n.defaultLanguage && lang === first) ?? i18n.defaultLanguage;
}

/** 言語ごとのドキュメントのトップ (/ と /en/) */
export function localeRoot(locale: Locale): string {
    return locale === i18n.defaultLanguage ? "/" : `/${locale}/`;
}
