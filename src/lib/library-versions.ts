export const spanishVersions = [
  { id: "latin-america", name: "Latin America", regions: ["Latin America", "Global"] },
  { id: "bolivia", name: "Bolivia", regions: ["Bolivia"] }
] as const;

export function spanishVersion(id?: string) {
  return spanishVersions.find((version) => version.id === (id ?? "latin-america"));
}

export function resourceVersion(code?: string, region?: string | null) {
  return code === "es" ? (region === "Bolivia" ? "bolivia" : "latin-america") : null;
}
