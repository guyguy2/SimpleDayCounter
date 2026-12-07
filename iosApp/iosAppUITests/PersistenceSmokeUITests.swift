import XCTest

final class PersistenceSmokeUITests: XCTestCase {

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    @MainActor
    func testCreateEventAndDataStoreSettingPersistAcrossRelaunch() throws {
        let app = XCUIApplication()
        app.launch()

        // 1. Open Add Event form (from empty-state CTA or FAB).
        let emptyCta = app.buttons["Add Your First Event"]
        let addFab = app.buttons["Add event"]
        if emptyCta.waitForExistence(timeout: 10) {
            emptyCta.tap()
        } else {
            XCTAssertTrue(addFab.waitForExistence(timeout: 10), "Expected Add event button on main screen")
            addFab.tap()
        }

        // 2. Enter event title, pick "+1 week" date shortcut, and save to Room DB.
        let eventTitle = "iOS Pilot Launch"
        let titleField = app.textViews["Event Name"]
        XCTAssertTrue(titleField.waitForExistence(timeout: 10), "Expected Event Name text view")
        titleField.tap()
        titleField.typeText(eventTitle)

        // Tap a celebration emoji chip and "+1 week" quick-date chip so the persisted card is rich.
        let celebrationEmoji = app.buttons.matching(
            NSPredicate(format: "label BEGINSWITH %@", "Celebration emoji")
        ).firstMatch
        if celebrationEmoji.waitForExistence(timeout: 2) && celebrationEmoji.isHittable {
            celebrationEmoji.tap()
        }
        let oneWeekChip = app.buttons["+1 week"]
        if oneWeekChip.waitForExistence(timeout: 3) && oneWeekChip.isHittable {
            oneWeekChip.tap()
        }

        // Scroll the form sheet past the iOS software keyboard to reveal "Save Event".
        let sheet = app.otherElements["adaptive_event_form_sheet"]
        let saveButton = app.buttons["Save Event"]
        for _ in 0..<4 {
            if saveButton.exists && saveButton.isHittable {
                break
            }
            if sheet.exists {
                sheet.swipeUp()
            } else {
                app.swipeUp()
            }
        }
        XCTAssertTrue(saveButton.waitForExistence(timeout: 5), "Expected Save Event button")
        saveButton.tap()

        // 3. Verify event renders on the main screen before termination.
        let persistedPredicate = NSPredicate(format: "label CONTAINS[c] %@", eventTitle)
        let createdCard = app.descendants(matching: .any).matching(persistedPredicate).firstMatch
        XCTAssertTrue(createdCard.waitForExistence(timeout: 10), "Created event should appear on main screen")

        // 4. Open Settings and toggle Vibration (DataStore preference).
        let settingsButton = app.buttons["Settings"]
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 5), "Expected Settings button")
        settingsButton.tap()

        let vibrationSwitch = app.switches.firstMatch
        for _ in 0..<3 {
            if vibrationSwitch.exists && vibrationSwitch.isHittable {
                break
            }
            app.swipeUp()
        }
        XCTAssertTrue(vibrationSwitch.waitForExistence(timeout: 5), "Expected Vibration switch in Settings")
        let initialSwitchValue = (vibrationSwitch.value as? String) ?? ""
        vibrationSwitch.tap()

        // Wait briefly for DataStore async write to flush to disk.
        let toggledExpectation = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "value != %@", initialSwitchValue),
            object: vibrationSwitch
        )
        wait(for: [toggledExpectation], timeout: 5)
        let toggledValue = (vibrationSwitch.value as? String) ?? ""
        XCTAssertNotEqual(initialSwitchValue, toggledValue, "Vibration toggle should change state")

        let backButton = app.buttons["Back"]
        XCTAssertTrue(backButton.waitForExistence(timeout: 5), "Expected Back button in Settings")
        backButton.tap()

        // 5. Terminate and cold-relaunch the app.
        app.terminate()
        app.launch()

        // 6. Verify Room event survived cold relaunch.
        let reloadedCard = app.descendants(matching: .any).matching(persistedPredicate).firstMatch
        XCTAssertTrue(reloadedCard.waitForExistence(timeout: 10), "Persisted event must survive cold relaunch")

        // 7. Verify DataStore preference survived cold relaunch, then return to main screen.
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 5))
        settingsButton.tap()

        let reloadedSwitch = app.switches.firstMatch
        for _ in 0..<3 {
            if reloadedSwitch.exists {
                break
            }
            app.swipeUp()
        }
        XCTAssertTrue(reloadedSwitch.waitForExistence(timeout: 5))
        XCTAssertEqual(
            (reloadedSwitch.value as? String) ?? "",
            toggledValue,
            "DataStore preference must persist across cold relaunch"
        )

        XCTAssertTrue(backButton.waitForExistence(timeout: 5))
        backButton.tap()
        XCTAssertTrue(reloadedCard.waitForExistence(timeout: 10))
    }
}
