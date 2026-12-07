import translations from "../../ios/MarketplaceLiteracyApp/LibraryTranslations.json";
export const languageCodes = ["en", "fr", "hi", "es", "sw", "te"];
const names = ["English", "French", "Hindi", "Spanish", "Swahili", "Telugu"];
const nativeNames = ["English", "Français", "हिन्दी", "Español", "Kiswahili", "తెలుగు"];
export function libraryCopy(code = "en") {
  const index = Math.max(0, languageCodes.indexOf(code));
  const text = (key: keyof typeof translations, ...args: (string | number)[]) => {
    let value = translations[key][index];
    for (const arg of args) value = value.replace(/%@|%ld/, String(arg));
    return value;
  };
  const label = (name: string) => {
    const keys: Record<string, keyof typeof translations> = {"Image Diaries":"imageDiaries", "General Marketplace Literacy":"generalMarketplaceLiteracy", Vocations:"vocations", Online:"online", Global:"global", Doodle:"doodle", Animation:"animation", VideoScribe:"videoScribe", "Latin America":"latinAmerica", Bolivia:"bolivia", Video:"video", Document:"document"};
    if (keys[name]) return text(keys[name]);
    const languageIndex = names.indexOf(name);
    return languageIndex >= 0 ? nativeNames[languageIndex] : name;
  };
  const description = (value?: string | null) => value?.startsWith("Imported from YouTube playlist") ? text("importedPlaylist") : value;
  return { text, label, description, count: (n: number) => text(n === 1 ? "resourceOne" : "resourcesMany", n) };
}
