"use client";

import { libraryCopy } from "@/lib/library-copy";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { ArrowLeft, Clapperboard, GraduationCap, Home, Menu, Search, X } from "lucide-react";

const navItems = [
  { href: "/", label: "home", icon: Home },
  { href: "/resources", label: "browseResources", icon: GraduationCap },
  { href: "/search", label: "search", icon: Search }
] as const;

export function PublicMobileNav({ languageCode = "en" }: { languageCode?: string }) {
  const { text: t } = libraryCopy(languageCode);
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const isResourceRoute = pathname.startsWith("/resources/") || pathname.startsWith("/videos/");

  useEffect(() => {
    document.documentElement.lang = languageCode;
    document.title = libraryCopy(languageCode).text("siteTitle");
  }, [languageCode]);

  useEffect(() => {
    if (!open) return;

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") setOpen(false);
    };

    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", onKeyDown);
    return () => {
      document.body.style.overflow = "";
      window.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  return (
    <div className="md:hidden">
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="grid size-11 place-items-center rounded-lg border border-[#d8dde5] bg-white text-[#243447]"
        aria-label={t("openMenu")}
        aria-expanded={open}
      >
        <Menu className="size-5" />
      </button>

      {open && (
        <div className="fixed inset-0 top-16 z-50">
          <button
            type="button"
            className="absolute inset-0 bg-[#243447]/45"
            aria-label={t("closeMenu")}
            onClick={() => setOpen(false)}
          />
          <aside className="absolute right-0 top-0 h-[calc(100vh-64px)] w-[min(86vw,340px)] overflow-y-auto bg-white shadow-2xl ring-1 ring-[#d8dde5]">
            <div className="sticky top-0 border-b border-[#edf0f3] bg-white p-5">
              <div className="mb-5 flex items-start justify-between gap-4">
                <div className="flex items-center gap-3">
                  <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-[#a64026] text-white">
                    <GraduationCap className="size-5" />
                  </span>
                  <div>
                    <p className="text-xs font-extrabold uppercase tracking-wide text-[#a64026]">{t("siteTitle")}</p>
                    <p className="text-xl font-extrabold text-[#243447]">{t("menu")}</p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setOpen(false)}
                  className="grid size-10 place-items-center rounded-lg border border-[#d8dde5] text-[#243447]"
                  aria-label={t("closeMenu")}
                >
                  <X className="size-5" />
                </button>
              </div>
              <p className="text-sm leading-relaxed text-[#6b7c8f]">
                {t("videoStyleHelp")}
              </p>
            </div>

            <div className="space-y-4 p-5">
              {isResourceRoute && (
                <button type="button" onClick={() => window.history.back()} className="mlp-drawer-link w-full">
                  <ArrowLeft className="size-5" /> {t("previousLevel")}
                </button>
              )}

              <div className="space-y-2">
                <p className="px-1 text-xs font-extrabold uppercase tracking-wide text-[#8b9bad]">{t("navigation")}</p>
                {navItems.map((item) => {
                  const Icon = item.icon;
                  const active = pathname === item.href || (item.href === "/resources" && pathname.startsWith("/resources"));
                  return (
                    <Link
                      key={item.href}
                      href={item.href === "/search" ? `/search?language=${languageCode}` : item.href}
                      onClick={() => setOpen(false)}
                      className={`mlp-drawer-link ${active ? "is-active" : ""}`}
                    >
                      <Icon className="size-5" /> {t(item.label)}
                    </Link>
                  );
                })}
              </div>

              <div className="rounded-xl bg-[#f7f8fa] p-4 ring-1 ring-[#edf0f3]">
                <p className="text-sm font-extrabold text-[#243447]">{t("forEducators")}</p>
                <p className="mt-1 text-sm leading-relaxed text-[#6b7c8f]">{t("studioCaption")}</p>
                <Link href="/studio" onClick={() => setOpen(false)} className="mlp-btn-primary mt-4 w-full">
                  <Clapperboard className="size-4" /> {t("studio")}
                </Link>
              </div>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
}
