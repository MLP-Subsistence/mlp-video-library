import { PrismaClient } from "@prisma/client";
import { readFile, copyFile, constants } from "node:fs/promises";
import assert from "node:assert/strict";

// Deliberately constrained to the local preview DB. This is not a production migration.
assert.equal(process.env.DATABASE_URL, "file:./hierarchy-preview.db", "Only the local preview database is permitted");
const source = JSON.parse(await readFile(new URL("./catalog/english-general-playlist.json", import.meta.url), "utf8"));
assert.equal(source.videos.length, 54);
assert.equal(new Set(source.videos.map((video) => video.id)).size, 54);
for (const video of source.videos) assert.match(video.id, /^[A-Za-z0-9_-]{11}$/);
for (let i = 0; i < 13; i++) assert.ok(source.videos[41 + i].title.startsWith(`21-${i + 1}-`));
const backup = new URL("../../../work/hierarchy-preview-before-english-20261207.db", import.meta.url);
try { await copyFile(new URL("../prisma/hierarchy-preview.db", import.meta.url), backup, constants.COPYFILE_EXCL); }
catch (error) { if (error.code !== "EEXIST") throw error; }

const db = new PrismaClient();
try {
  const summary = await db.$transaction(async (tx) => {
    const language = await tx.language.findUniqueOrThrow({ where: { code: "en" } });
    const existing = await tx.video.findMany({ where: { languageId: language.id } });
    const currentGeneral = existing.filter((video) => ["Image Diaries", "Image Diary", "Global", "Online"].includes(video.resourceFormat));
    const ids = new Set(source.videos.map((video) => video.id));
    assert.ok(currentGeneral.every((video) => ids.has(video.youtubeVideoId)), "Existing general clips absent from the playlist require review; nothing was changed");
    let added = 0;
    for (const [index, video] of source.videos.entries()) {
      const matches = currentGeneral.filter((item) => item.youtubeVideoId === video.id);
      assert.ok(matches.length <= 1, `Duplicate local entries for ${video.id}; nothing was changed`);
      const data = {
        title: video.title, resourceTitle: video.title, duration: video.duration,
        resourceFormat: "Image Diaries", resourceSubmenu: null,
        youtubeVideoId: video.id, youtubeUrl: `https://www.youtube.com/watch?v=${video.id}`,
        embedUrl: `https://www.youtube.com/embed/${video.id}`,
        sourcePlaylistId: source.playlistId,
        sourcePlaylistUrl: `https://www.youtube.com/playlist?list=${source.playlistId}`,
        orderIndex: index + 1, visibility: "Published", isPublished: true
      };
      if (matches.length) await tx.video.update({ where: { id: matches[0].id }, data });
      else {
        added++;
        await tx.video.create({ data: { ...data, languageId: language.id,
          category: "General Marketplace Literacy", resourceType: "Video",
          thumbnailUrl: `https://img.youtube.com/vi/${video.id}/hqdefault.jpg`,
          tags: `${source.playlistTitle}, English, Image Diaries, YouTube import`
        } });
      }
    }
    const result = await tx.video.findMany({ where: { languageId: language.id, resourceFormat: "Image Diaries" }, orderBy: { orderIndex: "asc" } });
    assert.deepEqual(result.map((video) => video.youtubeVideoId), source.videos.map((video) => video.id));
    assert.deepEqual(result.map((video) => video.resourceTitle), source.videos.map((video) => video.title));
    return { language: "English", playlist: source.playlistId, clips: result.length, added, updated: result.length - added };
  }, { timeout: 30000 });
  console.log(JSON.stringify(summary, null, 2));
} finally { await db.$disconnect(); }
