import { libraryCopy } from "@/lib/library-copy";
import libraryTranslations from "../../../../ios/MarketplaceLiteracyApp/LibraryTranslations.json";
import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft, ArrowRight, Layers3 } from "lucide-react";
import { PublicFooter } from "@/components/public-footer";
import { PublicHeader } from "@/components/public-header";
import { prisma } from "@/lib/prisma";
import { getResourceFormatOptions } from "@/lib/resource-format-options";
import { resourceFormatIcon, resourceImage, slugify } from "@/lib/resource-taxonomy";
import { libraryFormatOptions, libraryPlacement } from "@/lib/library-hierarchy";
import { spanishVersion, spanishVersions } from "@/lib/library-versions";

export const dynamic = "force-dynamic";

export async function generateMetadata({ params }: { params: Promise<{ language: string }> }) {
  const { language } = await params;
  return { title: { absolute: libraryCopy(language).text("siteTitle") } };
}

export default async function LanguageFormatsPage({ params, searchParams }: { params: Promise<{ language: string }>; searchParams: Promise<{ version?: string }> }) {
  const { language: languageSlug } = await params;
  const [languages, formatOptions] = await Promise.all([
    prisma.language.findMany({ where: { isActive: true }, orderBy: { sortOrder: "asc" } }),
    getResourceFormatOptions()
  ]);
  const requestedLanguage = languageSlug.toLowerCase();
  const language = languages.find(
    (item) =>
      item.code.toLowerCase() === requestedLanguage ||
      slugify(item.name) === requestedLanguage ||
      slugify(item.displayName) === requestedLanguage
  );
  if (!language) notFound();
  const { text: t, label, count: resourceCount } = libraryCopy(language.code);
  const copyIndex = Math.max(0, ["en", "fr", "hi", "es", "sw", "te"].indexOf(language.code));
  const query = await searchParams;
  const version = language.code === "es" ? spanishVersion(query.version) : undefined;
  if (query.version && !version) notFound();

  if (language.code === "es" && !query.version) {
    const counts = await prisma.video.groupBy({ by: ["region"], where: { languageId: language.id, visibility: "Published", isPublished: true }, _count: { _all: true } });
    return (
      <main className="mlp-page" lang={language.code}>
        <PublicHeader languageCode={language.code} />
        <section className="mlp-container py-8 sm:py-12">
          <Link href="/resources" className="mlp-btn-outline mb-5"><ArrowLeft className="size-4" /> {t("backLanguages")}</Link>
          <h1 className="text-3xl font-extrabold sm:text-4xl">{t("languageResources")}</h1>
          <p className="mt-3 text-[#6b7c8f]">{t("chooseVersion")}. {t("versionHelp")}</p>
          <div className="mlp-card-grid mt-8">
            {spanishVersions.map((item) => {
              const count = counts.filter((row) => item.regions.some((region) => region === row.region)).reduce((total, row) => total + row._count._all, 0);
              return <Link key={item.id} href={`/resources/es?version=${item.id}`} className="rounded-xl bg-white p-6 shadow-sm ring-1 ring-[#edf0f3] transition hover:shadow-md">
                <span className="mlp-badge">{resourceCount(count)}</span>
                <h2 className="mt-5 flex items-center justify-between gap-4 text-2xl font-extrabold">{label(item.name)}<ArrowRight className="size-5 text-[#a64026]" /></h2>
                <p className="mt-3 text-[#6b7c8f]">{t("browseVersion", label(item.name))}</p>
              </Link>;
            })}
          </div>
        </section>
        <PublicFooter languageCode={language.code} />
      </main>
    );
  }
  const versionQuery = version ? `?version=${version.id}` : "";

  const resources = await prisma.video.findMany({
    where: { languageId: language.id, visibility: "Published", isPublished: true, ...(version ? { region: { in: [...version.regions] } } : {}) },
    select: { resourceFormat: true }
  });
  const countMap = new Map<string, number>();
  for (const resource of resources) {
    const { format } = libraryPlacement(resource);
    countMap.set(format, (countMap.get(format) ?? 0) + 1);
  }

  return (
    <main className="mlp-page" lang={language.code}>
      <PublicHeader languageCode={language.code} />
      <section className="border-b border-[#e5e7eb] bg-white">
        <div className="mlp-container py-6 sm:py-8">
          <Link href={version ? "/resources/es" : "/resources"} className="mlp-btn-outline mb-5 w-full sm:mb-6 sm:w-auto">
            <ArrowLeft className="size-4" /> {t(version ? "backVersions" : "backLanguages")}
          </Link>
          <div className="grid gap-5 md:grid-cols-[260px_1fr] lg:grid-cols-[360px_1fr] lg:items-center">
            <div className="relative aspect-video overflow-hidden rounded-xl bg-[#f2f4f7] shadow-sm ring-1 ring-[#edf0f3]">
              <Image src={language.thumbnailPath || resourceImage({ language })} alt={label(language.name)} fill className="object-cover" />
            </div>
            <div>
              <p className="mb-3 flex items-center gap-2 text-lg font-bold text-[#a64026]">
                <Layers3 className="size-4" /> {libraryTranslations.selectFormat[copyIndex]}
              </p>
              <h1 className="text-3xl font-extrabold sm:text-4xl">{t("languageResources")}{version ? ` — ${label(version.name)}` : ""}</h1>
              <p className="mt-3 max-w-3xl text-sm font-normal leading-relaxed text-[#6b7c8f]">
                {libraryTranslations.videoStyleHelp[copyIndex]}
              </p>
            </div>
          </div>
        </div>
      </section>
      <section className="mlp-container py-10 sm:py-12">
        <div className="mlp-card-grid">
          {libraryFormatOptions(formatOptions).filter((format) => (countMap.get(format.name) ?? 0) > 0).map((format) => {
            const count = countMap.get(format.name) ?? 0;
            return (
              <Link
                key={format.name}
                href={`/resources/${language.code}/${slugify(format.name)}${versionQuery}`}
                className="rounded-xl bg-white p-5 shadow-sm ring-1 ring-[#edf0f3] transition hover:-translate-y-0.5 hover:shadow-md sm:p-6"
              >
                <span className={count > 0 ? "mlp-badge" : "mlp-soft-badge"}>{count > 0 ? `${resourceCount(count)}` : t("comingSoon")}</span>
                <Image src={format.iconPath || resourceFormatIcon(format.name)} alt="" width={84} height={84} className="mt-5 size-20 object-contain" />
                <div className="mt-5 flex items-center justify-between gap-4">
                  <h2 className="text-xl font-extrabold sm:text-2xl">{label(format.name)}</h2>
                  <ArrowRight className="size-5 text-[#a64026]" />
                </div>
                <p className="mt-3 text-sm leading-relaxed text-[#6b7c8f]">
                  {t("browseStyle", label(format.name))}
                </p>
              </Link>
            );
          })}
        </div>
      </section>
      <PublicFooter languageCode={language.code} />
    </main>
  );
}
