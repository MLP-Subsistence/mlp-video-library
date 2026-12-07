import { test } from "node:test";
import assert from "node:assert/strict";
import { imageDiaryGroups, libraryPlacement, libraryFormatOptions, libraryFormatAliases, librarySourceSubmenu } from "../library-hierarchy";

test("every language keeps each legacy clip in exactly one Image Diaries submenu", () => {
  for (const language of ["English", "French", "Hindi", "Spanish", "Swahili", "Telugu"]) {
    const clips = [
      { language, resourceFormat: "Image Diary", resourceSubmenu: null, expected: "general" },
      { language, resourceFormat: "Vocations", resourceSubmenu: null, expected: "vocations" },
      { language, resourceFormat: "Vocational", resourceSubmenu: "Trade", expected: "vocations" },
      { language, resourceFormat: "Online", resourceSubmenu: "Online Image Diaries", expected: "general" },
      { language, resourceFormat: "Image Diaries", resourceSubmenu: "Vocations", expected: "vocations" },
      { language, resourceFormat: "Image Diaries", resourceSubmenu: " Online ", expected: "general" }
    ];
    for (const clip of clips) {
      const placement = libraryPlacement(clip);
      assert.equal(placement.format, "Image Diaries");
      assert.equal(placement.group, clip.expected);
      assert.equal(imageDiaryGroups.filter((group) => group.id === placement.group).length, 1);
    }
  }
});

test("other formats are unchanged, and child-only catalogs still expose the parent", () => {
  assert.deepEqual(libraryPlacement({ resourceFormat: "Doodle Video" }), { format: "Doodle", group: null });
  assert.deepEqual(libraryFormatOptions([{ name: "Image Diaries" }, { name: "Vocations" }, { name: "Online" }, { name: "Global" }, { name: "Doodle" }]).map((format) => format.name), ["Image Diaries", "Doodle"]);
  assert.deepEqual(libraryFormatOptions([{ name: "Vocations" }]).map((format) => format.name), ["Image Diaries"]);
  assert.ok(libraryFormatAliases("Image Diaries")?.includes("Online"));
  assert.deepEqual(libraryPlacement({ resourceFormat: "Global" }), { format: "Image Diaries", group: "general" });
  assert.deepEqual(imageDiaryGroups.map((group) => group.id), ["general", "vocations"]);
});

test("deeper legacy groups are preserved without repeating canonical child names", () => {
  assert.equal(librarySourceSubmenu({ resourceFormat: "Online", resourceSubmenu: "Online Image Diaries" }), "Online Image Diaries");
  assert.equal(librarySourceSubmenu({ resourceFormat: "Image Diaries", resourceSubmenu: "Online" }), null);
});
