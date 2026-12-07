import { libraryCopy } from "@/lib/library-copy";
import Link from "next/link";
import { redirect } from "next/navigation";
import { Prisma } from "@prisma/client";
import { ChevronRight, Search, X } from "lucide-react";
import { PublicHeader } from "@/components/public-header";
import { PublicFooter } from "@/components/public-footer";
import { ResourceCard } from "@/components/resource-card";
import { prisma } from "@/lib/prisma";
import { getResourceFormatOptions } from "@/lib/resource-format-options";
import { resourceFormatAliases, normalizeResourceFormat } from "@/lib/resource-taxonomy";
import { imageDiaryGroups, libraryFormatAliases, libraryFormatOptions, libraryPlacement } from "@/lib/library-hierarchy";
import { spanishVersion, spanishVersions } from "@/lib/library-versions";

export default async function SearchPage({
  searchParams
}: {
  searchParams: Promise<{ q?: string; language?: string; format?: string; group?: string; version?: string }>;
}) {
  const params = await searchParams;
  const q = params.q?.trim() || "";
  const oldFormat = normalizeResourceFormat(params.format);
  if (["Vocations", "Online", "Global"].includes(oldFormat) || params.group === "online") {
    const target = new URLSearchParams({ format: "Image Diaries", group: oldFormat === "Vocations" ? "vocations" : "general" });
    if (q) target.set("q", q);
    if (params.language) target.set("language", params.language);
    if (params.version) target.set("version", params.version);
    redirect(`/search?${target}`);
  }
  const selectedGroup = params.format === "Image Diaries" ? imageDiaryGroups.find((group) => group.id === params.group) : undefined;
  const languages = await prisma.language.findMany({ where: { isActive: true }, orderBy: { sortOrder: "asc" } });
  const selectedLanguage = languages.find((item) => item.id === params.language || item.code === params.language);
  const languageCode = selectedLanguage?.code ?? "en";
  if (selectedLanguage) params.language = selectedLanguage.id;
  const { text: t, label } = libraryCopy(languageCode);
  const version = params.version && languages.find((item) => item.id === params.language)?.code === "es" ? spanishVersion(params.version) : undefined;
  const formatAliases = params.format ? libraryFormatAliases(params.format) ?? resourceFormatAliases(params.format) : [];
  const where: Prisma.VideoWhereInput = {
    visibility: "Published",
    isPublished: true,
    ...(params.language ? { languageId: params.language } : {}),
    ...(version ? { region: { in: [...version.regions] } } : {}),
    ...(params.format ? { resourceFormat: { in: formatAliases } } : {}),
    ...(q
      ? {
          OR: [
            { title: { contains: q } },
            { resourceTitle: { contains: q } },
            { description: { contains: q } },
            { resourceFormat: { contains: q } },
            { resourceSubmenu: { contains: q } },
            { resourceType: { contains: q } },
            { tags: { contains: q } },
            { language: { name: { contains: q } } }
          ]
        }
      : {})
  };
  const [matchingResources, allFormatOptions, availableResources] = await Promise.all([
    prisma.video.findMany({ where, include: { language: true }, orderBy: [{ language: { sortOrder: "asc" } }, { resourceFormat: "asc" }, { orderIndex: "asc" }], take: selectedGroup ? undefined : 48 }),
    getResourceFormatOptions(),
    prisma.video.findMany({ where: { visibility: "Published", isPublished: true, ...(params.language ? { languageId: params.language } : {}), ...(version ? { region: { in: [...version.regions] } } : {}) }, select: { resourceFormat: true } })
  ]);
  const availableFormats = new Set(availableResources.map((resource) => libraryPlacement(resource).format));
  const formatOptions = libraryFormatOptions(allFormatOptions).filter((format) => availableFormats.has(format.name));
  const resources = selectedGroup ? matchingResources.filter((resource) => libraryPlacement(resource).group === selectedGroup.id).slice(0, 48) : matchingResources;

  return (
    <main className="mlp-page" lang={languageCode}>
      <PublicHeader languageCode={languageCode} />
      <section className="border-b border-[#e5e7eb] bg-[#f2f4f7] py-7">
        <div className="mlp-container">
          <form className={`grid gap-3 md:grid-cols-2 md:gap-4 ${params.format === "Image Diaries" ? "lg:grid-cols-[1fr_140px_150px_220px_100px]" : "lg:grid-cols-[1fr_180px_190px_140px]"}`}>
            <label className="flex h-[42px] items-center overflow-hidden rounded-md border border-[#d8dde5] bg-white focus-within:border-[#a64026] focus-within:ring-4 focus-within:ring-[#a64026]/10">
              <span className="grid h-full w-11 shrink-0 place-items-center border-r border-[#edf0f3] text-[#8b9bad]"><Search className="size-4" /></span>
              <input name="q" defaultValue={q} placeholder={t("searchResources")} aria-label={t("search")} className="h-full min-w-0 flex-1 px-3 text-[#243447] outline-none" />
            </label>
            <select aria-label={t("language")} name="language" defaultValue={params.language ?? ""} className="mlp-input bg-white"><option value="">{t("allLanguages")}</option>{languages.map((item) => <option key={item.id} value={item.id}>{label(item.name)}</option>)}</select>
            {languages.find((item) => item.id === params.language)?.code === "es" && (
              <select aria-label={t("chooseVersion")} name="version" defaultValue={params.version ?? ""} className="mlp-input bg-white">
                <option value="">{t("allVersions")}</option>
                {spanishVersions.map((item) => <option key={item.id} value={item.id}>{label(item.name)}</option>)}
              </select>
            )}
            <select aria-label={t("selectFormat")} name="format" defaultValue={params.format ?? ""} className="mlp-input bg-white"><option value="">{t("allFormats")}</option>{formatOptions.map((item) => <option key={item.name} value={item.name}>{label(item.name)}</option>)}</select>
            {params.format === "Image Diaries" && (
              <select name="group" aria-label={t("chooseGroup")} defaultValue={params.group ?? ""} className="mlp-input bg-white">
                <option value="">{t("allGroups")}</option>
                {imageDiaryGroups.map((group) => <option key={group.id} value={group.id}>{label(group.name)}</option>)}
              </select>
            )}
            <button className="mlp-btn-primary">{t("search")}</button>
          </form>
          <div className="mt-6 flex flex-wrap items-center gap-4 text-sm">
            <strong>{t("availableClips", resources.length)}{q ? ` · “${q}”` : ""}</strong>
            {(params.language || params.format || q) && <Link href={`/search?language=${languageCode}`} className="flex items-center gap-1 text-[#a64026]"><X className="size-3" /> {t("clearAll")}</Link>}
          </div>
        </div>
      </section>
      <section className="mlp-container py-10">
        {resources.length > 0 ? (
          <div className="mlp-card-grid [--card-min:270px]">
            {resources.map((resource) => <ResourceCard key={resource.id} resource={resource} languageCode={languageCode} />)}
          </div>
        ) : (
          <div className="rounded-2xl bg-white p-10 text-center shadow-sm ring-1 ring-[#edf0f3]">
            <h1 className="text-2xl font-extrabold">{t("noMatches")}</h1>
            <p className="mt-3 text-[#6b7c8f]">{t("trySearch")}</p>
            <Link href="/resources" className="mlp-btn-primary mt-5">{t("browseResources")} <ChevronRight className="size-4" /></Link>
          </div>
        )}
      </section>
      <PublicFooter languageCode={languageCode} />
    </main>
  );
}
