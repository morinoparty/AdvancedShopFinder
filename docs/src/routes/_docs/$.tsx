import { createFileRoute, notFound } from "@tanstack/react-router";
import { DocsBody, DocsDescription, DocsPage, DocsTitle } from "fumadocs-ui/layouts/docs/page";
import { Suspense, use } from "react";

import { useMDXComponents } from "@/components/mdx";
import { PageActions } from "@/components/page-actions";
import { loadDocsIndex } from "@/lib/docs-index";
import { i18n, type Locale } from "@/lib/i18n";
import { appName } from "@/lib/shared";
import { docs } from "@/lib/source";

// ドキュメントはサイトのルート (BASE_PATH 直下) に置く。トップページは空の splat (index.mdx) になる
// 英語のページは /en/ の下に置く (日本語は言語のセグメントを付けない)
// /api/search.json・/llms.txt・/404 などの個別のルートは、TanStack Router のルートの順位付けによりこの splat より優先される
// 静的サイトとして配信するため、サーバー関数は使わない
// ローダーはサーバー (プリレンダー) とブラウザの両方で動く。ページの一覧はブラウザの source から読めないため、
// 索引 (api/docs.json) から引き、MDX の本文だけを fumadocs-mdx/macro のコレクションから読み込む
export const Route = createFileRoute("/_docs/$")({
    component: Page,
    loader: async ({ params }) => {
        const slugs = params._splat?.split("/").filter((v) => v.length > 0) ?? [];
        const lang = i18n.languages.find((v) => v !== i18n.defaultLanguage && v === slugs[0]) ?? i18n.defaultLanguage;
        if (lang !== i18n.defaultLanguage) slugs.shift();
        const index = await loadDocsIndex();
        const page = index.pages[lang][slugs.join("/")];
        if (!page) throw notFound();

        await docs.getPage(page.path)?.preload();
        return { lang, ...page };
    },
    head: ({ loaderData }) => ({
        meta: loaderData
            ? [
                  { title: `${loaderData.title} | ${appName}` },
                  ...(loaderData.description ? [{ name: "description", content: loaderData.description }] : []),
              ]
            : [],
    }),
});

function Content({ path, lang }: { path: string; lang: Locale }) {
    const page = docs.getPage(path);
    if (!page) throw new Error(`unknown page: ${path}`);

    const { toc } = use(page.load());
    const MDX = page.body;

    return (
        <DocsPage toc={toc} tableOfContent={{ style: "clerk" }}>
            <DocsTitle>{page.title}</DocsTitle>
            <DocsDescription>{page.description}</DocsDescription>
            <PageActions path={path} title={page.title ?? path} lang={lang} />
            <DocsBody>
                <MDX components={useMDXComponents()} />
            </DocsBody>
        </DocsPage>
    );
}

function Page() {
    const { path, lang } = Route.useLoaderData();

    return (
        <Suspense>
            <Content path={path} lang={lang} />
        </Suspense>
    );
}
