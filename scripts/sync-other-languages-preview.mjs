import { PrismaClient } from "@prisma/client";
import { readFile, copyFile, constants, writeFile } from "node:fs/promises";
import assert from "node:assert/strict";
import { buildLanguagePlan, catalogKey } from "./lib/language-catalog-plan.mjs";

assert.equal(process.env.DATABASE_URL, "file:./hierarchy-preview.db", "Only the disposable local preview DB is allowed");
const sources = JSON.parse(await readFile(new URL("./catalog/other-language-playlists.json", import.meta.url), "utf8"));
const plan = buildLanguagePlan(sources);
const codes = [...new Set(plan.videos.map((video) => video.languageCode))];
assert.deepEqual([...codes].sort(), ["es", "fr", "hi", "sw", "te"]);
assert.ok(plan.videos.length > 400);
assert.equal(new Set(plan.videos.map(catalogKey)).size, plan.videos.length);
try { await copyFile(new URL("../prisma/hierarchy-preview.db", import.meta.url), new URL("../../../work/hierarchy-preview-before-languages-20261207.db", import.meta.url), constants.COPYFILE_EXCL); }
catch (error) { if (error.code !== "EEXIST") throw error; }

const db = new PrismaClient();
try {
  const result = await db.$transaction(async (tx) => {
    const languages = await tx.language.findMany({ where: { code: { in: codes } } });
    assert.equal(languages.length, codes.length);
    const existing = await tx.video.findMany({ where: { languageId: { in: languages.map((language) => language.id) } }, include: { language: true } });
    const current = new Map();
    for (const video of existing) {
      const key = catalogKey({ ...video, languageCode: video.language.code });
      if (!current.has(key)) current.set(key, []);
      current.get(key).push(video);
    }
    let added = 0, updated = 0;
    const retained = new Set();
    for (const video of plan.videos) {
      const language = languages.find((item) => item.code === video.languageCode);
      const matches = current.get(catalogKey(video)) ?? [];
      // Prefer the stable, already published resource ID when duplicate old imports exist.
      const match = matches.find((item) => item.isPublished) ?? matches[0];
      const { languageCode: _code, language: _name, ...data } = video;
      Object.assign(data, { visibility: "Published", isPublished: true,
        youtubeUrl: `https://www.youtube.com/watch?v=${video.youtubeVideoId}`,
        embedUrl: `https://www.youtube.com/embed/${video.youtubeVideoId}` });
      if (match) { updated++; retained.add(match.id); await tx.video.update({ where: { id: match.id }, data }); }
      else {
        added++;
        const created = await tx.video.create({ data: { ...data, languageId: language.id,
          resourceType: "Video", category: "General Marketplace Literacy",
          thumbnailUrl: `https://img.youtube.com/vi/${video.youtubeVideoId}/hqdefault.jpg`,
          tags: `${video.language}, ${video.resourceFormat}, verified YouTube playlist`
        } });
        retained.add(created.id);
      }
    }
    const retired = existing.filter((video) => video.isPublished && !retained.has(video.id));
    if (retired.length) await tx.video.updateMany({ where: { id: { in: retired.map((video) => video.id) } }, data: { isPublished: false, visibility: "Draft" } });
    const counts = await tx.video.groupBy({ by: ["languageId", "region", "resourceFormat"], where: { languageId: { in: languages.map((language) => language.id) }, isPublished: true, visibility: "Published" }, _count: true });
    return { added, updated, hidden: retired.length,
      retired: retired.map((video) => ({ id: video.id, language: video.language.name, title: video.title, youtubeVideoId: video.youtubeVideoId })),
      unavailable: plan.unavailable, duplicateReferences: plan.duplicateReferences, counts };
  }, { timeout: 60000 });
  await writeFile(new URL("../../../outputs/MLP-other-languages-sync-results.json", import.meta.url), JSON.stringify(result, null, 2) + "\n");
  console.log(JSON.stringify(result, null, 2));
} finally { await db.$disconnect(); }
