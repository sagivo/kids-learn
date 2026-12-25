import XCTest

// Use a disposable simulator. This test creates a local profile and leaves it for inspection.
final class LaunchTests: XCTestCase {
    private let app = XCUIApplication()

    private func element(_ text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label BEGINSWITH %@", text)).firstMatch
    }

    private func tap(_ label: String) {
        let item = element(label)
        XCTAssertTrue(item.waitForExistence(timeout: 8), "Missing \(label) in \(app.debugDescription)")
        item.tap()
    }

    func testLessonAndRelaunch() throws {
        continueAfterFailure = false
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US"]
        app.launch()
        if element("Pick your buddy").waitForExistence(timeout: 5) {
            tap("fox, Pip")
            let field = element("Child’s name")
            XCTAssertTrue(field.waitForExistence(timeout: 5), app.debugDescription)
            field.tap()
            field.typeText("GroveTest\n")
            tap("4")
            tap("Let’s play!")
        } else {
            tap("fox, GroveTest")
        }
        tap("Reading")
        tap("Watch a Pip and Maple story")
        tap("Pause")
        tap("Play")
        tap("Back to lesson")
        tap("Save and go home")
        tap("Mute")
        XCTAssertTrue(element("Turn sound on").waitForExistence(timeout: 5))
        app.terminate()
        app.launch()
        tap("fox, GroveTest")
        tap("Turn sound on")
        tap("Math")
        tap("Save and go home")
        tap("Language")
        tap("עברית")
        tap("קריאה")
        tap("שמירה וחזרה הביתה")
        tap("שפה")
        tap("Русский")
        tap("Чтение")
        tap("Сохранить и вернуться домой")
        tap("Язык")
        tap("English")
        XCTAssertTrue(element("Reading").waitForExistence(timeout: 5))
    }
}
