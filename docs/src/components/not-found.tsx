import { useLocation } from "@tanstack/react-router";
import { HomeLayout } from "fumadocs-ui/layouts/home";
import { DefaultNotFound } from "fumadocs-ui/layouts/home/not-found";

import { localeFromPath } from "@/lib/i18n";
import { baseOptions } from "@/lib/layout.shared";

export function NotFound() {
    const locale = localeFromPath(useLocation({ select: (location) => location.pathname }));

    return (
        <HomeLayout {...baseOptions(locale)}>
            <DefaultNotFound />
        </HomeLayout>
    );
}
