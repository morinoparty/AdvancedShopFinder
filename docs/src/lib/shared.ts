export const appName = "Advanced Shop Finder";

export const gitConfig = {
    user: "morinoparty",
    repo: "AdvancedShopFinder",
    branch: "master",
};

export const modrinthUrl: string | undefined = "https://modrinth.com/plugin/advancedshopfinder";

// BASE_URL は Vite の base (例: /advancedshopfinder/<sha>/docs/、GitHub Pages のカスタムドメインなら /)。静的ファイルの URL には base を付ける
export const searchIndexUrl = `${import.meta.env.BASE_URL}api/search.json`;
export const docsIndexUrl = `${import.meta.env.BASE_URL}api/docs.json`;

// ドキュメントの全文 (src/routes/llms-full[.]txt.ts、既定の言語のページのみ)。base は fumadocs-ui のボタンが付けるため含めない
export const llmsFullPath = "/llms-full.txt";
