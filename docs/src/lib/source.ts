import { llms, loader } from "fumadocs-core/source";
import { defineDocs } from "fumadocs-mdx/macro";

import { i18n } from "./i18n";

export const docs = defineDocs({
    dir: "content/docs",
    docs: {
        async: true,
        postprocess: {
            // llms-full.txt 用に処理済みの Markdown を残す
            includeProcessedMarkdown: true,
        },
    },
});

// ドキュメントはサイトのルートに置く (日本語は /、英語は /en/)
export const source = loader({
    source: docs.toFumadocsSource(),
    baseUrl: "/",
    i18n,
});

// page.url は baseUrl (/) から始まり、Vite の base (BASE_PATH) を含まない
// llms.txt はルーターを通らないため、配置先のサブパスと末尾スラッシュをここで付ける
function toPublicUrl(url: string) {
    return `${import.meta.env.BASE_URL.replace(/\/+$/, "")}${url.replace(/\/+$/, "")}/`;
}

// llms.txt / llms-full.txt は既定の言語 (日本語) のページだけを載せる
export const docsLlms = llms(source, {
    renderUrl: (node) => toPublicUrl(node.url),
    renderPage: async (page) => `# ${page.data.title} (${toPublicUrl(page.url)})

${await page.data.getText("processed")}`,
});
