import XCTest

final class LibraryFlowTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-selectedLearningLanguageV1", "English", "-useBundledCatalogForUITests", "YES"]
        app.launch()
    }

    func testLibraryHeaderAndStudio() {
        XCTAssertTrue(app.staticTexts["library-caption"].waitForExistence(timeout: 15))
        XCTAssertEqual(app.descendants(matching: .any).matching(identifier: "library-brand").count, 1)
        XCTAssertTrue(app.staticTexts["MARKETPLACE LITERACY PROJECT"].exists)
        XCTAssertFalse(app.staticTexts["Continue your learning path"].exists)
        XCTAssertTrue(app.tabBars.buttons["Library"].exists)
        XCTAssertTrue(app.tabBars.buttons["Search"].exists)
        XCTAssertFalse(app.tabBars.buttons["Practice"].exists)
        XCTAssertFalse(app.tabBars.buttons["Saved"].exists)
        capture("library-light")
        app.buttons["educator-studio"].tap()
        let dismissStudio = app.buttons.matching(NSPredicate(format: "identifier IN %@", ["Close", "Done"])).firstMatch
        XCTAssertTrue(dismissStudio.waitForExistence(timeout: 15))
        capture("educator-studio")
        dismissStudio.tap()
        XCTAssertTrue(app.buttons["language-English"].exists)
    }

    func testAInlinePlaylistFlow() {
        let english = app.buttons["language-English"]
        XCTAssertTrue(english.waitForExistence(timeout: 30))
        english.tap()
        XCTAssertTrue(app.staticTexts["Videos in English"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.staticTexts["Choose a video style"].exists)
        XCTAssertFalse(app.images["LanguageEnglish"].exists)
        let format = app.buttons["format-Image Diaries"]
        XCTAssertTrue(format.waitForExistence(timeout: 30))
        capture("english-formats")
        format.tap()
        XCTAssertFalse(app.buttons["format-Vocations"].exists)
        XCTAssertFalse(app.buttons["format-Online"].exists)
        let general = app.buttons["image-diaries-group-General Marketplace Literacy"]
        XCTAssertTrue(general.waitForExistence(timeout: 10))
        XCTAssertTrue(app.buttons["image-diaries-group-Vocations"].exists)
        XCTAssertFalse(app.buttons["image-diaries-group-Online"].exists)
        capture("image-diaries-submenus")
        general.tap()
        let resource = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", "resource-")).firstMatch
        XCTAssertTrue(resource.waitForExistence(timeout: 15))
        let firstResourceID = resource.identifier
        XCTAssertFalse(app.staticTexts.containing(NSPredicate(format: "label CONTAINS[c] %@", "imported from YouTube")).firstMatch.exists)
        capture("image-diaries-titles")
        resource.tap()
        XCTAssertTrue(app.buttons["next-clip"].waitForExistence(timeout: 5), "The first title tap must expand its player inside the list.")
        XCTAssertFalse(app.navigationBars["Video"].exists)
        XCTAssertTrue(app.staticTexts["playlist-position"].label.hasPrefix("Video 1 of "))
        XCTAssertTrue(app.webViews.firstMatch.waitForExistence(timeout: 15))
        assertSinglePlaylistPlayer()
        XCTAssertTrue(resource.exists)
        XCTAssertFalse(app.buttons["Save lesson"].exists)
        XCTAssertFalse(app.staticTexts["Turn this lesson into action"].exists)
        XCTAssertFalse(app.staticTexts["Continue in Field Workbook"].exists)
        // Record the real network player outcome; TestFlight still needs device playback QA.
        let loading = app.staticTexts["playback-status"]
        let finishedLoading = NSPredicate { _, _ in
            !loading.exists || (loading.label != "Loading video…" && loading.label != "Starting video…")
        }
        let result = XCTWaiter.wait(for: [expectation(for: finishedLoading, evaluatedWith: nil)], timeout: 35)
        let outcome = loading.exists ? loading.label : "No playback warning; player reported playing/paused/ended"
        print("MLP_PLAYBACK_OBSERVATION: \(result.rawValue) / \(outcome)")
        capture("inline-first-clip")
        app.buttons["next-clip"].tap()
        XCTAssertTrue(app.staticTexts["playlist-position"].waitForExistence(timeout: 10))
        let secondPosition = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "label BEGINSWITH %@", "Video 2 of "),
            object: app.staticTexts["playlist-position"])
        XCTAssertEqual(XCTWaiter.wait(for: [secondPosition], timeout: 15), .completed)
        XCTAssertFalse(app.navigationBars["Video"].exists)
        assertSinglePlaylistPlayer()
        capture("inline-next-clip")
        let firstResource = app.buttons[firstResourceID]
        // XCTest can report a row beneath the translucent navigation bar as
        // hittable. Bring its entire title below that bar before tapping.
        for _ in 0..<4 {
            if firstResource.isHittable && firstResource.frame.minY > app.navigationBars.firstMatch.frame.maxY + 8 { break }
            app.collectionViews.firstMatch.swipeDown()
        }
        firstResource.tap()
        let firstPosition = NSPredicate(format: "label BEGINSWITH %@", "Video 1 of ")
        let returnedToFirst = XCTNSPredicateExpectation(predicate: firstPosition, object: app.staticTexts["playlist-position"])
        XCTAssertEqual(XCTWaiter.wait(for: [returnedToFirst], timeout: 10), .completed)
        assertSinglePlaylistPlayer()
        app.navigationBars.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(app.buttons["image-diaries-group-Vocations"].waitForExistence(timeout: 10))
        app.navigationBars.buttons.element(boundBy: 0).tap()
        XCTAssertTrue(app.staticTexts["Videos in English"].waitForExistence(timeout: 10))
    }

    func testSearchOpensVideo() {
        app.tabBars.buttons["Search"].tap()
        XCTAssertTrue(app.navigationBars["Search videos"].waitForExistence(timeout: 10))
        let resource = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", "resource-")).firstMatch
        XCTAssertTrue(resource.waitForExistence(timeout: 30))
        resource.tap()
        XCTAssertTrue(app.buttons["next-clip"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.navigationBars["Search videos"].exists)
        XCTAssertFalse(app.navigationBars["Video"].exists)
        XCTAssertTrue(app.webViews.firstMatch.waitForExistence(timeout: 15))
    }

    func testEveryEnglishFormatOpensAResource() {
        let english = app.buttons["language-English"]
        XCTAssertTrue(english.waitForExistence(timeout: 30))
        english.tap()
        for name in ["Image Diaries", "Doodle", "Animation", "VideoScribe"] {
            let format = app.buttons["format-\(name)"]
            XCTAssertTrue(format.waitForExistence(timeout: 30))
            if !format.isHittable { app.swipeUp() }
            format.tap()
            if name == "Image Diaries" {
                app.buttons["image-diaries-group-General Marketplace Literacy"].tap()
            }
            let resource = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", "resource-")).firstMatch
            XCTAssertTrue(resource.waitForExistence(timeout: 10))
            resource.tap()
            XCTAssertTrue(app.buttons["next-clip"].waitForExistence(timeout: 10))
            XCTAssertFalse(app.navigationBars["Video"].exists)
            XCTAssertTrue(app.webViews.firstMatch.waitForExistence(timeout: 15))
            app.navigationBars.buttons.element(boundBy: 0).tap()
            if name == "Image Diaries" { app.navigationBars.buttons.element(boundBy: 0).tap() }
            XCTAssertTrue(app.staticTexts["Videos in English"].waitForExistence(timeout: 10))
        }
    }

    func testSpanishBoliviaHasItsOwnTree() {
        app.buttons["language-Spanish"].tap()
        let bolivia = app.buttons["spanish-version-Bolivia"]
        XCTAssertTrue(bolivia.waitForExistence(timeout: 10))
        capture("spanish-versions")
        bolivia.tap()
        app.buttons["format-Image Diaries"].tap()
        XCTAssertFalse(app.buttons["image-diaries-group-Vocations"].exists)
        app.buttons["image-diaries-group-General Marketplace Literacy"].tap()
        let first = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", "resource-")).firstMatch
        XCTAssertTrue(first.waitForExistence(timeout: 10))
        XCTAssertTrue(first.label.contains("Bolivia"))
        capture("spanish-bolivia-clips")
    }

    func testFrenchUsesPlainLanguage() {
        app.buttons["language-French"].tap()
        XCTAssertTrue(app.staticTexts["Vidéos en français"].waitForExistence(timeout: 10))
        XCTAssertTrue(app.staticTexts["Quel type de vidéo souhaitez-vous regarder ?"].exists)
        XCTAssertTrue(app.buttons["format-Image Diaries"].label.contains("Vidéos à partir de photos"))
        XCTAssertFalse(app.buttons["format-Global"].exists)
        app.buttons["format-Image Diaries"].tap()
        XCTAssertTrue(app.buttons["image-diaries-group-Vocations"].exists)
        XCTAssertFalse(app.buttons["image-diaries-group-Online"].exists)
        capture("french-submenus")
    }

    private func assertSinglePlaylistPlayer() {
        // WebKit exposes its page and YouTube iframe as separate web views.
        // Count the native player controls rather than those nested documents.
        XCTAssertEqual(app.buttons.matching(identifier: "next-clip").count, 1)
        XCTAssertEqual(app.staticTexts.matching(identifier: "playlist-position").count, 1)
        XCTAssertTrue(app.webViews.firstMatch.exists)
    }

    private func capture(_ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
