import { libraryCopy } from "@/lib/library-copy";
import Link from "next/link";
import { Circle, Globe, GraduationCap, Play } from "lucide-react";
import { prisma } from "@/lib/prisma";

export async function PublicFooter({ languageCode = "en" }: { languageCode?: string } = {}) {
  const { text: t } = libraryCopy(languageCode);
  const settings = await prisma.settings.findUnique({ where: { id: 1 } });
  return (
    <>
      {/* Grows to push the footer to the bottom of short pages; 3.5rem gap otherwise. */}
      <div aria-hidden className="min-h-14 flex-1" />
      <footer className="bg-[#624237] text-white">
        <div className="mlp-container grid gap-8 py-9 sm:py-10 md:grid-cols-[1.4fr_1fr_1fr] md:gap-10">
          <div>
            <div className="mb-4 flex items-center gap-2 text-lg font-extrabold">
              <GraduationCap className="size-5" />{" "}
              {languageCode === "en" ? settings?.siteTitle ?? t("siteTitle") : t("siteTitle")}
            </div>
            <p className="max-w-md text-[15px] leading-relaxed text-white/90 sm:text-base">
              {languageCode === "en" ? settings?.footerText ?? settings?.siteDescription : t("footerDescription")}
            </p>
          </div>
          <div>
            <h3 className="mb-4 text-lg font-extrabold">{t("resources")}</h3>
            <div className="grid gap-2 text-[15px] leading-relaxed text-white/90 sm:text-base">
              <Link
                href={
                  settings?.websiteUrl ?? "https://www.marketplaceliteracy.org"
                }
              >
                {t("about")}
              </Link>
              <a href="https://subsistence-marketplaces-initiative.netlify.app/">
                {t("subsistence")}
              </a>
              <Link
                href={`mailto:${settings?.contactEmail ?? "admin@marketplaceliteracy.org"}`}
              >
                {t("contact")}
              </Link>
              <Link href="/privacy">{t("privacy")}</Link>
              <Link href="/terms">{t("terms")}</Link>
            </div>
          </div>
          <div>
            <h3 className="mb-4 text-lg font-extrabold">{t("connect")}</h3>
            <div className="flex gap-4">
              <Link href="/" aria-label="Facebook">
                <Circle className="size-5 fill-white" />
              </Link>
              <Link
                href={settings?.youtubeChannelUrl ?? "https://www.youtube.com"}
                aria-label="YouTube"
              >
                <Play className="size-5 fill-white" />
              </Link>
              <Link
                href={
                  settings?.websiteUrl ?? "https://www.marketplaceliteracy.org"
                }
                aria-label={t("website")}
              >
                <Globe className="size-5" />
              </Link>
            </div>
          </div>
        </div>
      </footer>
    </>
  );
}
