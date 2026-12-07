import { libraryCopy } from "@/lib/library-copy";
import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { ArrowLeft, ArrowRight, ListVideo, Search } from "lucide-react";
import { PublicFooter } from "@/components/public-footer";
import { PublicHeader } from "@/components/public-header";
import { ResourceFormatPlayer } from "@/components/resource-format-player";
import { prisma } from "@/lib/prisma";
import { getResourceFormatOptions } from "@/lib/resource-format-options";
import {
  normalizeResourceFormat,
  resourceFormatFromSlug,
  resourceImage,
  resourceSubmenuFromSlug,
  slugify
} from "@/lib/resource-taxonomy";
import { imageDiaryGroups, libraryPlacement, librarySourceSubmenu } from "@/lib/library-hierarchy";
import { spanishVersion } from "@/lib/library-versions";

export const dynamic = "force-dynamic";

export async function generateMetadata({ params }: { params: Promise<{ language: string }> }) {
  const { language } = await params;
  return { title: { absolute: libraryCopy(language).text("siteTitle") } };
}

export default async function ResourceFormatPage({
  params,
  searchParams
}: {
  params: Promise<{ language: string; format: string }>;
  searchParams: Promise<{ q?: string; resource?: string; submenu?: string; group?: string; version?: string }>;
}) {
  const [{ language: languageSlug, format: formatSlug }, query] = await Promise.all([params, searchParams]);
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
  const version = language?.code === "es" ? spanishVersion(query.version) : undefined;
  if (query.version && !version) notFound();
  const formatOption = formatOptions.find((item) => slugify(item.name) === formatSlug);
  const sourceFormat = formatOption?.name ?? resourceFormatFromSlug(formatSlug);
  if (!language || !sourceFormat) notFound();
  const { text: t, label } = libraryCopy(language.code);
  const placement = libraryPlacement({ resourceFormat: sourceFormat });
  const format = placement.format;
  const formatHref = `/resources/${language.code}/${slugify(format)}`;
  const versionQuery = version ? `version=${version.id}&` : "";
  const formatsHref = `/resources/${language.code}${version ? `?version=${version.id}` : ""}`;
  const rootFormatHref = version ? `${formatHref}?version=${version.id}` : formatHref;
  if (["Vocations", "Online", "Global"].includes(normalizeResourceFormat(sourceFormat)) || query.group === "online") {
    const target = new URLSearchParams();
    if (version) target.set("version", version.id);
    target.set("group", query.group === "online" ? "general" : placement.group!);
    if (query.q) target.set("q", query.q);
    if (query.resource) target.set("resource", query.resource);
    if (query.submenu) target.set("submenu", query.submenu);
    redirect(`${formatHref}?${target}`);
  }

  const allResources = await prisma.video.findMany({
    where: { languageId: language.id, visibility: "Published", isPublished: true, ...(version ? { region: { in: [...version.regions] } } : {}) },
    include: { language: true },
    orderBy: [{ orderIndex: "asc" }, { createdAt: "asc" }]
  });

  const familyResources = allResources.filter((resource) => libraryPlacement(resource).format === format);
  const selectedGroup = format === "Image Diaries"
    ? imageDiaryGroups.find((group) => group.id === query.group)
    : undefined;
  if (query.group && !selectedGroup) notFound();
  // Existing bookmarks/resource links continue to land directly on the right clip group.
  if (format === "Image Diaries" && !selectedGroup && (query.resource || query.submenu)) {
    const resource = familyResources.find((item) => item.id === query.resource);
    const legacySubmenu = query.submenu?.toLowerCase();
    const group = resource ? libraryPlacement(resource).group! :
      legacySubmenu === "vocations" ? "vocations" : "general";
    const target = new URLSearchParams({ group });
    if (version) target.set("version", version.id);
    if (query.q) target.set("q", query.q);
    if (query.resource) target.set("resource", query.resource);
    if (query.submenu && !["vocations", "online"].includes(legacySubmenu ?? "")) target.set("submenu", query.submenu);
    redirect(`${formatHref}?${target}`);
  }
  if (format === "Image Diaries" && !selectedGroup) {
    return (
      <main className="mlp-page" lang={language.code}>
        <PublicHeader languageCode={language.code} />
        <section className="border-b border-[#e5e7eb] bg-white">
          <div className="mlp-container py-6 sm:py-8">
            <Link href={formatsHref} className="mlp-btn-outline"><ArrowLeft className="size-4" /> {selectedGroup ? t("back", label("Image Diaries")) : t("backStyles")}</Link>
            <p className="mt-5 text-sm font-extrabold uppercase tracking-wide text-[#a64026]">{label(language.name)}{version ? ` / ${label(version.name)}` : ""} / {label("Image Diaries")}</p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">{label("Image Diaries")}</h1>
            <p className="mt-2 text-[#6b7c8f]">{t("groupHelp")}</p>
          </div>
        </section>
        <section className="mlp-container py-8 sm:py-10">
          <div className="mlp-card-grid">
            {imageDiaryGroups.filter((group) => familyResources.some((resource) => libraryPlacement(resource).group === group.id)).map((group) => {
              const count = familyResources.filter((resource) => libraryPlacement(resource).group === group.id).length;
              return (
                <Link key={group.id} href={`${formatHref}?${versionQuery}group=${group.id}`} className="rounded-2xl bg-white p-5 shadow-sm ring-1 ring-[#edf0f3] transition hover:-translate-y-0.5 hover:shadow-md sm:p-6">
                  <span className={count ? "mlp-badge" : "mlp-soft-badge"}>{count ? t("availableClips", count) : t("comingSoon")}</span>
                  <div className="mt-5 flex items-center justify-between gap-4">
                    <h2 className="text-xl font-extrabold sm:text-2xl">{label(group.name)}</h2><ArrowRight className="size-5 shrink-0 text-[#a64026]" />
                  </div>
                  <p className="mt-3 text-sm leading-relaxed text-[#6b7c8f]">{t(group.id === "vocations" ? "vocationsHelp" : "generalHelp")}</p>
                </Link>
              );
            })}
          </div>
        </section>
        <PublicFooter languageCode={language.code} />
      </main>
    );
  }
  const baseResources = selectedGroup
    ? familyResources.filter((resource) => libraryPlacement(resource).group === selectedGroup.id)
    : familyResources;
  const sourceOptionName = selectedGroup?.id === "vocations" ? "Vocations" : format;
  const configuredSubmenus = (formatOptions.find((option) => option.name === sourceOptionName)?.submenus ?? [])
    .filter((submenu) => format !== "Image Diaries" || !["vocations", "online", "general marketplace literacy"].includes(submenu.name.toLowerCase()));
  const formatSubmenus = [...configuredSubmenus];
  // Keep any existing published playlist groups reachable even if their configuration changed.
  for (const resource of baseResources) {
    const name = librarySourceSubmenu(resource);
    if (name && !formatSubmenus.some((submenu) => submenu.name === name))
      formatSubmenus.push({ name, sortOrder: formatSubmenus.length, isActive: true });
  }
  const groupQuery = versionQuery + (selectedGroup ? `group=${selectedGroup.id}&` : "");
  const groupHref = selectedGroup ? `${formatHref}?${groupQuery.slice(0, -1)}` : rootFormatHref;
  const groupLabel = selectedGroup?.name ?? format;
  const submenuSlug = query.submenu?.trim();
  const isGeneralSubmenu = submenuSlug === "general";
  const selectedSubmenu = isGeneralSubmenu ? null : submenuSlug
    ? resourceSubmenuFromSlug(submenuSlug, formatSubmenus.map((submenu) => submenu.name)) : null;
  if (submenuSlug && !isGeneralSubmenu && !selectedSubmenu) notFound();
  const hasSubmenuChooser = formatSubmenus.length > 0 && !submenuSlug && !selectedGroup;
  const resourcesForCurrentSelection = submenuSlug
    ? baseResources.filter((resource) => {
        const submenu = librarySourceSubmenu(resource);
        return isGeneralSubmenu ? !submenu : submenu === selectedSubmenu;
      })
    : baseResources;

  if (hasSubmenuChooser) {
    const countMap = new Map<string, number>();
    let generalCount = 0;
    for (const resource of baseResources) {
      const submenu = librarySourceSubmenu(resource);
      if (submenu) countMap.set(submenu, (countMap.get(submenu) ?? 0) + 1);
      else generalCount++;
    }

    return (
      <main className="mlp-page" lang={language.code}>
        <PublicHeader languageCode={language.code} />
        <section className="border-b border-[#e5e7eb] bg-white">
          <div className="mlp-container py-6 sm:py-8">
            <Link href={selectedGroup ? rootFormatHref : formatsHref} className="mlp-btn-outline w-full sm:w-auto">
              <ArrowLeft className="size-4" /> {selectedGroup ? t("back", label("Image Diaries")) : t("backStyles")}
            </Link>
            <p className="mt-5 text-sm font-extrabold uppercase tracking-wide text-[#a64026]">{label(language.name)}{version ? ` / ${label(version.name)}` : ""} / {label(format)}</p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">{t("chooseGroup")}</h1>
            <p className="mt-2 max-w-3xl text-[#6b7c8f]">
              {t("groupHelp")}
            </p>
          </div>
        </section>

        <section className="mlp-container py-8 sm:py-10">
          <div className="mlp-card-grid">
            {formatSubmenus.map((submenu) => {
              const count = countMap.get(submenu.name) ?? 0;
              return (
                <Link
                  key={submenu.name}
                  href={`${formatHref}?${groupQuery}submenu=${slugify(submenu.name)}`}
                  className="rounded-2xl bg-white p-5 shadow-sm ring-1 ring-[#edf0f3] transition hover:-translate-y-0.5 hover:shadow-md sm:p-6"
                >
                  <span className={count > 0 ? "mlp-badge" : "mlp-soft-badge"}>{count > 0 ? t("availableClips", count) : t("comingSoon")}</span>
                  <div className="mt-5 flex items-center justify-between gap-4">
                    <div>
                      <h2 className="text-xl font-extrabold sm:text-2xl">{label(submenu.name)}</h2>
                      <p className="mt-3 text-sm leading-relaxed text-[#6b7c8f]">{t("browseStyle", label(submenu.name))}</p>
                    </div>
                    <ArrowRight className="size-5 shrink-0 text-[#a64026]" />
                  </div>
                </Link>
              );
            })}
            {generalCount > 0 && (
              <Link
                href={`${formatHref}?${groupQuery}submenu=general`}
                className="rounded-2xl bg-white p-5 shadow-sm ring-1 ring-[#edf0f3] transition hover:-translate-y-0.5 hover:shadow-md sm:p-6"
              >
                <span className="mlp-badge">{t("availableClips", generalCount)}</span>
                <div className="mt-5 flex items-center justify-between gap-4">
                  <div>
                    <h2 className="text-xl font-extrabold sm:text-2xl">{label(groupLabel)}</h2>
                    <p className="mt-3 text-sm leading-relaxed text-[#6b7c8f]">
                      {t("groupHelp")}
                    </p>
                  </div>
                  <ArrowRight className="size-5 shrink-0 text-[#a64026]" />
                </div>
              </Link>
            )}
          </div>
        </section>
        <PublicFooter languageCode={language.code} />
      </main>
    );
  }

  const searchTerm = query.q?.trim().toLowerCase() ?? "";
  const resources = resourcesForCurrentSelection.filter((resource) => {
    const haystack = [
      resource.resourceTitle,
      resource.title,
      resource.description,
      resource.tags,
      resource.resourceType,
      resource.resourceFormat,
      resource.resourceSubmenu
    ]
      .filter(Boolean)
      .join(" ")
      .toLowerCase();
    return !searchTerm || haystack.includes(searchTerm);
  });

  const selectedHref = submenuSlug ? `${formatHref}?${groupQuery}submenu=${encodeURIComponent(submenuSlug)}` : groupHref;
  const currentLabel = selectedSubmenu ?? (isGeneralSubmenu ? `General ${groupLabel}` : groupLabel);
  const clipResources = resources.map((resource) => ({
    id: resource.id,
    title: resource.title,
    resourceTitle: resource.resourceTitle,
    resourceType: resource.resourceType,
    resourceFormat: resource.resourceFormat,
    description: resource.description,
    duration: resource.duration,
    category: resource.category,
    resourceSubmenu: resource.resourceSubmenu,
    thumbnailSrc: resourceImage(resource),
    youtubeVideoId: resource.youtubeVideoId,
    videoUrl: !resource.youtubeVideoId && /^https?:\/\//.test(resource.embedUrl) && !resource.embedUrl.includes("youtube") ? resource.embedUrl : null
  }));

  return (
    <main className="mlp-page" lang={language.code}>
      <PublicHeader languageCode={language.code} />
      <section className="border-b border-[#e5e7eb] bg-white">
        <div className="mlp-container py-6 sm:py-8">
          <Link href={submenuSlug ? groupHref : selectedGroup ? rootFormatHref : formatsHref} className="mlp-btn-outline w-full sm:w-auto">
            <ArrowLeft className="size-4" /> {submenuSlug ? t("back", label(groupLabel)) : selectedGroup ? t("back", label("Image Diaries")) : t("backStyles")}
          </Link>
          <p className="mt-4 flex items-center gap-2 text-sm font-bold uppercase tracking-wide text-[#a64026]">
            <ListVideo className="size-4" /> {label(language.name)}{version ? ` / ${label(version.name)}` : ""} / {label(format)}
          </p>
          <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">{label(currentLabel)}</h1>
          <p className="mt-2 text-[#6b7c8f]">
            {t("availableClips", resourcesForCurrentSelection.length)}
          </p>
        </div>
      </section>

      <section className="mlp-container py-8 sm:py-10">
        <form className="mb-6 grid gap-3 rounded-2xl bg-white p-4 shadow-sm ring-1 ring-[#edf0f3] md:grid-cols-[1fr_auto_auto]">
          {version && <input type="hidden" name="version" value={version.id} />}
          {selectedGroup && <input type="hidden" name="group" value={selectedGroup.id} />}
          {submenuSlug && <input type="hidden" name="submenu" value={submenuSlug} />}
          <label className="flex h-12 items-center overflow-hidden rounded-lg border border-[#d8dde5] bg-white focus-within:border-[#a64026] focus-within:ring-4 focus-within:ring-[#a64026]/10">
            <span className="grid h-full w-12 shrink-0 place-items-center border-r border-[#edf0f3] text-[#8b9bad]"><Search className="size-4" /></span>
            <input name="q" defaultValue={query.q ?? ""} placeholder={t("searchTopics")} aria-label={t("search")} className="h-full min-w-0 flex-1 px-3 text-[#243447] outline-none" />
          </label>
          <button className="mlp-btn-primary h-12 w-full sm:w-auto">{t("search")}</button>
          {searchTerm && (
            <Link href={selectedHref} className="mlp-btn-outline h-12 w-full sm:w-auto">{t("reset")}</Link>
          )}
        </form>

        <ResourceFormatPlayer
          resources={clipResources}
          initialResourceId={query.resource}
          languageCode={language.code}
          languageName={label(language.name)}
          format={label(currentLabel)}
          searchTerm={searchTerm}
        />
      </section>
      <PublicFooter languageCode={language.code} />
    </main>
  );
}
