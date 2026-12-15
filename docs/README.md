# Advanced Shop Finder Documentation

[Fumadocs](https://fumadocs.dev) を [TanStack Start](https://tanstack.com/start) の上で動かし、[Vite+](https://viteplus.dev/) (`vp`) でビルドするドキュメントサイトです。
日本語 (`ja`, デフォルト) と英語 (`en`) のバイリンガル構成です。

## 開発

```bash
pnpm install
pnpm dev
```

`http://localhost:3000/` で日本語版、`http://localhost:3000/en/` で英語版を開けます。リポジトリ直下からは `task docs` でも起動できます。

## コマンド

| コマンド | 内容 |
|---------|------|
| `pnpm dev` | 開発サーバーを起動する (`vp dev`) |
| `pnpm build` | すべてのページをプリレンダーし、静的サイトを `out/` に出力する (`vp build`) |
| `pnpm preview` | ビルドしたサイトを確認する (`vp preview`) |
| `pnpm check` | フォーマットとリントを行い、修正できるものは修正する (`vp check --fix`) |
| `pnpm check:ci` | フォーマットとリントを検証する (`vp check`) |
| `pnpm typecheck` | 型チェックを行う (`tsc --noEmit`) |

`docs/` を変更した場合は、`pnpm check:ci`、`pnpm typecheck`、`pnpm build` が通ることを確認してください。
サブパスに配置する場合は `BASE_PATH` (例: `/advancedshopfinder/<sha>/docs`) を渡してビルドします。

## URL

ドキュメントはサイトのルートに置きます。

- 日本語: `/`、`/usage/commands/` など
- 英語: `/en/`、`/en/usage/commands/` など

MDX からほかのページへリンクするときは、この URL (`/config/server`、`/en/config/server`) を書きます。`BASE_PATH` はビルド時に付きます。

## コンテンツ

- `content/docs/**` … MDX ドキュメント本体
  - `*.mdx` … 日本語 (デフォルト)
  - `*.en.mdx` … 英語
  - `meta.json` / `meta.en.json` … サイドバーの並び・カテゴリ

`llms.txt` / `llms-full.txt` には日本語のページを載せます。

## 構成

| パス | 役割 |
|------|------|
| `src/routes/` | TanStack Start のルート (ドキュメントページ、検索インデックス、`llms.txt` など) |
| `src/lib/i18n.ts` | 言語の設定 (既定の言語と URL の付け方) |
| `src/lib/translations.ts` | fumadocs-ui の文言の訳と言語の表示名 |
| `src/lib/shared.ts` | サイト名、GitHub リポジトリ、Modrinth の URL |
| `src/lib/search.ts` | 検索の条件 (言語ごとのインデックス、日本語の助詞の除外) |
| `src/styles/` | Tailwind CSS (fumadocs-ui) と Chlorophyll のデザイントークンの CSS |
| `vite.config.ts` | Vite+ の設定 (プラグイン、プリレンダー、フォーマット、リント) |
| `pnpm-workspace.yaml` | Vite+ のバージョン (catalog) と pnpm の設定 |
| `panda.config.ts` | Chlorophyll のプリセットからデザイントークンを生成する Panda CSS の設定 |
| `public/` | そのまま出力される静的ファイル (`CNAME` など) |

`src/routeTree.gen.ts` はルートから自動生成されるファイルです。手で編集しないでください。
