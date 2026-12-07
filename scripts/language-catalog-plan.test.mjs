import { test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { buildLanguagePlan, catalogKey } from "./lib/language-catalog-plan.mjs";
const sources = JSON.parse(await readFile(new URL("./catalog/other-language-playlists.json", import.meta.url), "utf8"));

test("all five languages are deduplicated and unavailable public entries are excluded", () => {
  const plan = buildLanguagePlan(sources);
  assert.equal(plan.videos.length, 524);
  assert.equal(new Set(plan.videos.map(catalogKey)).size, 524);
  assert.equal(plan.duplicateReferences, 1);
  assert.equal(plan.unavailable.length, 1);
  assert.equal(plan.unavailable[0].id, "vljFeM2oAS8");
  assert.deepEqual(Object.fromEntries(["fr", "hi", "es", "sw", "te"].map((code) => [code, plan.videos.filter((video) => video.languageCode === code).length])), { fr: 108, hi: 85, es: 156, sw: 135, te: 40 });
});

test("online titles follow the English numbering while original titles remain intact", () => {
  const plan = buildLanguagePlan(sources);
  const french = plan.videos.filter((video) => video.languageCode === "fr" && video.resourceFormat === "Image Diaries");
  assert.equal(french.length, 53);
  assert.ok(french[40].title.startsWith("1-"));
  assert.ok(french[40].resourceTitle.startsWith("21-1-"));
  assert.ok(french[52].resourceTitle.startsWith("21-13-"));
  assert.deepEqual(french.map((video) => video.orderIndex), Array.from({ length: 53 }, (_, i) => i + 1));
});

test("Spanish versions have independent sequences and available formats", () => {
  const plan = buildLanguagePlan(sources);
  const bolivia = plan.videos.filter((video) => video.languageCode === "es" && video.region === "Bolivia");
  const latin = plan.videos.filter((video) => video.languageCode === "es" && video.region === "Latin America");
  assert.equal(bolivia.length, 54);
  assert.ok(bolivia.every((video) => video.resourceFormat === "Image Diaries"));
  assert.equal(latin.filter((video) => video.resourceFormat === "Doodle").length, 20);
  assert.equal(latin.filter((video) => video.resourceFormat === "Vocations").length, 28);
  assert.ok(bolivia[53].resourceTitle.startsWith("21-13-"));
});
