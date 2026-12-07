import { normalizeResourceFormat, normalizeResourceSubmenu } from "./resource-taxonomy";

export const imageDiaryGroups = [
  { id: "general", name: "General Marketplace Literacy", description: "General Marketplace Literacy image diary clips." },
  { id: "vocations", name: "Vocations", description: "Vocation-focused image diary clips." }
] as const;
export type ImageDiaryGroup = typeof imageDiaryGroups[number]["id"];
type Resource = { resourceFormat: string; resourceSubmenu?: string | null };

/** Project both legacy format assignments and new submenu assignments without rewriting videos. */
export function libraryPlacement(resource: Resource): { format: string; group: ImageDiaryGroup | null } {
  const format = normalizeResourceFormat(resource.resourceFormat);
  if (format === "Vocations") return { format: "Image Diaries", group: "vocations" };
  if (format === "Online" || format === "Global") return { format: "Image Diaries", group: "general" };
  if (format !== "Image Diaries") return { format, group: null };
  const submenu = normalizeResourceSubmenu(resource.resourceSubmenu)?.toLowerCase();
  return { format, group: submenu === "vocations" ? "vocations" : "general" };
}

export function librarySourceSubmenu(resource: Resource) {
  const submenu = normalizeResourceSubmenu(resource.resourceSubmenu);
  // The canonical child name represents this navigation level, not a further submenu.
  if (normalizeResourceFormat(resource.resourceFormat) === "Image Diaries" &&
      ["vocations", "online", "general marketplace literacy"].includes(submenu?.toLowerCase() ?? "")) return null;
  return submenu;
}

export function libraryFormatOptions<T extends { name: string }>(options: T[]): T[] {
  const result = options.filter((option) => !["Vocations", "Online", "Global"].includes(normalizeResourceFormat(option.name)));
  if (!result.some((option) => normalizeResourceFormat(option.name) === "Image Diaries")) {
    const child = options.find((option) => ["Vocations", "Online", "Global"].includes(normalizeResourceFormat(option.name)));
    if (child) result.unshift({ ...child, name: "Image Diaries" });
  }
  return result;
}

export function libraryFormatAliases(format: string) {
  const normalized = normalizeResourceFormat(format);
  if (normalized === "Image Diaries") return ["Image Diaries", "Image Diary", "Vocations", "Vocation", "Vocational", "Online", "Global", "Facilitator Video", "Facilitator Videos"];
  return null;
}
