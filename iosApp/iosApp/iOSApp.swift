import SwiftUI
import UserNotifications
import WidgetKit
import ComposeApp

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        PlatformWidgetUpdater.shared.onReloadAllWidgets = {
            WidgetCenter.shared.reloadAllTimelines()
        }

        let center = UNUserNotificationCenter.current()
        center.delegate = self
        PlatformCalendarScheduler.shared.registerNotificationCategories()
        CalendarRepository.companion.shared.refresh(triggerSideEffects: true)
        return true
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .badge])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        IosWidgetBridge.shared.handleNotificationAction(actionIdentifier: response.actionIdentifier)
        WidgetCenter.shared.reloadAllTimelines()
        completionHandler()
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
