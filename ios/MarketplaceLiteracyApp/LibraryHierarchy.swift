import Foundation

/// Shared browsing rules for both old cached catalogs and the current catalog API.
enum LibraryHierarchy {
    static let imageDiaries = "Image Diaries"
    static let general = "General Marketplace Literacy"
    static let groups = [general, "Vocations"]
    static let spanishVersions = ["Latin America", "Bolivia"]

    static func matchesRegion(_ lesson: Lesson, _ region: String?) -> Bool {
        guard lesson.language == "Spanish", let region else { return true }
        return (lesson.region == "Bolivia" ? "Bolivia" : "Latin America") == region
    }

    static func format(_ lesson: Lesson) -> String {
        switch lesson.format.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
        case "vocation", "vocations", "vocational", "online", "global", "facilitator video", "facilitator videos", "image diary", "image diaries": return imageDiaries
        default: return lesson.format
        }
    }

    static func group(_ lesson: Lesson) -> String? {
        guard format(lesson) == imageDiaries else { return nil }
        let source = lesson.format.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if ["vocation", "vocations", "vocational"].contains(source) { return "Vocations" }
        let submenu = (lesson.submenu ?? "").trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if submenu == "vocations" { return "Vocations" }
        return general
    }

    static func contains(_ lesson: Lesson, format: String, group: String? = nil) -> Bool {
        self.format(lesson) == format && (group == nil || self.group(lesson) == group)
    }
}
