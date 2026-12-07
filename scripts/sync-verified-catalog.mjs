import { PrismaClient } from "@prisma/client";
import { readFile, writeFile } from "node:fs/promises";
import assert from "node:assert/strict";
import { catalogKey } from "./lib/language-catalog-plan.mjs";

const release = JSON.parse(await readFile(new URL("./catalog/verified-library-release.json", import.meta.url), "utf8"));
assert.equal(release.revision, "2026-12-07");
assert.equal(release.videos.length, 721);
assert.equal(new Set(release.videos.map(catalogKey)).size, 721);
assert.equal(release.retired.length, 5);
assert.deepEqual([...new Set(release.videos.map(v => v.languageCode))].sort(), ["en", "es", "fr", "hi", "sw", "te"]);
const apply = process.argv.includes("--apply");
const db = new PrismaClient();
try {
  const result = await db.$transaction(async tx => {
    const languages = await tx.language.findMany();
    const existing = await tx.video.findMany({ include: { language: { select: { code: true } } } });
    const byKey = new Map();
    for (const item of existing) {
      if (!item.language) continue;
      const key = catalogKey({ ...item, languageCode: item.language.code });
      const previous = byKey.get(key);
      if (!previous || (!previous.isPublished && item.isPublished)) byKey.set(key, item);
    }
    // Metadata-only recovery snapshot; contains no accounts, credentials or private Studio data.
    if (apply) await writeFile(process.env.MLP_CATALOG_BACKUP_PATH || "catalog-before-2026-12-07.json", JSON.stringify(existing.filter(v => v.isPublished), null, 2));
    let added = 0, changed = 0, hidden = 0;
    const retainedIDs = new Set();
    for (const desired of release.videos) {
      const language = languages.find(l => l.code === desired.languageCode);
      assert.ok(language, `Missing language ${desired.languageCode}`);
      const stableMatch = existing.find(item => item.id === desired.id);
      if (stableMatch) assert.equal(catalogKey({ ...stableMatch, languageCode: stableMatch.language?.code }), catalogKey(desired));
      const match = stableMatch ?? byKey.get(catalogKey(desired));
      retainedIDs.add(match?.id ?? desired.id);
      const { id, languageCode: _code, ...data } = desired;
      // Preserve existing descriptions, transcripts, notes, thumbnails and tags.
      const { thumbnailUrl, tags, ...updates } = data;
      Object.assign(updates, { languageId: language.id, visibility: "Published", isPublished: true });
      if (match) {
        const differs = Object.entries(updates).some(([key, value]) => match[key] !== value);
        if (differs) { changed++; if (apply) await tx.video.update({ where: { id: match.id }, data: updates }); }
      } else {
        assert.ok(!existing.some(item => item.id === id), `ID collision ${id}`);
        added++;
        if (apply) await tx.video.create({ data: { id, ...updates, thumbnailUrl, tags } });
      }
    }
    for (const retired of release.retired) {
      const match = existing.find(item => item.id === retired.id);
      if (!match?.isPublished) continue;
      assert.equal(match.youtubeVideoId, retired.youtubeVideoId, `Retirement mismatch ${retired.id}`);
      if (retainedIDs.has(match.id)) continue;
      hidden++;
      if (apply) await tx.video.update({ where: { id: match.id }, data: { isPublished: false, visibility: "Draft" } });
    }
    return { revision: release.revision, apply, added, changed, hidden, expectedVerifiedVideos: 721 };
  }, { timeout: 120000 });
  console.log(JSON.stringify(result));
} finally { await db.$disconnect(); }
