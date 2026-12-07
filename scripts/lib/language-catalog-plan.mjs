export function canonicalFormat(format) {
  if (["Online", "Global", "Image Diary"].includes(format)) return "Image Diaries";
  if (["Vocation", "Vocational"].includes(format)) return "Vocations";
  return format;
}
export function spanishRegion(region) { return region === "Bolivia" ? "Bolivia" : "Latin America"; }
export function catalogKey(video) {
  const region = video.languageCode === "es" ? spanishRegion(video.region) : "Global";
  return [video.languageCode, region, canonicalFormat(video.resourceFormat), video.youtubeVideoId].join("|");
}
function durationLabel(seconds) {
  if (!Number.isFinite(seconds)) return null;
  return Math.floor(seconds / 60) + ":" + String(Math.round(seconds) % 60).padStart(2, "0");
}

/** Compile verified playlist snapshots into a deduplicated, ordered catalog. No I/O. */
export function buildLanguagePlan(playlists) {
  const groups = new Map(), unavailable = [];
  let duplicateReferences = 0;
  for (const source of playlists) {
    const region = source.code === "es" ? spanishRegion(source.region) : "Global";
    const format = canonicalFormat(source.format);
    const bucketKey = [source.code, region, format].join("|");
    if (!groups.has(bucketKey)) groups.set(bucketKey, { source, region, format, videos: [], ids: new Set(), onlineCount: 0 });
    const bucket = groups.get(bucketKey);
    for (const video of source.videos) {
      if (!video.title || ["[Private video]", "[Deleted video]"].includes(video.title)) {
        unavailable.push({ language: source.language, playlist: source.id, id: video.id, reason: "No publicly available title" });
        continue;
      }
      if (!/^[A-Za-z0-9_-]{11}$/.test(video.id)) throw new Error("Invalid video id: " + video.id);
      if (bucket.ids.has(video.id)) { duplicateReferences++; continue; }
      bucket.ids.add(video.id);
      let displayTitle = video.title;
      if (source.segment === "online" && /^\s*\d/.test(video.title)) {
        bucket.onlineCount++;
        const title = video.title.replace(/^\s*\d+(?:\s*[.\-–—]\s*\d+)*[.\-–—\s]*/u, "");
        displayTitle = `21-${bucket.onlineCount}-${title}`;
      }
      bucket.videos.push({
        language: source.language, languageCode: source.code, region,
        resourceFormat: format, resourceSubmenu: null,
        youtubeVideoId: video.id, title: video.title, resourceTitle: displayTitle,
        duration: durationLabel(video.duration), orderIndex: bucket.videos.length + 1,
        sourcePlaylistId: source.id, sourcePlaylistUrl: `https://www.youtube.com/playlist?list=${source.id}`
      });
    }
  }
  return { videos: [...groups.values()].flatMap((group) => group.videos), unavailable, duplicateReferences };
}
